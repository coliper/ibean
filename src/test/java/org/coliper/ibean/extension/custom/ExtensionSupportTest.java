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

package org.coliper.ibean.extension.custom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.lang.reflect.Method;

import org.junit.Test;

public class ExtensionSupportTest {

    public static interface BaseExtension {
    }

    public static interface SubExtension extends BaseExtension {
    }

    public static class ValidHandler extends StatelessExtensionHandler {
    }

    public static class HandlerWithoutDefaultConstructor implements ExtensionHandler {
        public HandlerWithoutDefaultConstructor(String unused) {
        }

        @Override
        public Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
                Object beanInstance, Method method, Object[] params) throws Throwable {
            return null;
        }
    }

    @Test
    public void testAccessors() {
        ExtensionSupport support = new ExtensionSupport(SubExtension.class, ValidHandler.class, true);
        assertThat(support.supportedInterface()).isEqualTo(SubExtension.class);
        assertThat(support.handlerType()).isEqualTo(ValidHandler.class);
        assertThat(support.handlerStateful()).isTrue();
        assertThat(new ExtensionSupport(SubExtension.class, ValidHandler.class, false)
                .handlerStateful()).isFalse();
    }

    @Test
    public void testSupportedInterfaceAndSuperInterfaces() {
        assertThat(new ExtensionSupport(SubExtension.class, ValidHandler.class, false)
                .supportedInterfaceAndSuperInterfaces())
                        .containsExactlyInAnyOrder(SubExtension.class, BaseExtension.class);
        assertThat(new ExtensionSupport(BaseExtension.class, ValidHandler.class, false)
                .supportedInterfaceAndSuperInterfaces()).containsExactly(BaseExtension.class);
    }

    @Test
    public void testClassAsExtensionInterfaceRejected() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> new ExtensionSupport(String.class, ValidHandler.class, false));
    }

    @Test
    public void testHandlerWithoutDefaultConstructorRejected() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> new ExtensionSupport(BaseExtension.class,
                        HandlerWithoutDefaultConstructor.class, false));
    }

    @Test
    public void testNullArgumentsRejected() {
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new ExtensionSupport(null, ValidHandler.class, false));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new ExtensionSupport(BaseExtension.class, null, false));
    }
}
