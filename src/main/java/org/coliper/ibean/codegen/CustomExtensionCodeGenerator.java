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

import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import javax.lang.model.element.Modifier;

import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;

import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.FieldSpec;
import com.palantir.javapoet.MethodSpec;

/**
 * Generates the code that connects a bean class with the handlers of its
 * custom extension interfaces (see
 * {@link org.coliper.ibean.extension.custom.ExtensionHandler}). The generated
 * class
 * <ul>
 * <li>has a field holding its {@link CustomExtensionDispatcher},</li>
 * <li>passes values of getters and setters to the dispatcher for
 * interception,</li>
 * <li>implements the methods of the custom extension interfaces by forwarding
 * them to the dispatcher and</li>
 * <li>implements {@link CustomExtensionBean} for direct field access.</li>
 * </ul>
 *
 * @author alex@coliper.org
 */
class CustomExtensionCodeGenerator implements ExtensionCodeGenerator {

    private static final String DISPATCHER = CommonCodeSnippets.CUSTOM_EXTENSIONS_FIELD_NAME;
    private static final String ORDINAL_PARAM = "ordinal";
    private static final String VALUE_PARAM = "value";

    private final CustomExtensionTypeSetup setup;

    CustomExtensionCodeGenerator(CustomExtensionTypeSetup setup) {
        this.setup = requireNonNull(setup, "setup");
    }

    private static CodeBlock boxed(Class<?> type, String expression) {
        return CodeBlock.of(JavaPoetUtil.createLiteralBoxingSnippet(type), expression);
    }

    @Override
    public List<Class<?>> createAdditionalInterfaces(IBeanTypeMetaInfo<?> beanMeta) {
        return List.of(CustomExtensionBean.class);
    }

    @Override
    public List<FieldSpec> createExtensionSpecificFields(IBeanTypeMetaInfo<?> beanMeta) {
        return List.of(FieldSpec
                .builder(CustomExtensionDispatcher.class, DISPATCHER, Modifier.PRIVATE).build());
    }

    @Override
    public CodeBlock createGetterCodeBlock(IBeanFieldMetaInfo fieldMeta,
            BeanCodeElements beanCodeElements) {
        return createInterceptionCode("interceptGetterCall", fieldMeta);
    }

    @Override
    public CodeBlock createSetterCodeBlock(IBeanFieldMetaInfo fieldMeta) {
        return createInterceptionCode("interceptSetterCall", fieldMeta);
    }

    private CodeBlock createInterceptionCode(String dispatcherMethod,
            IBeanFieldMetaInfo fieldMeta) {
        final String value = CommonCodeSnippets.TEMP_VALUE_VARIABLE_NAME;
        final CodeBlock call = CodeBlock.of("this.$N.$N($L, $L)", DISPATCHER, dispatcherMethod,
                fieldMeta.ordinal(), boxed(fieldMeta.fieldType(), value));
        return CodeBlock.builder().addStatement("$N = $L", value,
                JavaPoetUtil.createCastFromObjectSnippet(fieldMeta.fieldType(), call)).build();
    }

    @Override
    public List<MethodSpec> createInterfaceMethodImplementations(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        final List<MethodSpec> methods = new ArrayList<>();
        final List<Method> extensionMethods = this.setup.methods();
        for (int i = 0; i < extensionMethods.size(); i++) {
            methods.add(createExtensionMethod(extensionMethods.get(i), i));
        }
        methods.add(createGetFieldValueMethod(beanMeta, beanCodeElements));
        methods.add(createSetFieldValueMethod(beanMeta, beanCodeElements));
        methods.add(createSetDispatcherMethod());
        return methods;
    }

    private MethodSpec createExtensionMethod(Method method, int methodIndex) {
        final Class<?>[] paramTypes = method.getParameterTypes();
        final String[] paramNames = new String[paramTypes.length];
        final CodeBlock.Builder params = CodeBlock.builder();
        for (int i = 0; i < paramTypes.length; i++) {
            paramNames[i] = "p" + i;
            params.add(i == 0 ? "$L" : ", $L", boxed(paramTypes[i], paramNames[i]));
        }
        final CodeBlock paramArray = paramTypes.length == 0 ? CodeBlock.of("null")
                : CodeBlock.of("new Object[] { $L }", params.build());
        final CodeBlock call = CodeBlock.of("this.$N.handleExtensionMethodCall($L, $L)",
                DISPATCHER, methodIndex, paramArray);

        final MethodSpec.Builder builder =
                JavaPoetUtil.methodSpecBuilderFromOverride(method, paramNames);
        if (method.getReturnType() == void.class) {
            builder.addStatement("$L", call);
        } else {
            builder.addStatement("return $L",
                    JavaPoetUtil.createCastFromObjectSnippet(method.getReturnType(), call));
        }
        return builder.build();
    }

    private static MethodSpec.Builder fieldAccessMethodBuilder(String name) {
        return MethodSpec.methodBuilder(name).addAnnotation(Override.class)
                .addModifiers(Modifier.PUBLIC).addParameter(int.class, ORDINAL_PARAM);
    }

    private static CodeBlock invalidOrdinalCode() {
        return CodeBlock.builder().addStatement("throw new $T($S + $N)",
                IllegalArgumentException.class, "invalid field ordinal ", ORDINAL_PARAM).build();
    }

    private MethodSpec createGetFieldValueMethod(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        final CodeBlock.Builder code = CodeBlock.builder();
        code.beginControlFlow("switch ($N)", ORDINAL_PARAM);
        for (IBeanFieldMetaInfo fieldMeta : beanMeta.fieldMetaInfos()) {
            final String field = beanCodeElements.fieldNameFromPropertyName(fieldMeta.fieldName());
            code.add("case $L:\n", fieldMeta.ordinal()).indent()
                    .addStatement("return $L", boxed(fieldMeta.fieldType(), "this." + field))
                    .unindent();
        }
        code.endControlFlow().add(invalidOrdinalCode());
        return fieldAccessMethodBuilder("$_getFieldValue").returns(Object.class)
                .addCode(code.build()).build();
    }

    private MethodSpec createSetFieldValueMethod(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        final CodeBlock.Builder code = CodeBlock.builder();
        code.beginControlFlow("switch ($N)", ORDINAL_PARAM);
        for (IBeanFieldMetaInfo fieldMeta : beanMeta.fieldMetaInfos()) {
            final String field = beanCodeElements.fieldNameFromPropertyName(fieldMeta.fieldName());
            code.add("case $L:\n", fieldMeta.ordinal()).indent();
            if (fieldMeta.fieldType().isPrimitive()) {
                code.beginControlFlow("if ($N == null)", VALUE_PARAM)
                        .addStatement("throw new $T($S)", IllegalArgumentException.class,
                                "null not allowed for primitive field " + fieldMeta.fieldName())
                        .endControlFlow();
            }
            code.addStatement("this.$N = $L", field, JavaPoetUtil
                    .createCastFromObjectSnippet(fieldMeta.fieldType(), CodeBlock.of(VALUE_PARAM)))
                    .addStatement("return").unindent();
        }
        code.endControlFlow().add(invalidOrdinalCode());
        return fieldAccessMethodBuilder("$_setFieldValue").addParameter(Object.class, VALUE_PARAM)
                .addCode(code.build()).build();
    }

    private MethodSpec createSetDispatcherMethod() {
        return MethodSpec.methodBuilder("$_setCustomExtensionDispatcher")
                .addAnnotation(Override.class).addModifiers(Modifier.PUBLIC)
                .addParameter(CustomExtensionDispatcher.class, "dispatcher")
                .addStatement("this.$N = dispatcher", DISPATCHER).build();
    }
}
