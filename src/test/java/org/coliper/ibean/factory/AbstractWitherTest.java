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
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanMetaInfoParser;
import org.coliper.ibean.InvalidIBeanTypeException;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.GsonSerializerDeserializerForIBeans;
import org.coliper.ibean.extension.GsonSupport;
import org.coliper.ibean.extension.Jackson2ModuleForIBeans;
import org.coliper.ibean.extension.Jackson2Support;
import org.coliper.ibean.extension.Jackson3ModuleForIBeans;
import org.coliper.ibean.extension.Jackson3Support;
import org.coliper.ibean.extension.LazyInit;
import org.coliper.ibean.extension.ModificationAwareExt;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.extension.custom.StatefulExtensionHandler;
import org.coliper.ibean.extension.custom.StatelessExtensionHandler;
import org.junit.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import tools.jackson.databind.json.JsonMapper;

/**
 * Tests wither methods like {@code withName(String)}, which return a changed
 * copy of a bean.
 */
public abstract class AbstractWitherTest extends AbstractFactoryTest {

    // ---- custom extensions, registered by the subclasses

    public static interface Trimmed {
    }

    public static class TrimmedHandler extends StatelessExtensionHandler {
        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            return newValue instanceof String ? ((String) newValue).trim() : newValue;
        }
    }

    public static interface SetterCount {
        int setterCount();
    }

    public static class SetterCountHandler extends StatefulExtensionHandler
            implements SetterCount {
        private int count = 0;

        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            this.count++;
            return newValue;
        }

        @Override
        public int setterCount() {
            return this.count;
        }
    }

    // ---- all kinds of properties

    // @formatter:off
    public static interface Both {
        String getName();
        void setName(String s);
        Both withName(String s);

        int getAge();
        void setAge(int i);
        Both withAge(int i);

        boolean isActive();
        void setActive(boolean b);
        Both withActive(boolean b);

        List<String> getTags();
        void setTags(List<String> l);
        Both withTags(List<String> l);

        long[] getNumbers();
        void setNumbers(long[] n);
        Both withNumbers(long... n);

        // no wither
        String getComment();
        void setComment(String s);
    }

    public static interface WitherOnly {
        String getName();
        WitherOnly withName(String s);

        double getSize();
        WitherOnly withSize(double d);
    }
    // @formatter:on

    private Both newBoth() {
        final Both bean = this.factory.create(Both.class);
        bean.setName("John");
        bean.setAge(42);
        bean.setTags(new ArrayList<>(List.of("a")));
        bean.setComment("comment");
        return bean;
    }

    @Test
    public void testWitherAndSetter() {
        final Both bean = newBoth();
        final Both copy = bean.withName("Paul");
        assertThat(copy).isNotSameAs(bean).isNotEqualTo(bean);
        assertThat(copy.getName()).isEqualTo("Paul");
        assertThat(copy.getAge()).isEqualTo(42);
        assertThat(copy.getComment()).isEqualTo("comment");
        assertThat(bean).isEqualTo(newBoth());

        // the copy is independent of the original
        copy.setAge(1);
        bean.setComment("changed");
        assertThat(bean.getAge()).isEqualTo(42);
        assertThat(copy.getComment()).isEqualTo("comment");
    }

    @Test
    public void testAllKindsOfTypes() {
        final Both copy = newBoth().withAge(7).withActive(true).withTags(null).withNumbers(1, 2);
        assertThat(copy.getAge()).isEqualTo(7);
        assertThat(copy.isActive()).isTrue();
        assertThat(copy.getTags()).isNull();
        assertThat(copy.getNumbers()).containsExactly(1, 2);
        assertThat(copy.getName()).isEqualTo("John");
    }

    @Test
    public void testCopyIsShallow() {
        final Both bean = newBoth();
        assertThat(bean.withAge(7).getTags()).isSameAs(bean.getTags());
    }

    @Test
    public void testSameValueCreatesNewBean() {
        final Both bean = newBoth();
        assertThat(bean.withName(bean.getName())).isNotSameAs(bean).isEqualTo(bean);
    }

    @Test
    public void testWitherWithoutSetter() {
        final WitherOnly empty = this.factory.create(WitherOnly.class);
        final WitherOnly bean = empty.withName("x").withSize(1.5);
        assertThat(bean.getName()).isEqualTo("x");
        assertThat(bean.getSize()).isEqualTo(1.5);
        assertThat(empty.getName()).isNull();
        assertThat(bean).isEqualTo(empty.withSize(1.5).withName("x"));
        assertThat(bean.hashCode()).isEqualTo(empty.withSize(1.5).withName("x").hashCode());
        assertThat(bean.toString()).endsWith("WitherOnly[name=x,size=1.5]");
    }

    @Test
    public void testMetaInfo() throws Exception {
        final IBeanMetaInfoParser parser = new IBeanMetaInfoParser();
        IBeanFieldMetaInfo meta = parser.parse(WitherOnly.class, BeanStyle.CLASSIC, List.of())
                .findFieldMetaWithFieldName("name").get();
        assertThat(meta.setterMethod()).isEmpty();
        assertThat(meta.witherMethod())
                .contains(WitherOnly.class.getMethod("withName", String.class));

        meta = parser.parse(Both.class, BeanStyle.CLASSIC, List.of())
                .findFieldMetaWithFieldName("comment").get();
        assertThat(meta.setterMethod())
                .contains(Both.class.getMethod("setComment", String.class));
        assertThat(meta.witherMethod()).isEmpty();
    }

    // ---- inheritance

    // @formatter:off
    public static interface Named {
        String getName();
        Named withName(String s);
    }

    public static interface Employee extends Named {
        @Override
        Employee withName(String s);

        int getNo();
        void setNo(int no);
    }

    public static interface Tagged<T> {
        String getTag();
        T withTag(String s);
    }

    public static interface Document extends Tagged<Document> {
        int getNo();
        void setNo(int no);
    }

    public static interface SpecialDocument extends Document {
    }

    public static interface ReadOnly {
        String getName();
        ReadOnly withName(String s);

        public static interface Builder extends ReadOnly {
            void setName(String s);
        }
    }

    public static interface HasGetter {
        String getName();
    }

    public static interface HasWither {
        HasWither withName(String s);
    }

    public static interface Separate extends HasGetter, HasWither {
    }

    public static interface WithDefault extends Named {
        default WithDefault withFullName(String s) {
            return (WithDefault) withName("full " + s);
        }
    }
    // @formatter:on

    @Test
    public void testCovariantOverride() {
        final Employee bean = this.factory.create(Employee.class);
        bean.setNo(3);
        final Employee copy = bean.withName("x");
        assertThat(copy.getName()).isEqualTo("x");
        assertThat(copy.getNo()).isEqualTo(3);
        // called with the signature of the super interface
        final Named named = ((Named) bean).withName("y");
        assertThat(named).isInstanceOf(Employee.class);
        assertThat(named.getName()).isEqualTo("y");
    }

    @Test
    public void testGenericReturnType() {
        final Document bean = this.factory.create(Document.class);
        bean.setNo(3);
        final Document copy = bean.withTag("x");
        assertThat(copy.getTag()).isEqualTo("x");
        assertThat(copy.getNo()).isEqualTo(3);
        assertThat(this.factory.create(SpecialDocument.class).withTag("y"))
                .isInstanceOf(SpecialDocument.class);
    }

    @Test
    public void testBuilder() {
        final ReadOnly.Builder builder = this.factory.create(ReadOnly.Builder.class);
        builder.setName("x");
        final ReadOnly copy = builder.withName("y");
        assertThat(copy).isInstanceOf(ReadOnly.Builder.class);
        assertThat(copy.getName()).isEqualTo("y");
        assertThat(builder.getName()).isEqualTo("x");
    }

    @Test
    public void testGetterAndWitherInSeparateInterfaces() {
        final HasWither copy = this.factory.create(Separate.class).withName("x");
        assertThat(((Separate) copy).getName()).isEqualTo("x");
    }

    @Test
    public void testDefaultMethodIsNoWither() {
        assertThat(this.factory.create(WithDefault.class).withFullName("x").getName())
                .isEqualTo("full x");
    }

    // ---- bean styles

    // @formatter:off
    public static interface Fluent {
        String name();
        Fluent name(String s);
        Fluent withName(String s);

        Optional<String> city();
        Fluent withCity(String s);

        // properties whose names start with "with"
        String withdrawal();
        Fluent withdrawal(String s);

        String withTax();
        Fluent withTax(String s);
    }

    public static interface ClassicOptional {
        Optional<Integer> getAge();
        ClassicOptional withAge(Integer i);
    }
    // @formatter:on

    @Test
    public void testFluentStyle() {
        final Fluent bean = this.factoryFluent.create(Fluent.class).name("John");
        assertThat(bean.withdrawal("w")).isSameAs(bean);
        assertThat(bean.withTax("t")).isSameAs(bean);

        final Fluent copy = bean.withName("Paul").withCity("Springfield");
        assertThat(bean.name()).isEqualTo("John");
        assertThat(bean.city()).isEmpty();
        assertThat(copy.name()).isEqualTo("Paul");
        assertThat(copy.city()).contains("Springfield");
        assertThat(copy.withdrawal()).isEqualTo("w");
        assertThat(copy.withTax()).isEqualTo("t");
        assertThat(copy.withCity(null).city()).isEmpty();
    }

    @Test
    public void testClassicStyleWithOptional() {
        final ClassicOptional bean = createBeanFactory(BeanStyle.CLASSIC_WITH_OPTIONAL)
                .create(ClassicOptional.class);
        assertThat(bean.withAge(3).getAge()).contains(3);
        assertThat(bean.getAge()).isEmpty();
    }

    // ---- extension interfaces

    // @formatter:off
    public static interface Extended extends Freezable<Extended>, ModificationAwareExt {
        String getName();
        void setName(String s);
        Extended withName(String s);

        int getAge();
        void setAge(int i);
    }

    public static interface CustomExtended extends Trimmed, SetterCount {
        String getName();
        void setName(String s);
        CustomExtended withName(String s);

        int getAge();
        CustomExtended withAge(int i);
    }

    public static interface Child extends LazyInit {
        String getName();
        Child withName(String s);
    }

    public static interface Parent extends LazyInit {
        Child getChild();
        Parent withChild(Child c);
    }
    // @formatter:on

    @Test
    public void testFrozenBean() {
        final Extended bean = this.factory.create(Extended.class);
        bean.freeze();
        final Extended copy = bean.withName("x");
        assertThat(copy.isFrozen()).isFalse();
        copy.setAge(3);
        assertThat(bean.isFrozen()).isTrue();
        assertThat(bean.getName()).isNull();
    }

    @Test
    public void testModificationAware() {
        final Extended bean = this.factory.create(Extended.class);
        bean.setAge(3);
        final Extended copy = bean.withName("x");
        assertThat(copy.getModifiedFieldNames()).containsExactly("name");
        assertThat(copy.getAge()).isEqualTo(3);
        assertThat(bean.getModifiedFieldNames()).containsExactly("age");
    }

    @Test
    public void testCustomExtensions() {
        final CustomExtended bean = this.factory.create(CustomExtended.class);
        bean.setName(" a ");
        bean.setName(" b ");
        final CustomExtended copy = bean.withName(" c ");
        assertThat(copy.getName()).isEqualTo("c");
        assertThat(copy.setterCount()).isEqualTo(1);
        assertThat(bean.getName()).isEqualTo("b");
        assertThat(bean.setterCount()).isEqualTo(2);
        assertThat(copy.withAge(5).getAge()).isEqualTo(5);
    }

    @Test
    public void testLazyInit() {
        final Parent bean = this.factory.create(Parent.class);
        assertThat(bean.getChild().getName()).isNull();
        final Parent copy = bean.withChild(bean.getChild().withName("x"));
        assertThat(copy.getChild().getName()).isEqualTo("x");
        assertThat(bean.getChild().getName()).isNull();
    }

    // ---- JSON

    // @formatter:off
    public static interface Json extends GsonSupport, Jackson2Support, Jackson3Support {
        String getName();
        Json withName(String s);

        int getAge();
        Json withAge(int i);
    }
    // @formatter:on

    @Test
    public void testJsonWithoutSetters() throws Exception {
        final IBeanFactory f = this.factory;
        final Json bean = f.create(Json.class).withName("x").withAge(3);

        final Gson gson = new GsonBuilder().registerTypeHierarchyAdapter(GsonSupport.class,
                new GsonSerializerDeserializerForIBeans(f)).create();
        assertThat(gson.fromJson(gson.toJson(bean), Json.class)).isEqualTo(bean);

        final ObjectMapper jackson2 = new ObjectMapper();
        jackson2.registerModule(new Jackson2ModuleForIBeans(f));
        assertThat(jackson2.readValue(jackson2.writeValueAsString(bean), Json.class))
                .isEqualTo(bean);

        final JsonMapper jackson3 =
                JsonMapper.builder().addModule(new Jackson3ModuleForIBeans(f)).build();
        assertThat(jackson3.readValue(jackson3.writeValueAsString(bean), Json.class))
                .isEqualTo(bean);
    }

    // ---- invalid bean types

    // @formatter:off
    public static interface NoGetter {
        String getName();
        void setName(String s);
        NoGetter withNme(String s);
    }

    public static interface WrongType {
        long getAge();
        void setAge(long l);
        WrongType withAge(int i);
    }

    public static interface WrongTypeNoSetter {
        long getAge();
        WrongTypeNoSetter withAge(int i);
    }

    public static interface WrongReturnType {
        String getName();
        Named withName(String s);
    }

    public static interface VoidReturnType {
        String getName();
        void withName(String s);
    }

    public static interface SubReturnType {
        String getName();
        Sub withName(String s);

        public static interface Sub extends SubReturnType {
        }
    }

    public static interface WrongTypeVariable extends Tagged<Document> {
    }

    public static interface TwoParameters {
        String getName();
        TwoParameters withName(String s, String t);
    }
    // @formatter:on

    private void assertInvalid(Class<?> beanType, String message) {
        assertThatExceptionOfType(InvalidIBeanTypeException.class)
                .isThrownBy(() -> this.factory.create(beanType)).withMessageContaining(message);
    }

    @Test
    public void testInvalidWithers() {
        assertInvalid(NoGetter.class, "missing getter for wither");
        assertInvalid(WrongType.class, "incompatible types");
        assertInvalid(WrongTypeNoSetter.class, "incompatible types");
        assertInvalid(WrongReturnType.class, "does not return the bean type");
        assertInvalid(VoidReturnType.class, "does not return the bean type");
        assertInvalid(SubReturnType.class, "does not return the bean type");
        assertInvalid(WrongTypeVariable.class, "does not return the bean type");
        assertInvalid(TwoParameters.class, "is not getter, setter or wither");
        assertThat(this.factory.create(SubReturnType.Sub.class).withName("x").getName())
                .isEqualTo("x");
    }
}
