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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.junit.Test;

/**
 * @author alex@coliper.org
 *
 */
public class IMetaInfoParserTest {

    private static void checkFieldInfo(IBeanFieldMetaInfo meta, String fieldName, Class<?> type,
            String getterName, String setterName) {
        assertEquals(fieldName, meta.fieldName());
        assertSame(type, meta.fieldType());
        assertEquals(getterName, meta.getterMethod().getName());
        assertSame(type, meta.getterMethod().getReturnType());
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
        assertFalse(meta.witherMethod().isPresent());
        assertEquals(1, meta.setterMethod().get().getParameterTypes().length);
        assertSame(type, meta.setterMethod().get().getParameterTypes()[0]);
    }

    private final IBeanMetaInfoParser parser;

    /**
     * @param parser
     */
    public IMetaInfoParserTest() {
        this.parser = new IBeanMetaInfoParser();
    }

    @Test
    public void testSampleBeanClassic() {
        IBeanTypeMetaInfo<SampleBeanClassic> meta = this.parser.parse(SampleBeanClassic.class,
                BeanStyle.CLASSIC, Collections.emptyList());
        assertNotNull(meta);
        assertSame(SampleBeanClassic.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(5, fields.size());
        checkFieldInfo(fields.get(0), "booleanPrimitive", boolean.class, "isBooleanPrimitive",
                "setBooleanPrimitive");
        checkFieldInfo(fields.get(1), "date", Date.class, "getDate", "setDate");
        checkFieldInfo(fields.get(2), "intObject", Integer.class, "getIntObject", "setIntObject");
        checkFieldInfo(fields.get(3), "self", SampleBeanClassic.class, "getSelf", "setSelf");
        checkFieldInfo(fields.get(4), "string", String.class, "getString", "setString");
        assertThat(meta.customEqualsMethod().isPresent()).isFalse();
        assertThat(meta.customHashCodeMethod().isPresent()).isFalse();
    }

    @Test
    public void testSampleBeanFluent() {
        IBeanTypeMetaInfo<SampleBeanFluent> meta = this.parser.parse(SampleBeanFluent.class,
                BeanStyle.FLUENT, Collections.emptyList());
        assertNotNull(meta);
        assertSame(SampleBeanFluent.class, meta.beanType());
        assertSame(BeanStyle.FLUENT, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(5, fields.size());
        checkFieldInfo(fields.get(0), "booleanPrimitive", boolean.class, "booleanPrimitive",
                "booleanPrimitive");
        checkFieldInfo(fields.get(1), "date", Date.class, "date", "date");
        checkFieldInfo(fields.get(2), "intObject", Integer.class, "intObject", "intObject");
        checkFieldInfo(fields.get(3), "self", SampleBeanFluent.class, "self", "self");
        checkFieldInfo(fields.get(4), "string", String.class, "string", "string");
        assertThat(meta.customEqualsMethod().isPresent()).isFalse();
        assertThat(meta.customHashCodeMethod().isPresent()).isFalse();
    }

    @Test
    public void testPrimitivesBean() {
        IBeanTypeMetaInfo<PrimitivesBeanClassic> meta = this.parser
                .parse(PrimitivesBeanClassic.class, BeanStyle.CLASSIC, Collections.emptyList());
        assertNotNull(meta);
        assertSame(PrimitivesBeanClassic.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(16, fields.size());
        checkFieldInfo(fields.get(1), "booleanPrimitive", boolean.class, "isBooleanPrimitive",
                "setBooleanPrimitive");
        checkFieldInfo(fields.get(0), "booleanObject", Boolean.class, "getBooleanObject",
                "setBooleanObject");
        checkFieldInfo(fields.get(3), "bytePrimitive", byte.class, "getBytePrimitive",
                "setBytePrimitive");
        checkFieldInfo(fields.get(2), "byteObject", Byte.class, "getByteObject", "setByteObject");
        checkFieldInfo(fields.get(5), "charPrimitive", char.class, "getCharPrimitive",
                "setCharPrimitive");
        checkFieldInfo(fields.get(4), "charObject", Character.class, "getCharObject",
                "setCharObject");
        checkFieldInfo(fields.get(7), "doublePrimitive", double.class, "getDoublePrimitive",
                "setDoublePrimitive");
        checkFieldInfo(fields.get(6), "doubleObject", Double.class, "getDoubleObject",
                "setDoubleObject");
        checkFieldInfo(fields.get(9), "floatPrimitive", float.class, "getFloatPrimitive",
                "setFloatPrimitive");
        checkFieldInfo(fields.get(8), "floatObject", Float.class, "getFloatObject",
                "setFloatObject");
        checkFieldInfo(fields.get(11), "intPrimitive", int.class, "getIntPrimitive",
                "setIntPrimitive");
        checkFieldInfo(fields.get(10), "intObject", Integer.class, "getIntObject", "setIntObject");
        checkFieldInfo(fields.get(13), "longPrimitive", long.class, "getLongPrimitive",
                "setLongPrimitive");
        checkFieldInfo(fields.get(12), "longObject", Long.class, "getLongObject", "setLongObject");
        checkFieldInfo(fields.get(15), "shortPrimitive", short.class, "getShortPrimitive",
                "setShortPrimitive");
        checkFieldInfo(fields.get(14), "shortObject", Short.class, "getShortObject",
                "setShortObject");
        assertThat(meta.customEqualsMethod().isPresent()).isFalse();
        assertThat(meta.customHashCodeMethod().isPresent()).isFalse();
    }

    @Test
    public void testEmptyBean() {
        IBeanTypeMetaInfo<EmptyBean> meta =
                this.parser.parse(EmptyBean.class, BeanStyle.CLASSIC, Collections.emptyList());
        assertNotNull(meta);
        assertSame(EmptyBean.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(0, fields.size());
        assertThat(meta.customEqualsMethod().isPresent()).isFalse();
        assertThat(meta.customHashCodeMethod().isPresent()).isFalse();
    }

    public static interface A {
        void setIntObject(Integer i);

        Integer getIntObject();
    }

    public static interface B extends A {
        void setBooleanPrimitive(boolean b);

        boolean isBooleanPrimitive();
    }

    public static interface C {
        void setDate(Date d);

        Date getDate();
    }

    public static interface Combined extends B, C {
        //@formatter:off 
        void setString(String s);
        String getString();

        SampleBeanClassic getSelf();
        void setSelf(SampleBeanClassic s);
      //@formatter:on 

    }

    @Test
    public void testCombinedType() {
        IBeanTypeMetaInfo<Combined> meta =
                this.parser.parse(Combined.class, BeanStyle.CLASSIC, Collections.emptyList());
        assertNotNull(meta);
        assertSame(Combined.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(5, fields.size());
        checkFieldInfo(fields.get(0), "booleanPrimitive", boolean.class, "isBooleanPrimitive",
                "setBooleanPrimitive");
        checkFieldInfo(fields.get(1), "date", Date.class, "getDate", "setDate");
        checkFieldInfo(fields.get(2), "intObject", Integer.class, "getIntObject", "setIntObject");
        checkFieldInfo(fields.get(3), "self", SampleBeanClassic.class, "getSelf", "setSelf");
        checkFieldInfo(fields.get(4), "string", String.class, "getString", "setString");
        assertThat(meta.customEqualsMethod().isPresent()).isFalse();
        assertThat(meta.customHashCodeMethod().isPresent()).isFalse();
    }

    public static interface FancyList extends List<String> {
    }

    public static interface ExtendedSampleBean
            extends FancyList, SampleBeanClassic, InvocationHandler {
    }

    @Test
    public void testIgnoredTypes() {
        IBeanTypeMetaInfo<Combined> meta = this.parser.parse(Combined.class, BeanStyle.CLASSIC,
                Arrays.asList(InvocationHandler.class, List.class));
        assertNotNull(meta);
        assertSame(Combined.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(5, fields.size());
        checkFieldInfo(fields.get(0), "booleanPrimitive", boolean.class, "isBooleanPrimitive",
                "setBooleanPrimitive");
        checkFieldInfo(fields.get(1), "date", Date.class, "getDate", "setDate");
        checkFieldInfo(fields.get(2), "intObject", Integer.class, "getIntObject", "setIntObject");
        checkFieldInfo(fields.get(3), "self", SampleBeanClassic.class, "getSelf", "setSelf");
        checkFieldInfo(fields.get(4), "string", String.class, "getString", "setString");
    }

    public static interface BeanWithDefaultAndStatic {
        String getStr();

        void setStr(String s);

        default int strLength() {
            return getStr().length();
        }

        static void someStaticMethod() {
        }
    }

    @Test
    public void testDefaultAndStaticMethods() {
        IBeanTypeMetaInfo<BeanWithDefaultAndStatic> meta =
                this.parser.parse(BeanWithDefaultAndStatic.class, BeanStyle.CLASSIC,
                        Arrays.asList(InvocationHandler.class, List.class));
        assertNotNull(meta);
        assertSame(BeanWithDefaultAndStatic.class, meta.beanType());
        assertSame(BeanStyle.CLASSIC, meta.beanStyle());
        List<IBeanFieldMetaInfo> fields = meta.fieldMetaInfos();
        assertEquals(1, fields.size());
        checkFieldInfo(fields.get(0), "str", String.class, "getStr", "setStr");
    }

    @Test
    public void testCustomEqualsAndHashCode() {
        IBeanTypeMetaInfo<BeanTypeWithCustomEquals> meta = this.parser
                .parse(BeanTypeWithCustomEquals.class, BeanStyle.CLASSIC, Collections.emptyList());
        assertThat(meta.customEqualsMethod().get().getName()).isEqualTo("_equals");
        assertThat(meta.customHashCodeMethod().get().getName()).isEqualTo("_hashCode");
    }

    private static void checkFieldInfoWithWither(IBeanFieldMetaInfo meta, String fieldName,
            Class<?> type, String getterName, String setterName, String witherName) {
        assertEquals(fieldName, meta.fieldName());
        assertSame(type, meta.fieldType());
        assertEquals(getterName, meta.getterMethod().getName());
        assertThat(meta.setterMethod().map(Method::getName))
                .isEqualTo(Optional.ofNullable(setterName));
        assertEquals(witherName, meta.witherMethod().get().getName());
        assertThat(meta.witherMethod().get().getParameterTypes()).containsExactly(type);
    }

    private List<IBeanFieldMetaInfo> parseFields(Class<?> beanType, BeanStyle beanStyle) {
        return this.parser.parse(beanType, beanStyle, Collections.emptyList()).fieldMetaInfos();
    }

    // @formatter:off
    public static interface ClassicWithers {
        // setter and wither
        boolean isActive();
        void setActive(boolean b);
        ClassicWithers withActive(boolean b);

        // setter only
        int getAge();
        void setAge(int i);

        // wither only
        String getName();
        ClassicWithers withName(String s);

        // varargs are arrays, generic types are compared by their raw type
        long[] getNumbers();
        ClassicWithers withNumbers(long... n);
        List<String> getTags();
        ClassicWithers withTags(List<String> l);

        // only the first character of a name is converted, like for setters
        String getURL();
        void setURL(String s);
        ClassicWithers withURL(String s);

        // shortest possible name
        Integer getX();
        ClassicWithers withX(Integer i);
    }
    // @formatter:on

    @Test
    public void testWithersClassic() {
        final List<IBeanFieldMetaInfo> fields =
                parseFields(ClassicWithers.class, BeanStyle.CLASSIC);
        assertEquals(7, fields.size());
        checkFieldInfoWithWither(fields.get(0), "active", boolean.class, "isActive", "setActive",
                "withActive");
        checkFieldInfo(fields.get(1), "age", int.class, "getAge", "setAge");
        checkFieldInfoWithWither(fields.get(2), "name", String.class, "getName", null, "withName");
        checkFieldInfoWithWither(fields.get(3), "numbers", long[].class, "getNumbers", null,
                "withNumbers");
        checkFieldInfoWithWither(fields.get(4), "tags", List.class, "getTags", null, "withTags");
        checkFieldInfoWithWither(fields.get(5), "uRL", String.class, "getURL", "setURL",
                "withURL");
        checkFieldInfoWithWither(fields.get(6), "x", Integer.class, "getX", null, "withX");
    }

    @Test
    public void testFindFieldMetaWithWither() throws Exception {
        final Method wither = ClassicWithers.class.getMethod("withName", String.class);
        assertThat(this.parser
                .parse(ClassicWithers.class, BeanStyle.CLASSIC, Collections.emptyList())
                .findFieldMetaWithMethod(wither).get().fieldName()).isEqualTo("name");
    }

    // @formatter:off
    public static interface OptionalWithers {
        Optional<String> getCity();
        OptionalWithers withCity(String s);

        Optional<String> getName();
        void setName(String s);
        OptionalWithers withName(String s);
    }
    // @formatter:on

    @Test
    public void testWithersWithOptionalGetter() {
        final List<IBeanFieldMetaInfo> fields =
                parseFields(OptionalWithers.class, BeanStyle.CLASSIC_WITH_OPTIONAL);
        assertEquals(2, fields.size());
        checkFieldInfoWithWither(fields.get(0), "city", String.class, "getCity", null, "withCity");
        checkFieldInfoWithWither(fields.get(1), "name", String.class, "getName", "setName",
                "withName");
        assertThat(fields).allMatch(IBeanFieldMetaInfo::hasOptionalSupport);
    }

    // @formatter:off
    public static interface FluentWithers {
        // fluent field names may start with upper case
        String URL();
        FluentWithers withURL(String s);

        Optional<String> city();
        FluentWithers withCity(String s);

        String name();
        FluentWithers name(String s);
        FluentWithers withName(String s);

        // setters of properties whose names start with "with", no withers
        String with();
        FluentWithers with(String s);
        String withTax();
        FluentWithers withTax(String s);
        String withdrawal();
        FluentWithers withdrawal(String s);

        // such a property can have a wither, too
        FluentWithers withWithTax(String s);
    }
    // @formatter:on

    @Test
    public void testWithersFluent() {
        final List<IBeanFieldMetaInfo> fields = parseFields(FluentWithers.class, BeanStyle.FLUENT);
        assertEquals(6, fields.size());
        checkFieldInfoWithWither(fields.get(0), "URL", String.class, "URL", null, "withURL");
        checkFieldInfoWithWither(fields.get(1), "city", String.class, "city", null, "withCity");
        checkFieldInfoWithWither(fields.get(2), "name", String.class, "name", "name", "withName");
        checkFieldInfo(fields.get(3), "with", String.class, "with", "with");
        checkFieldInfoWithWither(fields.get(4), "withTax", String.class, "withTax", "withTax",
                "withWithTax");
        checkFieldInfo(fields.get(5), "withdrawal", String.class, "withdrawal", "withdrawal");
    }

    // @formatter:off
    public static interface WitherBase {
        String getName();
        WitherBase withName(String s);
    }

    public static interface InheritedWither extends WitherBase {
    }

    public static interface CovariantWither extends WitherBase {
        @Override
        CovariantWither withName(String s);
    }

    public static interface GenericWither<T> {
        String getName();
        T withName(String s);
    }

    public static interface BoundWither extends GenericWither<BoundWither> {
    }

    public static interface SubOfBoundWither extends BoundWither {
    }

    public static interface OnlyGetter {
        String getName();
    }

    public static interface OnlyWither {
        OnlyWither withName(String s);
    }

    public static interface SeparateGetterAndWither extends OnlyGetter, OnlyWither {
    }

    public static interface SetterInSubInterface extends WitherBase {
        void setName(String s);
    }
    // @formatter:on

    private void checkNameWither(Class<?> beanType, String setterName, Class<?> returnType) {
        final List<IBeanFieldMetaInfo> fields = parseFields(beanType, BeanStyle.CLASSIC);
        assertEquals(1, fields.size());
        checkFieldInfoWithWither(fields.get(0), "name", String.class, "getName", setterName,
                "withName");
        assertSame(returnType, fields.get(0).witherMethod().get().getReturnType());
    }

    @Test
    public void testInheritedWithers() {
        checkNameWither(WitherBase.class, null, WitherBase.class);
        checkNameWither(InheritedWither.class, null, WitherBase.class);
        checkNameWither(CovariantWither.class, null, CovariantWither.class);
        checkNameWither(BoundWither.class, null, Object.class);
        checkNameWither(SubOfBoundWither.class, null, Object.class);
        checkNameWither(SeparateGetterAndWither.class, null, OnlyWither.class);
        checkNameWither(SetterInSubInterface.class, "setName", WitherBase.class);
    }

    // @formatter:off
    public static interface ExtensionWithWither {
        ExtensionWithWither withSomething(int i);
    }

    public static interface NoWithers extends ExtensionWithWither {
        String getName();
        void setName(String s);

        default NoWithers withName(String s) { return null; }
        default NoWithers withOther(String s) { return null; }
        static NoWithers withStatic(String s) { return null; }
    }
    // @formatter:on

    @Test
    public void testDefaultStaticAndIgnoredMethodsAreNoWithers() {
        final List<IBeanFieldMetaInfo> fields = this.parser.parse(NoWithers.class,
                BeanStyle.CLASSIC, Arrays.asList(ExtensionWithWither.class)).fieldMetaInfos();
        assertEquals(1, fields.size());
        checkFieldInfo(fields.get(0), "name", String.class, "getName", "setName");
    }
}
