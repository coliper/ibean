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

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;

import org.coliper.ibean.IBeanFactory;
import org.junit.Test;

/**
 * Checks that bean interfaces loaded by a class loader other than the one of
 * the IBean library (like in application servers or with Spring Boot DevTools)
 * are supported by {@link CodegenIBeanFactory}.
 */
public class CodegenClassLoaderTest {

    /**
     * Child-first class loader that defines {@link IsolatedBean} itself, so the
     * resulting class is not visible to the class loader of the IBean library.
     */
    private static final class IsolatingClassLoader extends ClassLoader {
        private final String isolatedClassName;

        IsolatingClassLoader(ClassLoader parent, String isolatedClassName) {
            super(parent);
            this.isolatedClassName = isolatedClassName;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.equals(this.isolatedClassName)) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    final String resource = name.replace('.', '/') + ".class";
                    try (InputStream in = getParent().getResourceAsStream(resource)) {
                        final byte[] bytes = in.readAllBytes();
                        c = defineClass(name, bytes, 0, bytes.length);
                    } catch (IOException e) {
                        throw new ClassNotFoundException(name, e);
                    }
                }
                return c;
            }
        }
    }

    @Test
    public void testBeanInterfaceFromOtherClassLoader() throws Exception {
        final ClassLoader isolatingLoader = new IsolatingClassLoader(
                getClass().getClassLoader(), IsolatedBean.class.getName());
        final Class<?> isolatedType = isolatingLoader.loadClass(IsolatedBean.class.getName());
        assertThat(isolatedType).isNotSameAs(IsolatedBean.class);

        final IBeanFactory factory = CodegenIBeanFactory.builder().build();
        final Object bean = factory.create(isolatedType);

        assertThat(isolatedType.isInstance(bean)).isTrue();
        isolatedType.getMethod("setName", String.class).invoke(bean, "John");
        assertThat(isolatedType.getMethod("getName").invoke(bean)).isEqualTo("John");
    }

    @Test
    public void testSameBeanTypeFromOwnClassLoaderStillWorks() {
        final IBeanFactory factory = CodegenIBeanFactory.builder().build();
        final IsolatedBean bean = factory.create(IsolatedBean.class);
        bean.setName("Mary");
        assertThat(bean.getName()).isEqualTo("Mary");
    }
}
