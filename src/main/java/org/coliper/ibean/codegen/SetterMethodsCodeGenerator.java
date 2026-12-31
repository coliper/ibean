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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import javax.lang.model.element.Modifier;

import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;

import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.MethodSpec.Builder;

/**
 * @author alex@coliper.org
 *
 */
class SetterMethodsCodeGenerator {

    private final BeanCodeElements codeElements;
    private final IBeanTypeMetaInfo<?> metaInfo;
    private final BeanStyleSpecificCodeGenerator beanStyleHandler;
    private final ExtensionCodeGenerator[] extensionCodeGenerators;

    /**
     * @param codeElements
     * @param metaInfo
     * @param beanStyleHandler
     * @param extensionCodeGenerators
     */
    SetterMethodsCodeGenerator(BeanCodeElements codeElements, IBeanTypeMetaInfo<?> metaInfo,
            BeanStyleSpecificCodeGenerator beanStyleHandler,
            ExtensionCodeGenerator[] extensionCodeGenerators) {
        this.codeElements = codeElements;
        this.metaInfo = metaInfo;
        this.beanStyleHandler = beanStyleHandler;
        this.extensionCodeGenerators = extensionCodeGenerators;
    }

    List<MethodSpec> createMethods() {
        final List<MethodSpec> methods = new ArrayList<>();
        List<IBeanFieldMetaInfo> fields = metaInfo.fieldMetaInfos();
        for (IBeanFieldMetaInfo fieldMeta : fields) {
            fieldMeta.setterMethod()
                    .ifPresent(setter -> createSetterForField(methods, fieldMeta, setter));
            fieldMeta.witherMethod()
                    .ifPresent(wither -> createWitherForField(methods, fieldMeta, wither));
        }
        return methods;
    }

    private void createSetterForField(final List<MethodSpec> methods, IBeanFieldMetaInfo fieldMeta,
            Method setter) {
        Builder methodBuilder = JavaPoetUtil.methodSpecBuilderFromOverride(setter,
                CommonCodeSnippets.SETTER_ARGUMENT_NAME);
        methodBuilder.addCode(this.createSetFieldCode(fieldMeta));
        methodBuilder.addCode(this.beanStyleHandler.createSetterEndBlock(fieldMeta));
        methods.add(methodBuilder.build());
    }

    /*
     * The setter code of extensions refers to "this". To apply it to the copy,
     * it is put into a private method that is called on the copy.
     */
    private void createWitherForField(final List<MethodSpec> methods, IBeanFieldMetaInfo fieldMeta,
            Method wither) {
        final String initMethodName = CommonCodeSnippets.EXTENSION_SPECIFIC_FIELD_NAME_PREFIX
                + "initCopyWith_" + fieldMeta.fieldName();
        methods.add(JavaPoetUtil
                .methodSpecBuilderFromOverride(wither,
                        CommonCodeSnippets.SETTER_ARGUMENT_NAME)
                .addCode(CommonCodeSnippets.createShallowCopyCode(this.metaInfo, this.codeElements))
                .addStatement("$N.$N($N)", CommonCodeSnippets.COPY_VARIABLE_NAME, initMethodName,
                        CommonCodeSnippets.SETTER_ARGUMENT_NAME)
                .addStatement("return $N", CommonCodeSnippets.COPY_VARIABLE_NAME).build());
        methods.add(MethodSpec.methodBuilder(initMethodName).addModifiers(Modifier.PRIVATE)
                .addParameter(fieldMeta.fieldType(), CommonCodeSnippets.SETTER_ARGUMENT_NAME)
                .addCode(this.createSetFieldCode(fieldMeta)).build());
    }

    private CodeBlock createSetFieldCode(IBeanFieldMetaInfo fieldMeta) {
        final String fieldName = codeElements.fieldNameFromPropertyName(fieldMeta.fieldName());
        CodeBlock.Builder codeBlockBuilder = CodeBlock.builder();
        codeBlockBuilder.addStatement("$T $L = $L", fieldMeta.fieldType(),
                CommonCodeSnippets.TEMP_VALUE_VARIABLE_NAME,
                CommonCodeSnippets.SETTER_ARGUMENT_NAME);
        for (ExtensionCodeGenerator extensionCodeGenerator : this.extensionCodeGenerators) {
            codeBlockBuilder.add(extensionCodeGenerator.createSetterCodeBlock(fieldMeta));
        }
        codeBlockBuilder.addStatement("$L = $L", fieldName,
                CommonCodeSnippets.TEMP_VALUE_VARIABLE_NAME);
        return codeBlockBuilder.build();
    }

}
