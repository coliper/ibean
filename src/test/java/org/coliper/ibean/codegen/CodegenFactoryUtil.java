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

import java.io.File;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;

import com.google.common.base.Charsets;

/**
 * @author alex@coliper.org
 *
 */
public abstract class CodegenFactoryUtil {

    private static final File SOURCE_DIRECTORY = new File("./build/codegen");

    public static IBeanFactory factoryWithStyle(BeanStyle style) {
        return builderWithStyle(style).build();
    }

    /**
     * Creates a builder with the given bean style, all built-in extension
     * interfaces and persistent source code in {@code build/codegen}.
     */
    public static CodegenIBeanFactory.Builder builderWithStyle(BeanStyle style) {
        final CodegenIBeanFactory.Builder builder = CodegenIBeanFactory.builder();
        if (style == BeanStyle.CLASSIC) {
            builder.withBeanStyleClassic();
        } else if (style == BeanStyle.CLASSIC_WITH_OPTIONAL) {
            builder.withBeanStyleClassicWithOptional();
        } else if (style == BeanStyle.FLUENT) {
            builder.withBeanStyleFluent();
        } else {
            throw new RuntimeException("unexpected bean style " + style);
        }
        return builder.withDefaultInterfaceSupport()
                .withPersistentSourceCode(SOURCE_DIRECTORY, Charsets.UTF_8);
    }

}
