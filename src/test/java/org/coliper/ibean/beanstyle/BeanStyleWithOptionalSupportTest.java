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

package org.coliper.ibean.beanstyle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanMetaInfoParser;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.junit.Test;

/**
 * @author alex@coliper.org
 *
 */
public class BeanStyleWithOptionalSupportTest {

    public static interface ClassicBeanWithOptional {

      //@formatter:off 
          void setIntObject(Integer i);
          Optional<Integer> getIntObject();

          void setBooleanPrimitive(boolean b);
          boolean isBooleanPrimitive();

          void setDate(Date d);
          Date getDate();

          void setString(String s);
          String getString();

          Optional<ClassicBeanWithOptional> getSelf();
          void setSelf(ClassicBeanWithOptional s);
      //@formatter:on    
    }

    public static interface FluentBeanWithOptional {

      //@formatter:off 
          FluentBeanWithOptional intObject(Integer i);
          Optional<Integer> intObject();

          FluentBeanWithOptional booleanPrimitive(boolean b);
          boolean booleanPrimitive();

          FluentBeanWithOptional date(Date d);
          Date date();

          FluentBeanWithOptional string(String s);
          String string();

          Optional<FluentBeanWithOptional> self();
          FluentBeanWithOptional self(FluentBeanWithOptional s);
      //@formatter:on    
    }

    private static void checkFieldInfo(IBeanFieldMetaInfo meta, String fieldName, Class<?> type,
            String getterName, String setterName) {
        assertEquals(fieldName, meta.fieldName());
        assertSame(type, meta.fieldType());
        assertEquals(getterName, meta.getterMethod().getName());
        assertEquals(0, meta.getterMethod().getParameterTypes().length);
        assertEquals(setterName, meta.setterMethod().get().getName());
        if (getterName.equals(setterName)) {
            // we "guess" fluent style
            assertSame(meta.getterMethod().getDeclaringClass(),
                    meta.setterMethod().get().getReturnType());
        } else {
            // classic style
            assertSame(void.class, meta.setterMethod().get().getReturnType());
        }
        assertEquals(1, meta.setterMethod().get().getParameterTypes().length);
        assertSame(type, meta.setterMethod().get().getParameterTypes()[0]);
    }

    private final IBeanMetaInfoParser parser;

    /**
     * @param parser
     */
    public BeanStyleWithOptionalSupportTest() {
        this.parser = new IBeanMetaInfoParser();
    }

    @Test
    public void testClassicBeanWithOptional() {
        IBeanTypeMetaInfo<ClassicBeanWithOptional> meta =
                this.parser.parse(ClassicBeanWithOptional.class, BeanStyle.CLASSIC_WITH_OPTIONAL,
                        Collections.emptyList());
        assertNotNull(meta);
        assertSame(ClassicBeanWithOptional.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC_WITH_OPTIONAL, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(5, fields.size());
        checkFieldInfo(fields.get(0), "booleanPrimitive", boolean.class, "isBooleanPrimitive",
                "setBooleanPrimitive");
        checkFieldInfo(fields.get(1), "date", Date.class, "getDate", "setDate");
        checkFieldInfo(fields.get(2), "intObject", Integer.class, "getIntObject", "setIntObject");
        checkFieldInfo(fields.get(3), "self", ClassicBeanWithOptional.class, "getSelf", "setSelf");
        checkFieldInfo(fields.get(4), "string", String.class, "getString", "setString");
    }

    @Test
    public void testFluentBeanWithOptional() {
        IBeanTypeMetaInfo<FluentBeanWithOptional> meta = this.parser
                .parse(FluentBeanWithOptional.class, BeanStyle.FLUENT, Collections.emptyList());
        assertNotNull(meta);
        assertSame(FluentBeanWithOptional.class, meta.beanType());
        assertSame(BeanStyle.FLUENT, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(5, fields.size());
        checkFieldInfo(fields.get(0), "booleanPrimitive", boolean.class, "booleanPrimitive",
                "booleanPrimitive");
        checkFieldInfo(fields.get(1), "date", Date.class, "date", "date");
        checkFieldInfo(fields.get(2), "intObject", Integer.class, "intObject", "intObject");
        checkFieldInfo(fields.get(3), "self", FluentBeanWithOptional.class, "self", "self");
        checkFieldInfo(fields.get(4), "string", String.class, "string", "string");
    }

    @Test
    public void testGetterSetter() throws Exception {
        FluentBeanWithOptional bean = ProxyIBeanFactory.builder().withDefaultInterfaceSupport()
                .withBeanStyle(BeanStyle.FLUENT).build().create(FluentBeanWithOptional.class);
        assertThat(bean.date()).isNull();
        assertThat(bean.intObject().isPresent()).isFalse();
        assertThat(bean.self().isPresent()).isFalse();

        final Date now = new Date();
        bean.date(now).self(bean).intObject(Integer.valueOf(7));
        assertThat(bean.date()).isSameAs(now);
        assertThat(bean.intObject().get().intValue()).isEqualTo(7);
        assertThat(bean.self().get()).isSameAs(bean);

        bean.date(null).self(null).intObject(null);
        assertThat(bean.date()).isNull();
        assertThat(bean.intObject().isPresent()).isFalse();
        assertThat(bean.self().isPresent()).isFalse();
    }

}
