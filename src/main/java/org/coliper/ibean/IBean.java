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
 * Used for creating new IBean instances.
 * <p>
 * Sample:<br>
 * 
 * <pre>
 * <code>
 *     SomeBeanType bean = IBean.newOf(SomeBeanType.class);
 * </code>
 * </pre>
 * 
 * <br>
 * {@code SomeBeanType} needs to be a valid IBean interface type. See also
 * {@link IBeanFactory} for a explanation what interfaces build up a valid IBean
 * type. <br>
 * See <a href="{@docRoot}/org/coliper/ibean/package-summary.html">here</a> for
 * a more general overview over <em>IBean</em> framework and some sample usages
 * of class {@code IBean}.
 * <p>
 * In many cases {@code IBean} is the main - and sometimes even only - class
 * that needs to be used from the <em>IBean</em> framework. Basically
 * {@code IBean} is just a convenience class that is supposed to be used as a
 * singleton and that holds a static instance of a {@link IBeanFactory} which
 * does the actual job of bean creation.
 * <p>
 * In most scenarios only one {@code IBeanFactory} is needed and this factory
 * can be made available to rest of the code using {@code IBean}. {@code IBean}
 * contains a preset default factory. If a customized factory should be used
 * instead the static instance can be changed via
 * {@link #setFactory(IBeanFactory)}. See also {@link CodegenIBeanFactory} for
 * how to create customized factories. <br>
 * The predefined {@link IBeanFactory} inside {@code IBean} has following
 * characteristics:
 * <ul>
 * <li>It is a {@link CodegenIBeanFactory}, which compiles a plain Java class for
 * each bean type at runtime. Only if runtime compilation is not possible in the
 * current environment (see
 * {@link CodegenIBeanFactory#isRuntimeCompilationAvailable()}), for example in
 * a GraalVM native image, a {@link ProxyIBeanFactory} is used as a
 * fallback.</li>
 * <li>It supports bean interfaces using the default Java bean style
 * ({@link ClassicBeanStyle})</li>
 * <li>It supports all built in extension interfaces.</li>
 * <li>It uses {@link ToStringStyle#SHORT_PREFIX_STYLE}.</li>
 * </ul>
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
     *            the factory to use from now on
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
