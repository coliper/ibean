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

package org.coliper.ibean;

import static java.util.Objects.requireNonNull;

import org.apache.commons.lang3.builder.ToStringStyle;
import org.coliper.ibean.beanstyle.ClassicBeanStyle;
import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.proxy.ProxyIBeanFactory;

/**
 * Entry point of the <em>IBean</em> framework for creating bean instances:
 *
 * <pre>
 * <code>
 *     Person person = IBean.newOf(Person.class);
 * </code>
 * </pre>
 *
 * {@code Person} needs to be a valid bean interface, see {@link IBeanFactory}
 * for the rules. See the <a href=
 * "{@docRoot}/org/coliper/ibean/package-summary.html">package overview</a> for
 * a general introduction.
 * <p>
 * {@code IBean} is a static facade for a single {@link IBeanFactory}, which
 * does the actual bean creation. In many applications it is the only class of
 * the framework that is used directly. The factory is preset with a default
 * factory and can be replaced with {@link #setFactory(IBeanFactory)}, for
 * example by a factory with a different bean style:
 *
 * <pre>
 * <code>
 *     IBean.setFactory(CodegenIBeanFactory.builder()
 *             .withBeanStyleModern()
 *             .withDefaultInterfaceSupport()
 *             .build());
 * </code>
 * </pre>
 *
 * The default factory has following characteristics:
 * <ul>
 * <li>It is a {@link CodegenIBeanFactory}, which compiles a plain Java class for
 * each bean type at runtime. Only if runtime compilation is not possible in the
 * current environment (see
 * {@link CodegenIBeanFactory#isRuntimeCompilationAvailable()}), for example in
 * a GraalVM native image, a {@link ProxyIBeanFactory} is used as a
 * fallback.</li>
 * <li>It uses the classic JavaBeans style ({@link ClassicBeanStyle}).</li>
 * <li>It supports all built-in extension interfaces. The JSON related ones
 * only if the respective JSON library is on the classpath.</li>
 * <li>It uses {@link ToStringStyle#SHORT_PREFIX_STYLE}.</li>
 * </ul>
 * The factory is held in a static field, so {@link #setFactory(IBeanFactory)}
 * affects the whole application. It is typically called once at application
 * start-up, before any bean is created.
 *
 * @author alex@coliper.org
 */
public class IBean {
    static {
        resetToDefaultFactory();
    }

    private static IBeanFactory factory;

    /**
     * Creates a new bean instance of the given bean type using the current
     * factory.
     *
     * @param beanType
     *            the bean interface
     * @param <T>
     *            the bean type
     * @return a new bean with all fields set to their default values
     *         ({@code null}, zero or {@code false})
     * @throws InvalidIBeanTypeException
     *             if {@code beanType} is not a valid bean interface for the
     *             current factory
     */
    public static <T> T newOf(Class<T> beanType) {
        requireNonNull(beanType, "beanType");
        return factory.create(beanType);
    }

    /**
     * Replaces the factory used by {@link #newOf(Class)}, typically once during
     * application start-up.
     *
     * @param newFactory
     *            the factory to use from now on; must not be {@code null}
     * @see #resetToDefaultFactory()
     */
    public static void setFactory(IBeanFactory newFactory) {
        requireNonNull(newFactory, "newFactory");
        factory = newFactory;
    }

    /**
     * Restores the predefined default factory as described in the class
     * documentation.
     */
    public static void resetToDefaultFactory() {
        factory = createDefaultFactory(CodegenIBeanFactory.isRuntimeCompilationAvailable());
    }

    // package-private for testing
    static IBeanFactory createDefaultFactory(boolean runtimeCompilationAvailable) {
        if (runtimeCompilationAvailable) {
            return CodegenIBeanFactory.builder().withDefaultInterfaceSupport().build();
        }
        return ProxyIBeanFactory.builder().withDefaultInterfaceSupport().build();
    }
}
