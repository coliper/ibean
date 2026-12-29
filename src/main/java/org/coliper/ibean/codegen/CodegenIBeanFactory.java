/*
 * Copyright (C) 2017 the original author or authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package org.coliper.ibean.codegen;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.codehaus.commons.compiler.util.resource.DirectoryResourceCreator;
import org.codehaus.commons.compiler.util.resource.DirectoryResourceFinder;
import org.codehaus.commons.compiler.util.resource.MapResourceCreator;
import org.codehaus.commons.compiler.util.resource.MapResourceFinder;
import org.codehaus.commons.compiler.util.resource.Resource;
import org.codehaus.commons.compiler.util.resource.ResourceCreator;
import org.codehaus.commons.compiler.util.resource.ResourceFinder;
import org.codehaus.janino.JavaSourceClassLoader;
import org.codehaus.janino.util.ClassFile;
import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanMetaInfoParser;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.InvalidIBeanTypeException;
import org.coliper.ibean.codegen.extension.CloneableBeanExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.CompletableExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.FreezableExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.GsonSupportExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.Jackson2SupportExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.Jackson3SupportExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.LazyInitExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.ModificationAwareExtensionCodeGenerator;
import org.coliper.ibean.codegen.extension.NullSafeExtensionCodeGenerator;
import org.coliper.ibean.extension.CloneableBean;
import org.coliper.ibean.extension.Completable;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.GsonSupport;
import org.coliper.ibean.extension.Jackson2Support;
import org.coliper.ibean.extension.Jackson3Support;
import org.coliper.ibean.extension.LazyInitParent;
import org.coliper.ibean.extension.ModificationAware;
import org.coliper.ibean.extension.ModificationAwareExt;
import org.coliper.ibean.extension.NullSafe;
import org.coliper.ibean.extension.TempFreezable;
import org.coliper.ibean.extension.custom.ExtensionHandler;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.coliper.ibean.util.OptionalDependencies;

import com.google.common.base.Charsets;
import com.google.common.collect.ImmutableMap;

/**
 * The default {@link IBeanFactory}. For each bean interface it generates Java
 * source code of an implementing class and compiles it at runtime. The
 * resulting beans are plain Java classes, so getter and setter calls do not
 * involve any reflection. Each bean type is compiled once, the first time it is
 * used by the factory.
 * <p>
 * Factories are created with a {@link Builder}:
 *
 * <pre>
 * <code>
 * CodegenIBeanFactory factory = CodegenIBeanFactory.builder()
 *         .withBeanStyleFluent()
 *         .withToStringStyle(ToStringStyle.JSON_STYLE)
 *         .withDefaultInterfaceSupport()
 *         .build();
 * Person person = factory.create(Person.class);
 * </code>
 * </pre>
 *
 * A new factory supports no extension interfaces unless they are enabled with
 * {@link Builder#withDefaultInterfaceSupport()} or
 * {@link Builder#withBuiltInInterfaceSupport(Class)}. Custom extension
 * interfaces are added with
 * {@link Builder#withInterfaceSupport(ExtensionSupport)}. Their handlers (see
 * {@link ExtensionHandler}) are called from the generated code, so the same
 * handlers work with this factory and with {@link ProxyIBeanFactory}.
 * <p>
 * The factory needs to compile classes at runtime. This works in any regular
 * JVM, with a JDK as well as with a JRE, but not for example in a GraalVM native
 * image. Use {@link #isRuntimeCompilationAvailable()} to check this, and
 * {@link ProxyIBeanFactory} as a fallback. The default factory in
 * {@link org.coliper.ibean.IBean} does this automatically.
 * <p>
 * Each factory compiles its own implementation classes, so a factory should be
 * created once and then reused. Instances of this class are thread safe.
 *
 * @author alex@coliper.org
 */
public class CodegenIBeanFactory implements IBeanFactory {

    private static final Charset INTERNAL_CODE_CHARSET = Charsets.UTF_8;

    /**
     * Not used by the factory. Generated classes are placed in package
     * {@code codegen}.
     */
    public static final String DEFAULT_PACKAGE_NAME =
            CodegenIBeanFactory.class.getPackage().getName() + ".generated";

    private static final Map<Class<?>, ExtensionCodeGenerator> DEFAULT_EXT_GENERATOR_MAP =
            createDefaultExtGeneratorMap();

    /*
     * Gson, Jackson 2 and Jackson 3 are optional dependencies. Their extension interfaces and
     * code generators are only touched if the respective library is available,
     * otherwise loading them would fail with a NoClassDefFoundError.
     */
    private static Map<Class<?>, ExtensionCodeGenerator> createDefaultExtGeneratorMap() {
        final ImmutableMap.Builder<Class<?>, ExtensionCodeGenerator> map =
                new ImmutableMap.Builder<>();
        map.put(NullSafe.class, new NullSafeExtensionCodeGenerator());
        map.put(CloneableBean.class, new CloneableBeanExtensionCodeGenerator());
        map.put(Completable.class, new CompletableExtensionCodeGenerator());
        map.put(Freezable.class, new FreezableExtensionCodeGenerator());
        map.put(TempFreezable.class, new FreezableExtensionCodeGenerator());
        if (OptionalDependencies.isGsonAvailable()) {
            map.put(GsonSupport.class, new GsonSupportExtensionCodeGenerator());
        }
        if (OptionalDependencies.isJackson2Available()) {
            map.put(Jackson2Support.class, new Jackson2SupportExtensionCodeGenerator());
        }
        if (OptionalDependencies.isJackson3Available()) {
            map.put(Jackson3Support.class, new Jackson3SupportExtensionCodeGenerator());
        }
        map.put(ModificationAware.class, new ModificationAwareExtensionCodeGenerator());
        map.put(ModificationAwareExt.class, new ModificationAwareExtensionCodeGenerator());
        map.put(LazyInitParent.class, new LazyInitExtensionCodeGenerator());
        return map.build();
    }

    /*
     * Converts a given bean type to a class name used for the generated
     * implementation. This is done by converting the package name to a camel
     * case string plus adding the class name and "Impl" at the end. For example
     * 'com.some.package.FancyType' would be converted into
     * 'ComSomePackageFancyTypeImpl'.
     */
    private static final Function<Class<?>, String> DEFAULT_TYPE_NAME_BUILDER =
            new Function<Class<?>, String>() {
                @Override
                public String apply(Class<?> interfaceType) {
                    StringBuilder generatedTypeName = new StringBuilder(interfaceType.getName());
                    boolean convertNextToUpperCase = true;
                    for (int i = 0; i < generatedTypeName.length(); i++) {
                        char currentChar = generatedTypeName.charAt(i);
                        if ('.' == currentChar) {
                            generatedTypeName.deleteCharAt(i);
                            i--;
                            convertNextToUpperCase = true;
                            continue;
                        }
                        // replace $ with _
                        if ('$' == currentChar) {
                            generatedTypeName.setCharAt(i, '_');
                        }
                        // replace _ with __
                        if ('_' == currentChar) {
                            generatedTypeName.insert(i, '_');
                            i++;
                        }
                        if (convertNextToUpperCase) {
                            generatedTypeName.setCharAt(i, Character.toUpperCase(currentChar));
                            convertNextToUpperCase = false;
                        }
                    }
                    generatedTypeName.append("Impl");

                    return generatedTypeName.toString();
                }
            };

    /**
     * Minimal bean type used by {@link #isRuntimeCompilationAvailable()}. Only
     * public because generated code needs access to it; not meant to be used
     * otherwise.
     */
    public static interface CompilationProbe {
        /**
         * Getter of the only property.
         *
         * @return the property value
         */
        int getValue();

        /**
         * Setter of the only property.
         *
         * @param v
         *            the new property value
         */
        void setValue(int v);
    }

    // null as long as not yet checked
    private static volatile Boolean runtimeCompilationAvailable;

    /**
     * Tells if beans can be compiled at runtime in the current environment,
     * which is the prerequisite for using {@link CodegenIBeanFactory}. That is
     * the case in any regular JVM, with a JDK as well as with a JRE. It is not
     * the case for example in a GraalVM native image or in environments that
     * forbid defining classes at runtime. In such environments use
     * {@link ProxyIBeanFactory} instead.
     * <p>
     * The check compiles a small bean type once and caches the result. The
     * default factory in {@link org.coliper.ibean.IBean} uses this method to
     * decide between {@link CodegenIBeanFactory} and {@link ProxyIBeanFactory}.
     *
     * @return {@code true} if runtime compilation of beans works
     */
    public static boolean isRuntimeCompilationAvailable() {
        Boolean available = runtimeCompilationAvailable;
        if (available == null) {
            available = Boolean.valueOf(probeRuntimeCompilation());
            runtimeCompilationAvailable = available;
        }
        return available.booleanValue();
    }

    private static boolean probeRuntimeCompilation() {
        try {
            final CompilationProbe probe = builder().build().create(CompilationProbe.class);
            probe.setValue(42);
            return probe.getValue() == 42;
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    private static Optional<Class<?>> findSubOrSuperTypeInCollection(Class<?> type,
            Collection<Class<?>> typeCollection) {
        for (Class<?> typeElement : typeCollection) {
            if (typeElement.isAssignableFrom(type) || type.isAssignableFrom(typeElement)) {
                return Optional.of(typeElement);
            }
        }
        return Optional.empty();
    }

    /**
     * Creates a {@link Builder} for setting up a new {@link CodegenIBeanFactory}.
     * See the class description for a usage example.
     * 
     * @return the {@link Builder}
     */
    public static Builder builder() {
        return new Builder();
    }

    //@formatter:off     
    /**
     * Used for creating new instances of {@link CodegenIBeanFactory}.
     * {@code Builder}s are created with {@link CodegenIBeanFactory#builder()}.
     * <pre>
     * <code>
     * CodegenIBeanFactory factory = CodegenIBeanFactory.builder()
     *         .withBeanStyleFluent()
     *         .withToStringStyle(ToStringStyle.JSON_STYLE)
     *         .withDefaultInterfaceSupport()
     *         .build();
     * </code>
     * </pre>
     * Without further settings a factory uses the classic bean style,
     * {@link ToStringStyle#SHORT_PREFIX_STYLE}, keeps generated source code in
     * memory only and supports no extension interfaces at all, not even the
     * built-in ones like {@link NullSafe} or {@link Freezable}. They need to be
     * enabled with {@link #withDefaultInterfaceSupport()} or
     * {@link #withBuiltInInterfaceSupport(Class)}. Custom extension interfaces
     * are added with {@link #withInterfaceSupport(ExtensionSupport)}.
     * <p>
     * For each setting the last call wins, except for the extension
     * interfaces, which accumulate.
     */
    //@formatter:on     
    public static class Builder {

        private final Map<Class<?>, ExtensionCodeGenerator> extensionCodeGeneratorMap =
                new HashMap<>();
        private final List<ExtensionSupport> customExtensionSupports = new ArrayList<>();
        private String genCodePackageName = "codegen";
        private Function<Class<?>, String> implTypeNameFunc = DEFAULT_TYPE_NAME_BUILDER;
        private BeanStyle beanStyle = BeanStyle.CLASSIC;
        private ToStringStyle toStringStyle = ToStringStyle.SHORT_PREFIX_STYLE;
        private BeanStyleSpecificCodeGenerator beanStyleHandler =
                BeanStyleSpecificCodeGenerator.CLASSIC;
        private File sourceDirectory;
        private Charset sourceCharset;

        private Builder() {
        }

        /**
         * Sets the {@link ToStringStyle} that defines the format of
         * {@code toString()}. The default is
         * {@link ToStringStyle#SHORT_PREFIX_STYLE}.
         *
         * @param toStringStyle
         *            either one of the predefined styles found in
         *            {@link ToStringStyle} or a custom {@link ToStringStyle}
         *            implementation
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withToStringStyle(ToStringStyle toStringStyle) {
            checkNotNull(toStringStyle);
            this.toStringStyle = toStringStyle;
            return this;
        }

        /**
         * Uses the classic JavaBeans style ({@link BeanStyle#CLASSIC}), which
         * is the default.
         *
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withBeanStyleClassic() {
            this.beanStyle = BeanStyle.CLASSIC;
            this.beanStyleHandler = BeanStyleSpecificCodeGenerator.CLASSIC;
            return this;
        }

        /**
         * Uses the fluent bean style ({@link BeanStyle#FLUENT}) with getters
         * and setters named like the property, chainable setters and
         * {@code Optional} support in getters.
         *
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withBeanStyleFluent() {
            this.beanStyle = BeanStyle.FLUENT;
            this.beanStyleHandler = BeanStyleSpecificCodeGenerator.FLUENT;
            return this;
        }

        /**
         * Uses the classic JavaBeans style with {@code Optional} support in
         * getters ({@link BeanStyle#CLASSIC_WITH_OPTIONAL}).
         *
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withBeanStyleClassicWithOptional() {
            this.beanStyle = BeanStyle.CLASSIC_WITH_OPTIONAL;
            this.beanStyleHandler = BeanStyleSpecificCodeGenerator.CLASSIC_WITH_OPTIONAL_SUPPORT;
            return this;
        }

        /**
         * Uses a custom bean style. See {@link BeanStyle} for how to implement
         * one.
         *
         * @param beanStyle
         *            the custom bean style
         * @param beanStyleHandler
         *            generates the style specific parts of getters and setters,
         *            for example the return statement of setters; use
         *            {@link BeanStyleSpecificCodeGenerator#CLASSIC} if getters
         *            return the field type and setters return {@code void}
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withBeanStyleCustom(BeanStyle beanStyle,
                BeanStyleSpecificCodeGenerator beanStyleHandler) {
            this.beanStyle = beanStyle;
            this.beanStyleHandler = beanStyleHandler;
            return this;
        }

        /**
         * Writes the generated source code of the bean implementations into a
         * directory and keeps it there. This can help to understand the
         * behavior of beans or to analyze problems. The files are placed in
         * sub directory {@code codegen}, the package of the generated classes.
         *
         * @param sourceDirectory
         *            the target directory
         * @param sourceCharset
         *            the encoding of the written files; UTF-8 if {@code null}
         * @return the {@code Builder} instance itself to enable chained calls
         * @see #withInMemorySourceCode()
         */
        public Builder withPersistentSourceCode(File sourceDirectory, Charset sourceCharset) {
            this.sourceDirectory = sourceDirectory;
            this.sourceCharset = ObjectUtils.defaultIfNull(sourceCharset, Charsets.UTF_8);
            return this;
        }

        /**
         * Keeps the generated source code in memory only, as long as it is
         * compiled. This is the default.
         *
         * @return the {@code Builder} instance itself to enable chained calls
         * @see #withPersistentSourceCode(File, Charset)
         */
        public Builder withInMemorySourceCode() {
            this.sourceDirectory = null;
            this.sourceCharset = null;
            return this;
        }

        //@formatter:off
        /**
         * Enables a custom extension interface with its handler. See
         * {@link ExtensionHandler} for how to implement custom extension
         * interfaces. The same handlers work with this factory and with
         * {@link ProxyIBeanFactory}.
         * <pre>
         * <code>
         * CodegenIBeanFactory factory = CodegenIBeanFactory.builder()
         *         .withDefaultInterfaceSupport()
         *         .withInterfaceSupport(new ExtensionSupport(Trimmed.class, TrimmedHandler.class))
         *         .build();
         * </code>
         * </pre>
         * Unlike the other settings, custom extension interfaces accumulate:
         * each call adds one. If several handlers apply to a bean, they
         * intercept getter and setter calls in the order in which they were
         * added, after the built-in extension interfaces.
         * <p>
         * An interface can only be supported by one extension. {@link #build()}
         * fails if an extension interface or one of its super interfaces is
         * also supported by another custom extension or by an enabled built-in
         * one.
         *
         * @param support
         *            the extension interface together with its handler
         * @return the {@code Builder} instance itself to enable chained calls
         * @see ExtensionSupport
         */
        //@formatter:on
        public Builder withInterfaceSupport(ExtensionSupport support) {
            checkNotNull(support, "support");
            this.customExtensionSupports.add(support);
            return this;
        }

        /**
         * Enables all built-in extension interfaces of package
         * {@link org.coliper.ibean.extension}. {@code GsonSupport},
         * {@code Jackson2Support} and {@code Jackson3Support} are only enabled
         * if the respective JSON library is on the classpath.
         *
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withDefaultInterfaceSupport() {
            Set<Class<?>> x = DEFAULT_EXT_GENERATOR_MAP.keySet();
            for (Class<?> defaultExtIntf : x) {
                this.withBuiltInInterfaceSupport(defaultExtIntf);
            }
            return this;
        }

        /**
         * Enables a single built-in extension interface, for example
         * {@link Freezable}. Use {@link #withDefaultInterfaceSupport()} to enable
         * all of them.
         * <p>
         * {@code GsonSupport}, {@code Jackson2Support} and
         * {@code Jackson3Support} need Gson, Jackson 2 respectively Jackson 3
         * on the classpath. {@link #withDefaultInterfaceSupport()} skips them if
         * the library is missing.
         *
         * @param builtInExtensionInterface
         *            one of the extension interfaces in package
         *            {@code org.coliper.ibean.extension}
         * @return the {@code Builder} instance itself to enable chained calls
         * @throws IllegalArgumentException
         *             if the given type is no built-in extension interface
         * @throws IllegalStateException
         *             if the extension interface requires a library that is not
         *             available
         */
        public Builder withBuiltInInterfaceSupport(Class<?> builtInExtensionInterface) {
            checkNotNull(builtInExtensionInterface, "builtInExtensionInterface");
            final String missingLibrary =
                    OptionalDependencies.missingLibraryFor(builtInExtensionInterface.getName());
            checkState(missingLibrary == null, "%s requires %s on the classpath",
                    builtInExtensionInterface.getName(), missingLibrary);
            ExtensionCodeGenerator codeGenerator =
                    DEFAULT_EXT_GENERATOR_MAP.get(builtInExtensionInterface);
            checkArgument(codeGenerator != null, "%s is not a built in extension interface",
                    builtInExtensionInterface.getName());

            this.extensionCodeGeneratorMap.put(builtInExtensionInterface, codeGenerator);
            return this;
        }

        /**
         * Creates the factory with the settings of this builder. A builder is
         * meant to build one factory. Building several factories, also after
         * further {@code withXXX} calls, works but is discouraged and might be
         * prohibited in future versions.
         *
         * @return the newly created factory
         * @throws IllegalStateException
         *             if an interface is supported by more than one extension,
         *             see {@link #withInterfaceSupport(ExtensionSupport)}
         */
        public CodegenIBeanFactory build() {
            final Set<Class<?>> supportedInterfaces =
                    new HashSet<>(this.extensionCodeGeneratorMap.keySet());
            for (ExtensionSupport support : this.customExtensionSupports) {
                for (Class<?> intf : support.supportedInterfaceAndSuperInterfaces()) {
                    checkState(supportedInterfaces.add(intf),
                            "interface %s is supported by more than one extension",
                            intf.getName());
                }
            }
            return new CodegenIBeanFactory(new HashMap<>(this.extensionCodeGeneratorMap),
                    List.copyOf(this.customExtensionSupports), this.genCodePackageName,
                    this.implTypeNameFunc, this.beanStyle, this.toStringStyle,
                    this.beanStyleHandler, this.sourceDirectory, this.sourceCharset);
        }
    }

    /**
     * Class loader that first delegates to the class loader of a bean interface
     * and, for classes not found there, to the class loader of the IBean
     * library. Used as parent of the compiling class loader, so that generated
     * code sees both the bean interface (and its field types) and the IBean
     * runtime classes it uses.
     */
    private static final class BeanAndLibraryClassLoader extends ClassLoader {
        private final ClassLoader libraryClassLoader;

        BeanAndLibraryClassLoader(ClassLoader beanClassLoader, ClassLoader libraryClassLoader) {
            super(beanClassLoader);
            this.libraryClassLoader = libraryClassLoader;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            return this.libraryClassLoader.loadClass(name);
        }

        @Override
        protected URL findResource(String name) {
            return this.libraryClassLoader.getResource(name);
        }
    }

    // Compiling class loaders, one per class loader of the bean interfaces.
    private final Map<ClassLoader, JavaSourceClassLoader> compilingClassLoaders =
            new ConcurrentHashMap<>();
    /*
     * The generated class of a bean type, together with its custom extension
     * setup, which is null if no custom extension applies to the bean type.
     */
    private static final class BeanImplementation {
        final Class<?> type;
        final CustomExtensionTypeSetup customExtensionSetup;

        BeanImplementation(Class<?> type, CustomExtensionTypeSetup customExtensionSetup) {
            this.type = type;
            this.customExtensionSetup = customExtensionSetup;
        }
    }

    private final ResourceFinder resourceFinder;
    private final Map<Class<?>, BeanImplementation> implementationTypeMap =
            new ConcurrentHashMap<>();
    private final ResourceCreator resourceCreator;
    private final Map<Class<?>, ExtensionCodeGenerator> extensionCodeGeneratorMap;
    private final List<ExtensionSupport> customExtensionSupports;
    // the shared handler instances of the stateless custom extensions
    private final Map<ExtensionSupport, ExtensionHandler> statelessHandlers = new HashMap<>();
    private final List<Class<?>> extensionInterfaces;
    private final String genCodePackageName;
    private final Function<Class<?>, String> implTypeNameFunc;
    private final BeanStyle beanStyle;
    private final ToStringStyle toStringStyle;
    private final BeanStyleSpecificCodeGenerator beanStyleHandler;
    private final Charset sourceCharset;
    private final boolean removeCodeAfterCompilation;

    CodegenIBeanFactory(Map<Class<?>, ExtensionCodeGenerator> extensionCodeGeneratorMap,
            List<ExtensionSupport> customExtensionSupports, String genCodePackageName,
            Function<Class<?>, String> implTypeNameFunc,
            BeanStyle beanStyle, ToStringStyle toStringStyle,
            BeanStyleSpecificCodeGenerator beanStyleHandler, File sourceDirectory,
            Charset sourceCharset) {

        final ResourceFinder resourceFinder;
        if (sourceDirectory != null) {
            // DirectoryResourceFinder caches directory listings, so a single
            // instance would not see source files created after its first
            // lookup. Use a fresh finder for every lookup instead.
            resourceFinder = new ResourceFinder() {
                @Override
                public Resource findResource(String resourceName) {
                    return new DirectoryResourceFinder(sourceDirectory)
                            .findResource(resourceName);
                }
            };
            this.resourceCreator = new DirectoryResourceCreator(sourceDirectory);
            this.sourceCharset = sourceCharset;
            this.removeCodeAfterCompilation = false;
        } else {
            final MapResourceCreator mapResourceCreator = new MapResourceCreator();
            this.resourceCreator = mapResourceCreator;
            resourceFinder = new ResourceFinder() {
                @Override
                public Resource findResource(String resourceName) {
                    return new MapResourceFinder(mapResourceCreator.getMap())
                            .findResource(resourceName);
                }
            };
            this.sourceCharset = INTERNAL_CODE_CHARSET;
            this.removeCodeAfterCompilation = true;
        }
        this.resourceFinder = resourceFinder;
        this.extensionCodeGeneratorMap = extensionCodeGeneratorMap;
        this.customExtensionSupports = customExtensionSupports;
        final List<Class<?>> extensionInterfaces =
                new ArrayList<>(extensionCodeGeneratorMap.keySet());
        for (ExtensionSupport support : customExtensionSupports) {
            extensionInterfaces.addAll(support.supportedInterfaceAndSuperInterfaces());
            if (!support.handlerStateful()) {
                this.statelessHandlers.put(support, CustomExtensionTypeSetup.newHandler(support));
            }
        }
        this.extensionInterfaces = List.copyOf(extensionInterfaces);
        this.genCodePackageName = genCodePackageName;
        this.implTypeNameFunc = implTypeNameFunc;
        this.beanStyle = beanStyle;
        this.toStringStyle = toStringStyle;
        this.beanStyleHandler = beanStyleHandler;
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.IBeanFactory#create(java.lang.Class)
     */
    @Override
    public <T> T create(Class<T> beanType) throws InvalidIBeanTypeException {
        checkNotNull(beanType, "beanType");
        final BeanImplementation implementation = this.implementationTypeMap
                .computeIfAbsent(beanType, this::createIBeanImplementation);

        T bean;
        try {
            bean = beanType.cast(implementation.type.getDeclaredConstructor().newInstance());
            FieldUtils.writeDeclaredField(bean, CommonCodeSnippets.FACTORY_FIELD_NAME, this);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException
                | NoSuchMethodException e) {
            throw new InvalidIBeanTypeException(beanType, e.toString());
        }
        if (implementation.customExtensionSetup != null) {
            implementation.customExtensionSetup.initialize((CustomExtensionBean) bean);
        }

        return bean;
    }

    private String createImplementationClassName(Class<?> beanType) {
        return this.implTypeNameFunc.apply(beanType);
    }

    private BeanImplementation createIBeanImplementation(Class<?> beanInterfaceType) {
        final String implementationClassName =
                this.createImplementationClassName(beanInterfaceType);
        final String fullImplementationClassName =
                this.genCodePackageName + "." + implementationClassName;
        final IBeanTypeMetaInfo<?> meta = new IBeanMetaInfoParser().parse(beanInterfaceType,
                this.beanStyle, this.extensionInterfaces);
        final CustomExtensionTypeSetup customExtensionSetup =
                CustomExtensionTypeSetup.createIfApplicable(
                        new IBeanContext<>(this, meta, this.toStringStyle, this.beanStyle),
                        this.customExtensionSupports, this.statelessHandlers);
        final String beanSourceCode =
                this.createBeanSource(meta, implementationClassName, customExtensionSetup);
        final String resourceName = ClassFile.getSourceResourceName(fullImplementationClassName);
        this.addCode(resourceName, beanSourceCode);
        try {
            return new BeanImplementation(this.compilingClassLoaderFor(beanInterfaceType)
                    .loadClass(fullImplementationClassName), customExtensionSetup);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("failed creating implementation class '"
                    + fullImplementationClassName + "' for bean type " + beanInterfaceType, e);
        } finally {
            if (this.removeCodeAfterCompilation) {
                this.resourceCreator.deleteResource(resourceName);
            }
        }
    }

    /*
     * Generated code must be compiled against the bean interface as loaded by
     * the interface's own class loader, which may differ from the class loader
     * of the IBean library (application servers, Spring Boot DevTools, OSGi
     * etc.). Therefore there is one compiling class loader per bean class
     * loader.
     */
    private JavaSourceClassLoader compilingClassLoaderFor(Class<?> beanInterfaceType) {
        final ClassLoader libraryClassLoader = CodegenIBeanFactory.class.getClassLoader();
        final ClassLoader beanClassLoader = beanInterfaceType.getClassLoader() == null
                ? libraryClassLoader
                : beanInterfaceType.getClassLoader();
        return this.compilingClassLoaders.computeIfAbsent(beanClassLoader, loader -> {
            final ClassLoader parent = loader == libraryClassLoader
                    ? libraryClassLoader
                    : new BeanAndLibraryClassLoader(loader, libraryClassLoader);
            return new JavaSourceClassLoader(parent, this.resourceFinder,
                    this.sourceCharset.name());
        });
    }

    private void addCode(String fullImplementationClassName, String beanSourceCode) {
        try {
            try (OutputStream os =
                    this.resourceCreator.createResource(fullImplementationClassName)) {
                os.write(beanSourceCode.getBytes(this.sourceCharset));
            }
        } catch (IOException e) {
            throw new IllegalStateException("unable to create bean sources", e);
        }
    }

    /*
     * The code generator for custom extensions comes last, so that custom
     * handlers intercept getter and setter calls after the built-in extensions.
     */
    private String createBeanSource(IBeanTypeMetaInfo<?> meta, String implementationTypeName,
            CustomExtensionTypeSetup customExtensionSetup) {
        final List<ExtensionCodeGenerator> generators =
                new ArrayList<>(this.builtInCodeGeneratorsForType(meta.beanType()));
        if (customExtensionSetup != null) {
            generators.add(new CustomExtensionCodeGenerator(customExtensionSetup));
        }
        return new BeanCodeGenerator(this.genCodePackageName, implementationTypeName, meta,
                this.beanStyleHandler,
                generators.toArray(new ExtensionCodeGenerator[generators.size()]))
                        .generateSourceCode();
    }

    private Collection<ExtensionCodeGenerator> builtInCodeGeneratorsForType(
            Class<?> beanInterfaceType) {
        final Map<Class<?>, ExtensionCodeGenerator> selected = new HashMap<>();
        for (Entry<Class<?>, ExtensionCodeGenerator> codeGen : this.extensionCodeGeneratorMap
                .entrySet()) {
            final Class<?> extType = codeGen.getKey();
            if (extType.isAssignableFrom(beanInterfaceType)) {
                // We need to check if there are sub- or super-interfaces
                // already in "selected". We always want to keep the sub-type
                // and remove the super-type.
                final Optional<Class<?>> subOrSuper =
                        findSubOrSuperTypeInCollection(extType, selected.keySet());
                if (subOrSuper.isPresent()) {
                    // sub- or super-interface found!
                    if (extType.isAssignableFrom(subOrSuper.get())) {
                        // selected already contains sub-interface, we do not
                        // need "extType"
                        continue;
                    }
                    // remove super-interface from "selected"
                    selected.remove(subOrSuper.get());
                }
                selected.put(extType, codeGen.getValue());
            }
        }
        return selected.values();
    }

    /**
     * Provides the style used by {@code toString()} of the created beans.
     *
     * @return the {@link ToStringStyle} set with
     *         {@link Builder#withToStringStyle(ToStringStyle)}
     */
    public ToStringStyle toStringStyle() {
        return this.toStringStyle;
    }

    /**
     * Used by the generated {@code toString()} methods. Provides a variant of
     * {@link #toStringStyle()} that prints the name of the bean interface
     * instead of the name of the generated class.
     *
     * @param interfaceType
     *            the bean interface
     * @return the adapted style
     */
    public ToStringStyle toStringStyleForInterface(Class<?> interfaceType) {
        return new ToStringStyleWrapper(this.toStringStyle, interfaceType);
    }
}
