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

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.beanstyle.ClassicBeanStyle;
import org.coliper.ibean.beanstyle.ClassicBeanStyleWithOptionalSupport;
import org.coliper.ibean.beanstyle.ModernBeanStyle;

import com.palantir.javapoet.CodeBlock;

/**
 * Generates the bean style specific code of getters and setters for
 * {@link CodegenIBeanFactory}. It is the counterpart of
 * {@link org.coliper.ibean.proxy.BeanStyleHandler}, which does the same for
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory}.
 * <p>
 * A custom generator is necessary for a custom {@link BeanStyle} if
 * <ul>
 * <li>its setters do not return {@code void} or</li>
 * <li>its getters return a type other than the field type.</li>
 * </ul>
 * Otherwise {@link #CLASSIC} can be used. Style and generator are set with
 * {@link CodegenIBeanFactory.Builder#withBeanStyleCustom(BeanStyle, BeanStyleSpecificCodeGenerator)}.
 * <p>
 * The generated code is created with <a href=
 * "https://github.com/palantir/javapoet">JavaPoet</a>. In getters the field
 * value is available in a local variable named
 * {@value CommonCodeSnippets#TEMP_VALUE_VARIABLE_NAME}. For example a style
 * whose setters return the bean would implement:
 *
 * <pre>
 * <code>
 * public CodeBlock createSetterEndBlock(IBeanFieldMetaInfo fieldMeta) {
 *     return CodeBlock.builder().addStatement("return this").build();
 * }
 * </code>
 * </pre>
 *
 * @author alex@coliper.org
 */
public interface BeanStyleSpecificCodeGenerator {

    /**
     * Generator for {@link ClassicBeanStyle}: getters return the field value,
     * setters return nothing.
     */
    BeanStyleSpecificCodeGenerator CLASSIC = new BeanStyleSpecificCodeGenerator() {
    };

    /**
     * Generator for {@link ClassicBeanStyleWithOptionalSupport}: getters
     * returning {@code Optional} wrap the field value.
     */
    BeanStyleSpecificCodeGenerator CLASSIC_WITH_OPTIONAL_SUPPORT =
            new BeanStyleSpecificCodeGenerator() {

                @Override
                public CodeBlock createGetterEndBlock(IBeanFieldMetaInfo fieldMeta) {
                    if (fieldMeta.hasOptionalSupport()) {
                        return CodeBlock.builder().addStatement("return Optional.ofNullable($L)",
                                CommonCodeSnippets.TEMP_VALUE_VARIABLE_NAME).build();
                    } else {
                        return BeanStyleSpecificCodeGenerator.super.createGetterEndBlock(fieldMeta);
                    }
                }

            };

    /**
     * Generator for {@link ModernBeanStyle}: setters return the bean, getters
     * returning {@code Optional} wrap the field value.
     */
    BeanStyleSpecificCodeGenerator MODERN = new BeanStyleSpecificCodeGenerator() {

        @Override
        public CodeBlock createSetterEndBlock(IBeanFieldMetaInfo fieldMeta) {
            return CodeBlock.builder().addStatement("return this").build();
        }

        @Override
        public CodeBlock createGetterEndBlock(IBeanFieldMetaInfo fieldMeta) {
            if (fieldMeta.hasOptionalSupport()) {
                return CodeBlock.builder().addStatement("return Optional.ofNullable($L)",
                        CommonCodeSnippets.TEMP_VALUE_VARIABLE_NAME).build();
            } else {
                return BeanStyleSpecificCodeGenerator.super.createGetterEndBlock(fieldMeta);
            }
        }

    };

    /**
     * Creates the code at the end of a setter, after the field was set. For
     * setters that do not return {@code void} it needs to contain the return
     * statement.
     *
     * @param fieldMeta
     *            the field the setter belongs to
     * @return the code block; the default implementation returns an empty
     *         block, which fits setters returning {@code void}
     */
    default CodeBlock createSetterEndBlock(IBeanFieldMetaInfo fieldMeta) {
        return CodeBlock.builder().build();
    }

    /**
     * Creates the code at the end of a getter, which returns the field value
     * from local variable {@value CommonCodeSnippets#TEMP_VALUE_VARIABLE_NAME}
     * in the type of the getter.
     *
     * @param fieldMeta
     *            the field the getter belongs to
     * @return the code block; the default implementation returns the value
     *         unchanged
     */
    default CodeBlock createGetterEndBlock(IBeanFieldMetaInfo fieldMeta) {
        return CodeBlock.builder()
                .addStatement("return $L", CommonCodeSnippets.TEMP_VALUE_VARIABLE_NAME).build();
    }

}
