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

package org.coliper.ibean.factory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.junit.Test;

/**
 * Getters returning {@link Optional} in the bean styles with Optional support.
 */
public abstract class AbstractOptionalGetterTest extends AbstractFactoryTest {

    public static interface FluentBean {
        Optional<String> name();

        FluentBean name(String n);

        Integer count(); // plain getter in the same bean

        FluentBean count(Integer c);
    }

    public static interface ClassicOptionalBean {
        Optional<String> getName();

        void setName(String n);

        Integer getCount();

        void setCount(Integer c);
    }

    @Test
    public void testFluentStyleOptionalGetter() {
        FluentBean bean = this.factoryFluent.create(FluentBean.class);
        assertThat(bean.name()).isEmpty();
        assertThat(bean.count()).isNull();

        bean.name("John").count(3);
        assertThat(bean.name()).contains("John");
        assertThat(bean.count()).isEqualTo(3);

        bean.name(null);
        assertThat(bean.name()).isEmpty();
    }

    @Test
    public void testClassicWithOptionalStyleOptionalGetter() {
        IBeanFactory factory = createBeanFactory(BeanStyle.CLASSIC_WITH_OPTIONAL);
        ClassicOptionalBean bean = factory.create(ClassicOptionalBean.class);
        assertThat(bean.getName()).isEmpty();
        assertThat(bean.getCount()).isNull();

        bean.setName("John");
        assertThat(bean.getName()).contains("John");

        bean.setName(null);
        assertThat(bean.getName()).isEmpty();
    }
}
