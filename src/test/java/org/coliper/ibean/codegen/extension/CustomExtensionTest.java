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

package org.coliper.ibean.codegen.extension;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.codegen.CodegenFactoryUtil;
import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.factory.extension.AbstractCustomExtensionTest;
import org.junit.Test;

public class CustomExtensionTest extends AbstractCustomExtensionTest {

    @Override
    protected IBeanFactory createBeanFactory(BeanStyle style,
            ExtensionSupport... customExtensions) {
        CodegenIBeanFactory.Builder builder = CodegenFactoryUtil.builderWithStyle(style);
        for (ExtensionSupport support : customExtensions) {
            builder.withInterfaceSupport(support);
        }
        return builder.build();
    }

    public static interface FreezableMarker extends Freezable<FreezableMarker> {
    }

    @Test
    public void testSameInterfaceInTwoCustomExtensionsRejected() {
        CodegenIBeanFactory.Builder builder = CodegenIBeanFactory.builder()
                .withInterfaceSupport(AccessCountingHandler.SUPPORT)
                .withInterfaceSupport(AccessCountingExtHandler.SUPPORT);
        assertThatIllegalStateException().isThrownBy(builder::build)
                .withMessageContaining(AccessCounting.class.getName());
    }

    @Test
    public void testBuiltInInterfaceInCustomExtensionRejected() {
        CodegenIBeanFactory.Builder builder = CodegenIBeanFactory.builder()
                .withDefaultInterfaceSupport().withInterfaceSupport(
                        new ExtensionSupport(FreezableMarker.class, TextNormalizerHandler.class));
        assertThatIllegalStateException().isThrownBy(builder::build)
                .withMessageContaining(Freezable.class.getName());
    }
}
