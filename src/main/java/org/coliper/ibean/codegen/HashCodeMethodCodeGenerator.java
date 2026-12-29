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
import java.util.Collection;

import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.util.CycleGuard;

import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.MethodSpec.Builder;

/**
 * @author alex@coliper.org
 *
 */
class HashCodeMethodCodeGenerator {

    private static final Method HASH_CODE_METHOD =
            MethodUtils.getMatchingAccessibleMethod(Object.class, "hashCode");
    private final BeanCodeElements codeElements;
    private final IBeanTypeMetaInfo<?> metaInfo;

    /**
     * @param codeElements
     * @param metaInfo
     */
    HashCodeMethodCodeGenerator(BeanCodeElements codeElements, IBeanTypeMetaInfo<?> metaInfo) {
        this.codeElements = codeElements;
        this.metaInfo = metaInfo;
    }

    MethodSpec createMethod() {
        Builder methodBuilder = JavaPoetUtil.methodSpecBuilderFromOverride(HASH_CODE_METHOD);
        final CodeBlock methodBlock;
        if (this.metaInfo.customHashCodeMethod().isPresent()) {
            methodBlock = createCustomHashCallBlock();
        } else {
            methodBlock = createHashCalculationBlock();
        }
        methodBuilder.addCode(methodBlock);
        return methodBuilder.build();
    }

    private CodeBlock createCustomHashCallBlock() {
        CodeBlock block = CodeBlock.builder()
                .addStatement("return $L()", this.metaInfo.customHashCodeMethod().get().getName())
                .build();
        return block;
    }

    private CodeBlock createHashCalculationBlock() {
        // names are always passed as arguments, never as part of the format
        // string, as they may contain '$' (for example "_price$S")
        final CodeBlock.Builder fieldsHashCode = CodeBlock.builder();
        fieldsHashCode.add("new $T()", HashCodeBuilder.class);
        Collection<String> fields = this.codeElements.fieldNames();
        for (String field : fields) {
            fieldsHashCode.add("$Z.append($N)", field);
        }
        fieldsHashCode.add("$Z.toHashCode()");
        final CodeBlock statement;
        if (this.codeElements.hasCustomExtensions()) {
            // the data of stateful custom extension handlers is combined with
            // the hash code of the fields
            statement = CodeBlock.of("return this.$N.extensionStateHashCode($L)",
                    CommonCodeSnippets.CUSTOM_EXTENSIONS_FIELD_NAME, fieldsHashCode.build());
        } else {
            statement = CodeBlock.of("return $L", fieldsHashCode.build());
        }
        if (!CommonCodeSnippets.needsCycleGuard(this.metaInfo)) {
            return CodeBlock.builder().addStatement(statement).build();
        }
        return CodeBlock.builder()
                .beginControlFlow("if (!$T.enter(this, $T.HASH_CODE))", CycleGuard.class,
                        CycleGuard.class)
                .addStatement("return $T.HASH_CODE_IF_CYCLE", CycleGuard.class)
                .endControlFlow()
                .beginControlFlow("try")
                .addStatement(statement)
                .nextControlFlow("finally")
                .addStatement("$T.exit()", CycleGuard.class)
                .endControlFlow()
                .build();
    }

}
