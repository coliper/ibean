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

import org.junit.Test;

public class ExtensionSupportTest {

    public static interface BaseExtension {
    }

    public static interface SubExtension extends BaseExtension {
    }

    public static class ValidStatelessHandler extends StatelessExtensionHandler {
    }

    public static class ValidStatefulHandler extends StatefulExtensionHandler {
    }

    public static class HandlerWithoutDefaultConstructor extends StatelessExtensionHandler {
        public HandlerWithoutDefaultConstructor(String unused) {
        }
    }

    public static abstract class AbstractHandler extends StatefulExtensionHandler {
    }

    @Test
    public void testAccessors() {
        ExtensionSupport support =
                new ExtensionSupport(SubExtension.class, ValidStatelessHandler.class);
        assertThat(support.supportedInterface()).isEqualTo(SubExtension.class);
        assertThat(support.handlerType()).isEqualTo(ValidStatelessHandler.class);
    }

    @Test
    public void testHandlerStatefulDerivedFromBaseClass() {
        assertThat(new ExtensionSupport(SubExtension.class, ValidStatefulHandler.class)
                .handlerStateful()).isTrue();
        assertThat(new ExtensionSupport(SubExtension.class, ValidStatelessHandler.class)
                .handlerStateful()).isFalse();
    }

    @Test
    public void testSupportedInterfaceAndSuperInterfaces() {
        assertThat(new ExtensionSupport(SubExtension.class, ValidStatelessHandler.class)
                .supportedInterfaceAndSuperInterfaces())
                        .containsExactlyInAnyOrder(SubExtension.class, BaseExtension.class);
        assertThat(new ExtensionSupport(BaseExtension.class, ValidStatelessHandler.class)
                .supportedInterfaceAndSuperInterfaces()).containsExactly(BaseExtension.class);
    }

    @Test
    public void testClassAsExtensionInterfaceRejected() {
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(
                () -> new ExtensionSupport(String.class, ValidStatelessHandler.class));
    }

    @Test
    public void testHandlerWithoutDefaultConstructorRejected() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> new ExtensionSupport(BaseExtension.class,
                        HandlerWithoutDefaultConstructor.class));
    }

    @Test
    public void testAbstractHandlerRejected() {
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(
                () -> new ExtensionSupport(BaseExtension.class, AbstractHandler.class));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(
                () -> new ExtensionSupport(BaseExtension.class, StatefulExtensionHandler.class));
    }

    @Test
    public void testNullArgumentsRejected() {
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new ExtensionSupport(null, ValidStatelessHandler.class));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> new ExtensionSupport(BaseExtension.class, null));
    }

    @Test
    public void testDefaultFieldValuesOfStatefulHandlerAreEmpty() {
        ValidStatefulHandler handler = new ValidStatefulHandler();
        assertThat(handler.fieldValuesForEquals()).isEmpty();
        assertThat(handler.fieldValuesForToString()).isEmpty();
    }
}
