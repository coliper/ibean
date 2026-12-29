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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.ModificationAware;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.coliper.ibean.util.OptionalDependencies;

/**
 * Typical bean usage without any JSON support. Executed by
 * {@link OptionalJsonDependenciesTest} in a class loader that does not see Gson
 * or Jackson, to prove that these libraries are optional.
 */
public class NoJsonLibrariesScenario implements Runnable {

    public static interface Person extends Freezable<Person>, ModificationAware {
        String getName();

        void setName(String n);
    }

    @Override
    public void run() {
        checkFactory(null); // default factory of IBean
        checkFactory(CodegenIBeanFactory.builder().withDefaultInterfaceSupport().build());
        checkFactory(ProxyIBeanFactory.builder().withDefaultInterfaceSupport().build());
        checkExplicitJsonSupportFailsWithClearMessage();
    }

    private static void checkExplicitJsonSupportFailsWithClearMessage() {
        assertThat(OptionalDependencies.isGsonAvailable()).isFalse();
        assertThat(OptionalDependencies.isJackson2Available()).isFalse();
        assertThat(OptionalDependencies.isJackson3Available()).isFalse();

        // GsonSupport can be loaded without Gson, only using it fails
        final Class<?> gsonSupport;
        try {
            gsonSupport = Class.forName("org.coliper.ibean.extension.GsonSupport");
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
        assertThatThrownBy(
                () -> CodegenIBeanFactory.builder().withBuiltInInterfaceSupport(gsonSupport))
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("requires Gson");

        // Jackson2Support and Jackson3Support extend a Jackson type, so they
        // cannot even be loaded
        assertThatThrownBy(() -> Class.forName("org.coliper.ibean.extension.Jackson2Support"))
                .isInstanceOf(NoClassDefFoundError.class);
        assertThatThrownBy(() -> Class.forName("org.coliper.ibean.extension.Jackson3Support"))
                .isInstanceOf(NoClassDefFoundError.class);
    }

    private static void checkFactory(IBeanFactory factory) {
        Person person = factory == null ? IBean.newOf(Person.class) : factory.create(Person.class);
        person.setName("John");
        assertThat(person.getName()).isEqualTo("John");
        assertThat(person.isModified()).isTrue();
        assertThat(person.freeze().isFrozen()).isTrue();
        assertThat(person.toString()).contains("name=John");
    }
}
