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

package org.coliper.ibean.proxy;

import static java.util.Objects.requireNonNull;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.commons.lang3.builder.ToStringStyle;
import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.CachedIBeanMetaInfoParser;
import org.coliper.ibean.IBean;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanMetaInfoParser;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.beanstyle.ClassicBeanStyleWithOptionalSupport;
import org.coliper.ibean.beanstyle.ModernBeanStyle;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.NullSafe;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.proxy.handler.CloneableHandler;
import org.coliper.ibean.proxy.handler.CompletableHandler;
import org.coliper.ibean.proxy.handler.FreezableHandler;
import org.coliper.ibean.proxy.handler.GsonSupportHandler;
import org.coliper.ibean.proxy.handler.Jackson2SupportHandler;
import org.coliper.ibean.proxy.handler.Jackson3SupportHandler;
import org.coliper.ibean.proxy.handler.LazyInitHandler;
import org.coliper.ibean.proxy.handler.ModificationAwareHandler;
import org.coliper.ibean.proxy.handler.NullSafeHandler;
import org.coliper.ibean.util.OptionalDependencies;

import com.google.common.collect.ImmutableList;

//@formatter:off     
/**
 * {@link IBeanFactory} that implements beans as Java dynamic proxies (see
 * {@link Proxy}). Every getter and setter call goes through an invocation
 * handler, so beans are slower than those of the default factory
 * {@link org.coliper.ibean.codegen.CodegenIBeanFactory}. On the other hand this
 * factory needs no runtime compilation. It is used
 * <ul>
 * <li>as fallback of the default factory in {@link IBean} where runtime
 * compilation is not possible, for example in a GraalVM native image, and</li>
 * <li>for custom extension interfaces, which are currently only supported by
 * this factory (see {@link org.coliper.ibean.extension.custom.ExtensionHandler}).</li>
 * </ul>
 * Factories are created with a {@link Builder}:
 *
 * <pre>
 * <code>
 * ProxyIBeanFactory factory = ProxyIBeanFactory.builder()
 *         .withBeanStyle(BeanStyle.MODERN)
 *         .withToStringStyle(ToStringStyle.JSON_STYLE)
 *         .withDefaultInterfaceSupport()
 *         .withInterfaceSupport(new ExtensionSupport(Trimmed.class, TrimmedHandler.class, false))
 *         .build();
 * </code>
 * </pre>
 *
 * A new factory supports no extension interfaces, not even the built-in ones
 * like {@link NullSafe} or {@link Freezable}, unless they are enabled with
 * {@link Builder#withDefaultInterfaceSupport()} or
 * {@link Builder#withInterfaceSupport(ExtensionSupport)}.
 * <p>
 * Instances of this class are thread safe.
 *
 * @see Builder
 * @author alex@coliper.org
 */
//@formatter:on   
public class ProxyIBeanFactory implements IBeanFactory {

    private static final List<ExtensionSupport> DEFAULT_INTERFACE_SUPPORTS =
            createDefaultInterfaceSupports();

    /*
     * Gson, Jackson 2 and Jackson 3 are optional dependencies. Their handlers are only
     * touched if the respective library is available, otherwise loading them
     * would fail with a NoClassDefFoundError.
     */
    private static List<ExtensionSupport> createDefaultInterfaceSupports() {
        final ImmutableList.Builder<ExtensionSupport> list = ImmutableList.builder();
        list.add(ModificationAwareHandler.SUPPORT);
        list.add(NullSafeHandler.SUPPORT);
        list.add(LazyInitHandler.SUPPORT);
        list.add(FreezableHandler.SUPPORT);
        list.add(CompletableHandler.SUPPORT);
        list.add(CloneableHandler.SUPPORT);
        if (OptionalDependencies.isGsonAvailable()) {
            list.add(GsonSupportHandler.SUPPORT);
        }
        if (OptionalDependencies.isJackson2Available()) {
            list.add(Jackson2SupportHandler.SUPPORT);
        }
        if (OptionalDependencies.isJackson3Available()) {
            list.add(Jackson3SupportHandler.SUPPORT);
        }
        return list.build();
    }

    private final IBeanMetaInfoParser metaInfoParser;
    private final ToStringStyle toStringStyle;
    private final BeanStyle beanStyle;
    private final BeanStyleHandler beanStyleHandler;
    private final ProxyIBeanFactoryExtensionKit extendedInterfacesKit;

    private final Map<Class<?>, IBeanContext<?>> contextCache = new ConcurrentHashMap<>();

    private ProxyIBeanFactory(IBeanMetaInfoParser metaInfoParser, ToStringStyle toStringStyle,
            BeanStyle beanStyle, BeanStyleHandler beanStyleHandler,
            ProxyIBeanFactoryExtensionKit extendedInterfacesKit) {
        this.metaInfoParser = metaInfoParser;
        this.toStringStyle = toStringStyle;
        this.beanStyle = beanStyle;
        this.beanStyleHandler = beanStyleHandler;
        this.extendedInterfacesKit = extendedInterfacesKit;
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.IBeanFactory#create(java.lang.Class)
     */
    @Override
    public <T> T create(Class<T> beanType) {
        Class<?>[] interfaces = new Class<?>[] { beanType };
        IBeanContext<T> context = this.getOrCreateContext(beanType);
        ExtensionHandlerDispatcher handlerDispatcher =
                this.extendedInterfacesKit.createHandlerFor(context.metaInfo());
        ProxyIBean<T> handler = new ProxyIBean<>(context, this.beanStyleHandler,
                handlerDispatcher);
        final T proxy = beanType
                .cast(Proxy.newProxyInstance(beanType.getClassLoader(), interfaces, handler));
        handlerDispatcher.initHandler(proxy, context.metaInfo(), this);
        return proxy;
    }

    /**
     * Creates a {@link Builder} for setting up a new {@link ProxyIBeanFactory}.
     * See the class description for a usage example.
     * 
     * @return the {@link Builder}
     */
    public static Builder builder() {
        return new Builder();
    }

    //@formatter:off     
    /**
     * Used for creating new instances of {@link ProxyIBeanFactory}.
     * {@code Builder}s are created with {@link ProxyIBeanFactory#builder()},
     * see {@link ProxyIBeanFactory} for an example.
     * <p>
     * Without further settings a factory uses the classic bean style,
     * {@link ToStringStyle#SHORT_PREFIX_STYLE} and supports no extension
     * interfaces at all, not even the built-in ones like {@link NullSafe} or
     * {@link Freezable}. They need to be enabled with
     * {@link #withDefaultInterfaceSupport()} or
     * {@link #withInterfaceSupport(ExtensionSupport)}.
     * <p>
     * For the settings of bean style, {@code toString()} style and meta info
     * parser the last call wins. Extension interface support is accumulated.
     */
    //@formatter:on     
    public static class Builder {

        /*
         * Maps a given BeanStyle to its matching BeanStyleHandler.
         */
        private static BeanStyleHandler handlerForBeanStyle(BeanStyle beanStyle) {
            if (beanStyle instanceof ClassicBeanStyleWithOptionalSupport) {
                return BeanStyleHandler.CLASSIC_WITH_OPTIONAL_SUPPORT_HANDLER;
            }
            if (beanStyle instanceof ModernBeanStyle) {
                return BeanStyleHandler.MODERN_HANDLER;
            }
            return BeanStyleHandler.DEFAULT_HANDLER;
        }

        private IBeanMetaInfoParser metaInfoParser = new CachedIBeanMetaInfoParser();
        private ToStringStyle toStringStyle = ToStringStyle.SHORT_PREFIX_STYLE;
        private BeanStyle beanStyle = BeanStyle.CLASSIC;
        private BeanStyleHandler beanStyleHandler = BeanStyleHandler.DEFAULT_HANDLER;
        private List<ExtensionSupport> interfaceSupport = new ArrayList<>();

        private Builder() {
        }

        /**
         * Sets the {@link IBeanMetaInfoParser} to be used by the factory. This
         * is only needed in rare cases. The default is a
         * {@link CachedIBeanMetaInfoParser}.
         *
         * @param metaInfoParser
         *            the {@link IBeanMetaInfoParser} to be used in the factory
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withMetaInfoParser(IBeanMetaInfoParser metaInfoParser) {
            requireNonNull(metaInfoParser);
            this.metaInfoParser = metaInfoParser;
            return this;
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
            requireNonNull(toStringStyle);
            this.toStringStyle = toStringStyle;
            return this;
        }

        /**
         * Sets the {@link BeanStyle} of the factory. The default is
         * {@link BeanStyle#CLASSIC}.
         * <p>
         * For the built-in styles the matching {@link BeanStyleHandler} is
         * chosen automatically. A custom style whose getters or setters differ
         * in their runtime behavior from the classic style needs a handler of
         * its own, use {@link #withBeanStyle(BeanStyle, BeanStyleHandler)} for
         * it.
         *
         * @param beanStyle
         *            one of the predefined styles in {@link BeanStyle} or a
         *            custom {@link BeanStyle} implementation
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withBeanStyle(BeanStyle beanStyle) {
            requireNonNull(beanStyle);
            return this.withBeanStyle(beanStyle, handlerForBeanStyle(beanStyle));
        }

        /**
         * Sets the {@link BeanStyle} of the factory together with the
         * {@link BeanStyleHandler} that implements its runtime behavior. Only
         * needed for custom bean styles, for the built-in ones use
         * {@link #withBeanStyle(BeanStyle)}.
         *
         * @param beanStyle
         *            one of the predefined styles in {@link BeanStyle} or a
         *            custom {@link BeanStyle} implementation
         * @param beanStyleHandler
         *            the {@link BeanStyleHandler} that corresponds to the given
         *            <code>beanStyle</code>
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withBeanStyle(BeanStyle beanStyle, BeanStyleHandler beanStyleHandler) {
            requireNonNull(beanStyle);
            requireNonNull(beanStyleHandler);
            this.beanStyle = beanStyle;
            this.beanStyleHandler = beanStyleHandler;
            return this;
        }

        //@formatter:off     
        /**
         * Enables an extension interface with its handler. This is the way to
         * register custom extension interfaces, see
         * {@link org.coliper.ibean.extension.custom.ExtensionHandler} for how to
         * implement them. For the built-in extension interfaces
         * {@link #withDefaultInterfaceSupport()} is the shortcut.
         * <p>
         * Example registering the extension interface {@code Trimmed} with the
         * stateless handler {@code TrimmedHandler}:
         * <pre>
         * <code>
         * ProxyIBeanFactory factory = ProxyIBeanFactory.builder()
         *         .withDefaultInterfaceSupport()
         *         .withInterfaceSupport(new ExtensionSupport(Trimmed.class, TrimmedHandler.class, false))
         *         .build();
         * </code>
         * </pre>
         * Every call adds a further extension interface. Handlers intercept
         * getter and setter calls in the order in which they were registered.
         * Each extension interface should be registered only once.
         *
         * @param support
         *            bundles an extension interface with its handler. Each
         *            built-in handler provides one for its extension interface,
         *            for example {@link NullSafeHandler#SUPPORT}.
         * @return the {@code Builder} instance itself to enable chained calls
         * @see ExtensionSupport
         */
        //@formatter:on     
        public Builder withInterfaceSupport(ExtensionSupport support) {
            requireNonNull(support, "support");
            this.interfaceSupport.add(support);
            return this;
        }

        /**
         * Enables all built-in extension interfaces of package
         * {@link org.coliper.ibean.extension} with their built-in handlers.
         * {@code GsonSupport}, {@code Jackson2Support} and
         * {@code Jackson3Support} are only enabled if the respective JSON
         * library is on the classpath.
         * <p>
         * This method should be called only once per builder.
         *
         * @return the {@code Builder} instance itself to enable chained calls
         */
        public Builder withDefaultInterfaceSupport() {
            this.interfaceSupport.addAll(DEFAULT_INTERFACE_SUPPORTS);
            return this;
        }

        /**
         * Creates the factory with the settings of this builder. A builder is
         * meant to build one factory. Building several factories, also after
         * further {@code withXXX} calls, works but is discouraged and might be
         * prohibited in future versions.
         *
         * @return the newly created factory
         */
        public ProxyIBeanFactory build() {
            ProxyIBeanFactoryExtensionKit extendedInterfacesKit =
                    new ProxyIBeanFactoryExtensionKit(this.interfaceSupport);
            return new ProxyIBeanFactory(this.metaInfoParser, this.toStringStyle, this.beanStyle,
                    this.beanStyleHandler, extendedInterfacesKit);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> IBeanContext<T> getOrCreateContext(final Class<T> beanType) {
        return (IBeanContext<T>) this.contextCache.computeIfAbsent(beanType,
                (t) -> createContext(t));
    }

    private <T> IBeanContext<T> createContext(Class<T> beanType) {
        final List<Class<?>> supportedExtendedInterfaces =
                this.extendedInterfacesKit.getSupportedExtendedInterfaces();
        IBeanTypeMetaInfo<T> meta =
                this.metaInfoParser.parse(beanType, this.beanStyle, supportedExtendedInterfaces);
        return new IBeanContext<>(this, meta, this.toStringStyle, this.beanStyle);
    }
}
