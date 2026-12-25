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

package org.coliper.ibean.factory.extension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.extension.custom.IBeanFieldAccess;
import org.coliper.ibean.extension.custom.StatefulExtensionHandler;
import org.coliper.ibean.extension.custom.StatelessExtensionHandler;
import org.coliper.ibean.factory.AbstractFactoryTest;
import org.junit.Test;

/**
 * Tests the mechanism for custom extension interfaces (package
 * {@code org.coliper.ibean.extension.custom}) independent of the factory
 * implementation.
 * <p>
 * Two custom extensions are used:
 * <ul>
 * <li>{@link TextNormalizer} with the stateless {@link TextNormalizerHandler}:
 * trims strings in setters, rejects strings containing '#', returns "" instead
 * of {@code null} in String getters and provides methods that access fields
 * directly.</li>
 * <li>{@link AccessCounting} with the stateful {@link AccessCountingHandler}:
 * counts and logs getter and setter calls, can mask fields in getters and
 * append a suffix to strings in setters, all per bean.</li>
 * </ul>
 * Both are registered in this order, so {@link TextNormalizerHandler}
 * intercepts before {@link AccessCountingHandler}.
 */
public abstract class AbstractCustomExtensionTest extends AbstractFactoryTest {

    // ---------------------------------------------------------------------
    // stateless extension
    // ---------------------------------------------------------------------

    public static class EmptyTextException extends Exception {
        private static final long serialVersionUID = 1L;

        public EmptyTextException(String fieldName) {
            super("empty text in field " + fieldName);
        }
    }

    public static interface TextNormalizer {
        int countNonNullFields();

        Object rawValueOf(String fieldName);

        void setRawValue(String fieldName, Object value);

        void clearTexts();

        void assertNoEmptyTexts() throws EmptyTextException;

        String beanTypeName();

        IBeanFactory creatingFactory();

        Object textNormalizerHandler();
    }

    public static class TextNormalizerHandler extends StatelessExtensionHandler {

        public static final ExtensionSupport SUPPORT =
                new ExtensionSupport(TextNormalizer.class, TextNormalizerHandler.class, false);

        private static boolean isTextField(IBeanFieldMetaInfo fieldMeta) {
            return fieldMeta.fieldType() == String.class;
        }

        @Override
        public Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
                Object beanInstance, Method method, Object[] params) throws Throwable {
            final List<IBeanFieldMetaInfo> fields = context.metaInfo().fieldMetaInfos();
            switch (method.getName()) {
            case "countNonNullFields":
                return (int) fields.stream().filter(f -> bean.getFieldValue(f) != null).count();
            case "rawValueOf":
                return bean.getFieldValue((String) params[0]);
            case "setRawValue":
                bean.setFieldValue((String) params[0], params[1]);
                return null;
            case "clearTexts":
                fields.stream().filter(TextNormalizerHandler::isTextField)
                        .forEach(f -> bean.setFieldValue(f, null));
                return null;
            case "assertNoEmptyTexts":
                for (IBeanFieldMetaInfo field : fields) {
                    if (isTextField(field)) {
                        final String value = (String) bean.getFieldValue(field);
                        if (value == null || value.isEmpty()) {
                            throw new EmptyTextException(field.fieldName());
                        }
                    }
                }
                return null;
            case "beanTypeName":
                return context.metaInfo().beanType().getSimpleName();
            case "creatingFactory":
                return context.beanFactory();
            case "textNormalizerHandler":
                return this;
            default:
                return super.handleExtendedInterfaceCall(context, bean, beanInstance, method,
                        params);
            }
        }

        @Override
        public Object interceptGetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                IBeanFieldAccess bean, Object returnValue, Object beanInstance) {
            if (isTextField(fieldMeta) && returnValue == null) {
                return "";
            }
            return returnValue;
        }

        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            if (newValue instanceof String) {
                final String text = (String) newValue;
                if (text.contains("#")) {
                    throw new IllegalArgumentException("'#' not allowed in " + fieldMeta.fieldName());
                }
                return text.trim();
            }
            return newValue;
        }
    }

    // ---------------------------------------------------------------------
    // stateful extension
    // ---------------------------------------------------------------------

    public static class UnexpectedModificationException extends Exception {
        private static final long serialVersionUID = 1L;

        public UnexpectedModificationException(int setterCalls) {
            super(setterCalls + " setter calls");
        }
    }

    public static interface AccessCounting {
        int getterCalls();

        int setterCalls();

        List<String> setterLog();

        Object lastGetterValueSeen();

        void resetCounts();

        void maskField(String fieldName);

        void appendToTexts(String suffix);

        void verifyUnmodified() throws UnexpectedModificationException;

        Object initializedBean();

        Object accessCountingHandler();
    }

    public static class AccessCountingHandler extends StatefulExtensionHandler
            implements AccessCounting {

        public static final ExtensionSupport SUPPORT =
                new ExtensionSupport(AccessCounting.class, AccessCountingHandler.class, true);

        private int getterCalls = 0;
        private int setterCalls = 0;
        private final List<String> setterLog = new ArrayList<>();
        private Object lastGetterValueSeen = null;
        private final Set<String> maskedFields = new HashSet<>();
        private String suffix = "";
        private Object initializedBean = null;

        @Override
        public void onInitStateful(Object beanInstance, IBeanTypeMetaInfo<?> metaInfo,
                IBeanFactory factory) {
            this.initializedBean = beanInstance;
        }

        @Override
        public Object interceptGetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                IBeanFieldAccess bean, Object returnValue, Object beanInstance) {
            this.getterCalls++;
            this.lastGetterValueSeen = returnValue;
            if (this.maskedFields.contains(fieldMeta.fieldName())) {
                return "***";
            }
            return returnValue;
        }

        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            this.setterCalls++;
            this.setterLog.add(fieldMeta.fieldName() + "=" + newValue);
            if (newValue instanceof String) {
                return newValue + this.suffix;
            }
            return newValue;
        }

        @Override
        public int getterCalls() {
            return this.getterCalls;
        }

        @Override
        public int setterCalls() {
            return this.setterCalls;
        }

        @Override
        public List<String> setterLog() {
            return new ArrayList<>(this.setterLog);
        }

        @Override
        public Object lastGetterValueSeen() {
            return this.lastGetterValueSeen;
        }

        @Override
        public void resetCounts() {
            this.getterCalls = 0;
            this.setterCalls = 0;
            this.setterLog.clear();
        }

        @Override
        public void maskField(String fieldName) {
            this.maskedFields.add(fieldName);
        }

        @Override
        public void appendToTexts(String suffix) {
            this.suffix = suffix;
        }

        @Override
        public void verifyUnmodified() throws UnexpectedModificationException {
            if (this.setterCalls > 0) {
                throw new UnexpectedModificationException(this.setterCalls);
            }
        }

        @Override
        public Object initializedBean() {
            return this.initializedBean;
        }

        @Override
        public Object accessCountingHandler() {
            return this;
        }
    }

    /**
     * Sub-interface of {@link AccessCounting}, to test that the support of an
     * extension interface covers its super interfaces as well.
     */
    public static interface AccessCountingExt extends AccessCounting {
        int totalCalls();
    }

    public static class AccessCountingExtHandler extends AccessCountingHandler
            implements AccessCountingExt {

        public static final ExtensionSupport SUPPORT =
                new ExtensionSupport(AccessCountingExt.class, AccessCountingExtHandler.class, true);

        @Override
        public int totalCalls() {
            return this.getterCalls() + this.setterCalls();
        }
    }

    // ---------------------------------------------------------------------
    // bean types
    // ---------------------------------------------------------------------

    public static interface ClassicBean extends TextNormalizer, AccessCounting {
      //@formatter:off
        String getName();
        void setName(String name);
        String getComment();
        void setComment(String comment);
        int getAge();
        void setAge(int age);
      //@formatter:on
    }

    public static interface ModernBean extends TextNormalizer, AccessCounting {
      //@formatter:off
        String name();
        ModernBean name(String name);
        Optional<String> comment();
        ModernBean comment(String comment);
        int age();
        ModernBean age(int age);
      //@formatter:on
    }

    public static interface StatelessOnlyBean extends TextNormalizer {
      //@formatter:off
        String getName();
        void setName(String name);
      //@formatter:on
    }

    public static interface StatefulOnlyBean extends AccessCounting {
      //@formatter:off
        String getName();
        void setName(String name);
      //@formatter:on
    }

    public static interface PlainBean {
      //@formatter:off
        String getName();
        void setName(String name);
      //@formatter:on
    }

    public static interface ExtBean extends AccessCountingExt {
      //@formatter:off
        String getName();
        void setName(String name);
      //@formatter:on
    }

    // ---------------------------------------------------------------------
    // factory setup
    // ---------------------------------------------------------------------

    /**
     * Creates a factory that supports the default extension interfaces plus
     * the given custom extensions, in this order.
     */
    protected abstract IBeanFactory createBeanFactory(BeanStyle beanStyle,
            ExtensionSupport... customExtensions);

    @Override
    protected IBeanFactory createBeanFactory(BeanStyle beanStyle) {
        return createBeanFactory(beanStyle, TextNormalizerHandler.SUPPORT,
                AccessCountingHandler.SUPPORT);
    }

    // ---------------------------------------------------------------------
    // stateless extension: extension methods
    // ---------------------------------------------------------------------

    @Test
    public void testStatelessMethodReadingFields() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean.countNonNullFields()).isEqualTo(1); // primitive age
        bean.setName("Bob");
        assertThat(bean.countNonNullFields()).isEqualTo(2);
        assertThat(bean.rawValueOf("name")).isEqualTo("Bob");
        assertThat(bean.rawValueOf("age")).isEqualTo(0);
    }

    @Test
    public void testStatelessMethodReadsRawFieldValueWithoutGetterInterception() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean.getName()).isEqualTo("");
        assertThat(bean.rawValueOf("name")).isNull();
    }

    @Test
    public void testStatelessMethodWritesFieldsWithoutSetterInterception() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setRawValue("name", "  untrimmed  ");
        bean.setRawValue("age", 42);
        assertThat(bean.getName()).isEqualTo("  untrimmed  ");
        assertThat(bean.getAge()).isEqualTo(42);
        assertThat(bean.setterCalls()).isZero();
    }

    @Test
    public void testStatelessMethodWithoutParameters() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setName("Bob");
        bean.setComment("nice");
        bean.setAge(3);
        bean.clearTexts();
        assertThat(bean.rawValueOf("name")).isNull();
        assertThat(bean.rawValueOf("comment")).isNull();
        assertThat(bean.getAge()).isEqualTo(3);
    }

    @Test
    public void testStatelessMethodThrowingCheckedException() throws Exception {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setName("Bob");
        assertThatExceptionOfType(EmptyTextException.class)
                .isThrownBy(() -> bean.assertNoEmptyTexts()).withMessageContaining("comment");
        bean.setComment("nice");
        bean.assertNoEmptyTexts();
    }

    @Test
    public void testStatelessMethodWithInvalidFieldAccess() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> bean.rawValueOf("unknown"));
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> bean.setRawValue("unknown", "x"));
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> bean.setRawValue("age", null));
    }

    @Test
    public void testStatelessMethodGetsContext() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean.beanTypeName()).isEqualTo("ClassicBean");
        assertThat(bean.creatingFactory()).isSameAs(this.factoryClassic);
        StatelessOnlyBean other = this.factoryClassic.create(StatelessOnlyBean.class);
        assertThat(other.beanTypeName()).isEqualTo("StatelessOnlyBean");
    }

    @Test
    public void testStatelessHandlerIsSharedByAllBeans() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        StatelessOnlyBean bean3 = this.factoryClassic.create(StatelessOnlyBean.class);
        assertThat(bean1.textNormalizerHandler()).isInstanceOf(TextNormalizerHandler.class)
                .isSameAs(bean2.textNormalizerHandler())
                .isSameAs(bean3.textNormalizerHandler());
    }

    // ---------------------------------------------------------------------
    // stateless extension: interception
    // ---------------------------------------------------------------------

    @Test
    public void testStatelessSetterInterceptionChangesValue() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setName("  Bob  ");
        assertThat(bean.getName()).isEqualTo("Bob");
        assertThat(bean.rawValueOf("name")).isEqualTo("Bob");
        bean.setAge(7);
        assertThat(bean.getAge()).isEqualTo(7);
    }

    @Test
    public void testStatelessSetterInterceptionRejectsValue() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setName("Bob");
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> bean.setName("B#b")).withMessageContaining("name");
        assertThat(bean.getName()).isEqualTo("Bob");
    }

    @Test
    public void testStatelessGetterInterceptionChangesValue() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean.getName()).isEqualTo("");
        assertThat(bean.getComment()).isEqualTo("");
        bean.setName("Bob");
        assertThat(bean.getName()).isEqualTo("Bob");
        bean.setName(null);
        assertThat(bean.getName()).isEqualTo("");
    }

    @Test
    public void testStatelessOnlyBean() {
        StatelessOnlyBean bean = this.factoryClassic.create(StatelessOnlyBean.class);
        assertThat(bean.getName()).isEqualTo("");
        bean.setName(" Bob ");
        assertThat(bean.getName()).isEqualTo("Bob");
    }

    // ---------------------------------------------------------------------
    // stateful extension: extension methods
    // ---------------------------------------------------------------------

    @Test
    public void testStatefulMethodsKeepStatePerBean() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        bean1.setName("Bob");
        bean1.setAge(3);
        bean2.setAge(4);
        assertThat(bean1.setterCalls()).isEqualTo(2);
        assertThat(bean2.setterCalls()).isEqualTo(1);
        assertThat(bean1.setterLog()).containsExactly("name=Bob", "age=3");
        assertThat(bean2.setterLog()).containsExactly("age=4");
    }

    @Test
    public void testStatefulMethodChangingState() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setName("Bob");
        bean.getName();
        bean.resetCounts();
        assertThat(bean.setterCalls()).isZero();
        assertThat(bean.getterCalls()).isZero();
        assertThat(bean.setterLog()).isEmpty();
    }

    @Test
    public void testStatefulMethodThrowingCheckedException() throws Exception {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.verifyUnmodified();
        bean.setAge(1);
        assertThatExceptionOfType(UnexpectedModificationException.class)
                .isThrownBy(() -> bean.verifyUnmodified()).withMessage("1 setter calls");
    }

    @Test
    public void testStatefulHandlerPerBean() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean1.accessCountingHandler()).isInstanceOf(AccessCountingHandler.class)
                .isNotSameAs(bean2.accessCountingHandler());
    }

    @Test
    public void testStatefulHandlerInitializedWithBean() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean1.initializedBean()).isSameAs(bean1);
        assertThat(bean2.initializedBean()).isSameAs(bean2);
    }

    // ---------------------------------------------------------------------
    // stateful extension: interception
    // ---------------------------------------------------------------------

    @Test
    public void testStatefulGetterInterception() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.getName();
        bean.getAge();
        bean.getComment();
        assertThat(bean.getterCalls()).isEqualTo(3);
        assertThat(bean.setterCalls()).isZero();
    }

    @Test
    public void testStatefulGetterInterceptionChangesValuePerBean() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        bean1.setName("Bob");
        bean2.setName("Joe");
        bean1.maskField("name");
        assertThat(bean1.getName()).isEqualTo("***");
        assertThat(bean1.rawValueOf("name")).isEqualTo("Bob");
        assertThat(bean2.getName()).isEqualTo("Joe");
    }

    @Test
    public void testStatefulSetterInterception() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.setName("Bob");
        bean.setComment(null);
        bean.setAge(5);
        assertThat(bean.setterCalls()).isEqualTo(3);
        assertThat(bean.getterCalls()).isZero();
        assertThat(bean.setterLog()).containsExactly("name=Bob", "comment=null", "age=5");
    }

    @Test
    public void testStatefulSetterInterceptionChangesValuePerBean() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        bean1.appendToTexts("!");
        bean1.setName("Bob");
        bean2.setName("Joe");
        assertThat(bean1.getName()).isEqualTo("Bob!");
        assertThat(bean2.getName()).isEqualTo("Joe");
    }

    @Test
    public void testStatefulOnlyBean() {
        StatefulOnlyBean bean = this.factoryClassic.create(StatefulOnlyBean.class);
        bean.setName(" Bob ");
        assertThat(bean.getName()).isEqualTo(" Bob "); // not trimmed
        bean.setName(null);
        assertThat(bean.getName()).isNull(); // not replaced by ""
        assertThat(bean.setterCalls()).isEqualTo(2);
        assertThat(bean.getterCalls()).isEqualTo(2);
    }

    // ---------------------------------------------------------------------
    // combination of stateless and stateful extension
    // ---------------------------------------------------------------------

    @Test
    public void testSetterInterceptorsCalledInRegistrationOrder() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.appendToTexts(" !");
        bean.setName("  Bob  ");
        // trimmed by TextNormalizer first, then suffix appended by AccessCounting
        assertThat(bean.setterLog()).containsExactly("name=Bob");
        assertThat(bean.getName()).isEqualTo("Bob !");
    }

    @Test
    public void testGetterInterceptorsCalledInRegistrationOrder() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThat(bean.getName()).isEqualTo("");
        // AccessCounting sees the value already replaced by TextNormalizer
        assertThat(bean.lastGetterValueSeen()).isEqualTo("");
    }

    @Test
    public void testRejectedSetterCallDoesNotReachLaterInterceptors() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> bean.setName("#"));
        assertThat(bean.setterCalls()).isZero();
    }

    @Test
    public void testExtensionMethodsAreNoInterceptedAccessors() {
        ClassicBean bean = this.factoryClassic.create(ClassicBean.class);
        bean.countNonNullFields();
        bean.rawValueOf("name");
        bean.setterLog();
        assertThat(bean.getterCalls()).isZero();
        assertThat(bean.setterCalls()).isZero();
    }

    @Test
    public void testBeanWithoutExtensionsIsNotIntercepted() {
        PlainBean bean = this.factoryClassic.create(PlainBean.class);
        assertThat(bean.getName()).isNull();
        bean.setName(" B#b ");
        assertThat(bean.getName()).isEqualTo(" B#b ");
    }

    @Test
    public void testObjectMethodsAreNotIntercepted() {
        ClassicBean bean1 = this.factoryClassic.create(ClassicBean.class);
        ClassicBean bean2 = this.factoryClassic.create(ClassicBean.class);
        bean1.setName("Bob");
        bean2.setName("Bob");
        bean1.resetCounts();
        bean1.toString();
        bean1.hashCode();
        bean1.equals(bean2);
        assertThat(bean1.getterCalls()).isZero();
    }

    // ---------------------------------------------------------------------
    // modern bean style
    // ---------------------------------------------------------------------

    @Test
    public void testModernSetterInterceptionWithChaining() {
        ModernBean bean = this.factoryModern.create(ModernBean.class);
        ModernBean returned = bean.name("  Bob  ").age(4);
        assertThat(returned).isSameAs(bean);
        assertThat(bean.name()).isEqualTo("Bob");
        assertThat(bean.age()).isEqualTo(4);
        assertThat(bean.setterLog()).containsExactly("name=Bob", "age=4");
    }

    @Test
    public void testModernSetterInterceptionRejectsValue() {
        ModernBean bean = this.factoryModern.create(ModernBean.class).name("Bob");
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> bean.name("B#b"));
        assertThat(bean.name()).isEqualTo("Bob");
    }

    @Test
    public void testModernOptionalGetterInterceptedWithUnwrappedValue() {
        ModernBean bean = this.factoryModern.create(ModernBean.class);
        // TextNormalizer gets null, not Optional.empty(), and replaces it by ""
        assertThat(bean.comment()).contains("");
        assertThat(bean.lastGetterValueSeen()).isEqualTo("");
        bean.comment(" nice ");
        assertThat(bean.comment()).contains("nice");
        bean.maskField("comment");
        assertThat(bean.comment()).contains("***");
    }

    @Test
    public void testModernExtensionMethods() throws Exception {
        ModernBean bean = this.factoryModern.create(ModernBean.class).name("Bob").comment("x");
        assertThat(bean.beanTypeName()).isEqualTo("ModernBean");
        assertThat(bean.countNonNullFields()).isEqualTo(3);
        bean.assertNoEmptyTexts();
        assertThat(bean.initializedBean()).isSameAs(bean);
        assertThat(bean.creatingFactory()).isSameAs(this.factoryModern);
    }

    // ---------------------------------------------------------------------
    // extension interface with super interface
    // ---------------------------------------------------------------------

    @Test
    public void testExtensionSupportCoversSuperInterfaces() {
        IBeanFactory factory =
                createBeanFactory(BeanStyle.CLASSIC, AccessCountingExtHandler.SUPPORT);
        ExtBean bean = factory.create(ExtBean.class);
        bean.setName("Bob");
        bean.getName();
        assertThat(bean.setterLog()).containsExactly("name=Bob"); // AccessCounting method
        assertThat(bean.totalCalls()).isEqualTo(2); // AccessCountingExt method
        assertThat(bean.initializedBean()).isSameAs(bean);
    }
}
