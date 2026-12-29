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

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;

import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.junit.After;
import org.junit.Test;

public class IBeanDefaultFactoryTest {

    public static interface Person extends Freezable<Person> {
        String getName();

        void setName(String n);
    }

    @After
    public void resetFactory() {
        IBean.resetToDefaultFactory();
    }

    @Test
    public void testRuntimeCompilationIsAvailableInTestJvm() {
        assertThat(CodegenIBeanFactory.isRuntimeCompilationAvailable()).isTrue();
        // result is cached and stable
        assertThat(CodegenIBeanFactory.isRuntimeCompilationAvailable()).isTrue();
    }

    @Test
    public void testDefaultFactoryCompilesBeans() {
        IBean.resetToDefaultFactory();
        Person person = IBean.newOf(Person.class);
        person.setName("John");

        assertThat(Proxy.isProxyClass(person.getClass())).isFalse();
        assertThat(person.getName()).isEqualTo("John");
        // built-in extensions are supported by the default factory
        assertThat(person.freeze().isFrozen()).isTrue();
    }

    @Test
    public void testDefaultFactoryChoice() {
        assertThat(IBean.createDefaultFactory(true)).isInstanceOf(CodegenIBeanFactory.class);
        assertThat(IBean.createDefaultFactory(false)).isInstanceOf(ProxyIBeanFactory.class);
    }

    @Test
    public void testFallbackFactorySupportsSameBeans() {
        IBeanFactory fallback = IBean.createDefaultFactory(false);
        Person person = fallback.create(Person.class);
        person.setName("Mary");

        assertThat(Proxy.isProxyClass(person.getClass())).isTrue();
        assertThat(person.getName()).isEqualTo("Mary");
        assertThat(person.freeze().isFrozen()).isTrue();
    }
}
