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
        final StringBuilder statement = new StringBuilder("return new $T()");
        Collection<String> fields = this.codeElements.fieldNames();
        for (String field : fields) {
            statement.append("$Z.append(").append(field).append(")");
        }
        statement.append("$Z.toHashCode()");
        if (!CommonCodeSnippets.needsCycleGuard(this.metaInfo)) {
            return CodeBlock.builder().addStatement(statement.toString(), HashCodeBuilder.class)
                    .build();
        }
        return CodeBlock.builder()
                .beginControlFlow("if (!$T.enter(this, $T.HASH_CODE))", CycleGuard.class,
                        CycleGuard.class)
                .addStatement("return $T.HASH_CODE_IF_CYCLE", CycleGuard.class)
                .endControlFlow()
                .beginControlFlow("try")
                .addStatement(statement.toString(), HashCodeBuilder.class)
                .nextControlFlow("finally")
                .addStatement("$T.exit()", CycleGuard.class)
                .endControlFlow()
                .build();
    }

}
