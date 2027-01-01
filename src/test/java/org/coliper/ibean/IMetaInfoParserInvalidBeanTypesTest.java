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

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.Test;

/**
 * @author alex@coliper.org
 *
 */
public class IMetaInfoParserInvalidBeanTypesTest {

    private final IBeanMetaInfoParser parser;

    /**
     * @param parser
     */
    public IMetaInfoParserInvalidBeanTypesTest() {
        this.parser = new IBeanMetaInfoParser();
    }

    // @formatter:off
    public static abstract class AbstractClass {
        abstract void setX(int i);
        abstract int getX();
    } 
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testAbstractClass() {
        this.parser.parse(AbstractClass.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static class RegularClass {
        void setX(int i) {};
        int getX() { return 0; }
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testRegularClass() {
        this.parser.parse(RegularClass.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface IncompatibleTypes {
        void setX(Boolean b);
        boolean getX();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testIncompatibleTypes() {
        this.parser.parse(IncompatibleTypes.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface IncompatibleDerivedTypes {
        void x(Collection<?> b);
        List<?> x();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testIncompatibleDerivedTypes() {
        this.parser.parse(IncompatibleDerivedTypes.class, BeanStyle.FLUENT,
                Collections.emptyList());
    }

    // @formatter:off
    public static interface IncompatibleNames {
        void setX(int i);
        int getY();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testIncompatibleNames() {
        this.parser.parse(IncompatibleNames.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface IncompatibleCapitalization {
        void somefield(int i);
        int someField();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testIncompatibleCapitalization() {
        this.parser.parse(IncompatibleCapitalization.class, BeanStyle.FLUENT,
                Collections.emptyList());
    }

    public static interface OnlySetter {
        void setX(int i);
    }

    @Test(expected = InvalidIBeanTypeException.class)
    public void testOnlySetter() {
        this.parser.parse(OnlySetter.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    public static interface OnlyGetter {
        int getX();
    }

    @Test(expected = InvalidIBeanTypeException.class)
    public void testOnlyGetter() {
        this.parser.parse(OnlyGetter.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface ShortNames {
        void set(String s);
        String get();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testShortNames() {
        this.parser.parse(ShortNames.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface IncompatibleSubtype {
        void setX(List<String> l);
        ArrayList<String> getX();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testIncompatibleSubtype() {
        this.parser.parse(IncompatibleSubtype.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface SetterWithMoreParams {
        void setX(int x, int y);
        int getX();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testSetterWithMoreParams() {
        this.parser.parse(SetterWithMoreParams.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface GetterWithParam {
        void setX(byte b);
        byte getX(byte b);
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testGetterWithParam() {
        this.parser.parse(GetterWithParam.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface WrongSetterPrefix {
        void SetX(String x);
        String getX();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testWrongSetterPrefix() {
        this.parser.parse(WrongSetterPrefix.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    // @formatter:off
    public static interface WrongGetterPrefix {
        void setX(Boolean b);
        Boolean GetX();
    }
    // @formatter:on

    @Test(expected = InvalidIBeanTypeException.class)
    public void testWrongGetterPrefix() {
        this.parser.parse(WrongGetterPrefix.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    @Test(expected = InvalidIBeanTypeException.class)
    public void testWrongStyle1() {
        this.parser.parse(SampleBeanFluent.class, BeanStyle.CLASSIC, Collections.emptyList());
    }

    @Test(expected = InvalidIBeanTypeException.class)
    public void testWrongStyle2() {
        this.parser.parse(SampleBeanClassic.class, BeanStyle.FLUENT, Collections.emptyList());
    }

    // ---- withers

    private void assertInvalid(Class<?> beanType, BeanStyle beanStyle, String message) {
        assertThatExceptionOfType(InvalidIBeanTypeException.class)
                .isThrownBy(
                        () -> this.parser.parse(beanType, beanStyle, Collections.emptyList()))
                .withMessageContaining(message);
    }

    // @formatter:off
    public static interface OnlyWither {
        OnlyWither withX(int i);
    }

    public static interface SetterAndWither {
        void setX(int i);
        SetterAndWither withX(int i);
    }

    public static interface WitherForOtherProperty {
        int getX();
        void setX(int i);
        WitherForOtherProperty withY(int i);
    }

    public static interface WitherWithWrongCapitalization {
        int getSomeField();
        WitherWithWrongCapitalization withSomefield(int i);
    }
    // @formatter:on

    @Test
    public void testWitherWithoutGetter() {
        final String message = "missing getter for wither";
        assertInvalid(OnlyWither.class, BeanStyle.CLASSIC, message);
        assertInvalid(OnlyWither.class, BeanStyle.CLASSIC_WITH_OPTIONAL, message);
        assertInvalid(OnlyWither.class, BeanStyle.FLUENT, message);
        assertInvalid(SetterAndWither.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherForOtherProperty.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherWithWrongCapitalization.class, BeanStyle.CLASSIC, message);
    }

    // @formatter:off
    public static interface OnlyOneWither {
        int getX();
        OnlyOneWither withX(int i);
        int getY();
    }

    public static interface DefaultWither {
        int getX();
        default DefaultWither withX(int i) { return this; }
    }

    public static interface WitherIsSetterOfOtherProperty {
        String name();
        String withName();
        // the setter of "withName", therefore "name" has neither setter nor wither
        WitherIsSetterOfOtherProperty withName(String s);
    }
    // @formatter:on

    @Test
    public void testGetterWithoutSetterAndWither() {
        final String message = "missing setter or wither for getter";
        assertInvalid(OnlyGetter.class, BeanStyle.CLASSIC, message);
        assertInvalid(OnlyOneWither.class, BeanStyle.CLASSIC, message);
        assertInvalid(DefaultWither.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherIsSetterOfOtherProperty.class, BeanStyle.FLUENT, message);
    }

    // @formatter:off
    public static interface WitherTypeDiffersFromGetter {
        boolean getX();
        WitherTypeDiffersFromGetter withX(Boolean b);
    }

    public static interface WitherTypeDiffersFromGetterAndSetter {
        long getX();
        void setX(long l);
        WitherTypeDiffersFromGetterAndSetter withX(int i);
    }

    public static interface WitherTypeIsSuperType {
        ArrayList<String> getX();
        WitherTypeIsSuperType withX(List<String> l);
    }

    public static interface WitherTypeIsOptional {
        Optional<String> getX();
        void setX(String s);
        WitherTypeIsOptional withX(Optional<String> s);
    }

    public static interface OptionalGetter {
        Optional<String> getX();
        OptionalGetter withX(String s);
    }

    public static interface FluentWitherTypeDiffers {
        long x();
        FluentWitherTypeDiffers x(long l);
        FluentWitherTypeDiffers withX(int i);
    }
    // @formatter:on

    @Test
    public void testWitherWithWrongParameterType() {
        final String message = "incompatible types";
        assertInvalid(WitherTypeDiffersFromGetter.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherTypeDiffersFromGetterAndSetter.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherTypeIsSuperType.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherTypeIsOptional.class, BeanStyle.CLASSIC_WITH_OPTIONAL, message);
        // valid in CLASSIC_WITH_OPTIONAL only
        assertInvalid(OptionalGetter.class, BeanStyle.CLASSIC, message);
        assertInvalid(FluentWitherTypeDiffers.class, BeanStyle.FLUENT, message);
    }

    // @formatter:off
    public static interface WitherReturnsVoid {
        int getX();
        void withX(int i);
    }

    public static interface WitherReturnsObject {
        int getX();
        Object withX(int i);
    }

    public static interface WitherReturnsPropertyType {
        int getX();
        int withX(int i);
    }

    public static interface WitherReturnsOtherBean {
        int getX();
        WitherReturnsObject withX(int i);
    }

    public static interface WitherReturnsSubInterface {
        int getX();
        Sub withX(int i);

        public static interface Sub extends WitherReturnsSubInterface {
        }
    }

    public static interface GenericWither<T> {
        int getX();
        T withX(int i);
    }

    public static interface GenericWitherWithOtherBean extends GenericWither<OnlyGetter> {
    }

    @SuppressWarnings("rawtypes")
    public static interface GenericWitherRaw extends GenericWither {
    }
    // @formatter:on

    @Test
    public void testWitherWithWrongReturnType() {
        final String message = "does not return the bean type or one of its super interfaces";
        assertInvalid(WitherReturnsVoid.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherReturnsObject.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherReturnsPropertyType.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherReturnsOtherBean.class, BeanStyle.CLASSIC, message);
        assertInvalid(GenericWither.class, BeanStyle.CLASSIC, message);
        assertInvalid(GenericWitherWithOtherBean.class, BeanStyle.CLASSIC, message);
        assertInvalid(GenericWitherRaw.class, BeanStyle.CLASSIC, message);

        // the same wither is valid in the sub interface it returns
        assertInvalid(WitherReturnsSubInterface.class, BeanStyle.CLASSIC, message);
        this.parser.parse(WitherReturnsSubInterface.Sub.class, BeanStyle.CLASSIC,
                Collections.emptyList());
    }

    // @formatter:off
    public static interface WitherWithMoreParams {
        int getX();
        WitherWithMoreParams withX(int x, int y);
    }

    public static interface WitherWithoutParam {
        int getX();
        WitherWithoutParam withX();
    }

    public static interface WitherInLowerCase {
        int getX();
        WitherInLowerCase withx(int x);
    }

    public static interface WitherWithoutName {
        int getX();
        WitherWithoutName with(int x);
    }

    public static interface WrongWitherPrefix {
        int getX();
        WrongWitherPrefix WithX(int x);
    }
    // @formatter:on

    @Test
    public void testMethodsSimilarToWithers() {
        final String message = "is not getter, setter or wither";
        assertInvalid(WitherWithMoreParams.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherWithoutParam.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherInLowerCase.class, BeanStyle.CLASSIC, message);
        assertInvalid(WitherWithoutName.class, BeanStyle.CLASSIC, message);
        assertInvalid(WrongWitherPrefix.class, BeanStyle.CLASSIC, message);
    }

    // @formatter:off
    public static interface OverloadedWithers {
        int getX();
        OverloadedWithers withX(int i);
        OverloadedWithers withX(Integer i);
    }
    // @formatter:on

    @Test
    public void testOverloadedWithers() {
        // the order of the methods is undefined, so either message is possible
        assertThatExceptionOfType(InvalidIBeanTypeException.class)
                .isThrownBy(() -> this.parser.parse(OverloadedWithers.class, BeanStyle.CLASSIC,
                        Collections.emptyList()))
                .withMessageMatching("(?s).*(clashing withers|incompatible types).*");
    }
}
