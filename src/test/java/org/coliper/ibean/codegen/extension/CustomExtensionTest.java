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

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.factory.extension.AbstractCustomExtensionTest;
import org.junit.Ignore;

/**
 * Remove {@code @Ignore} and register the custom extensions in
 * {@link #createBeanFactory(BeanStyle, ExtensionSupport...)} as soon as
 * {@link org.coliper.ibean.codegen.CodegenIBeanFactory} supports custom
 * extension interfaces.
 */
@Ignore("custom extension interfaces are not supported by CodegenIBeanFactory yet")
public class CustomExtensionTest extends AbstractCustomExtensionTest {
    @Override
    protected IBeanFactory createBeanFactory(BeanStyle style,
            ExtensionSupport... customExtensions) {
        throw new UnsupportedOperationException(
                "custom extension interfaces are not supported by CodegenIBeanFactory yet");
    }
}
