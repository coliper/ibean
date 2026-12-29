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

package org.coliper.ibean.proxy;

import static com.google.common.base.Preconditions.checkArgument;

import java.lang.reflect.Method;
import java.util.Optional;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.beanstyle.ClassicBeanStyle;
import org.coliper.ibean.beanstyle.ClassicBeanStyleWithOptionalSupport;
import org.coliper.ibean.beanstyle.FluentBeanStyle;
import org.coliper.ibean.proxy.ProxyIBeanFactory.Builder;

/**
 * Implements the runtime behavior of a {@link BeanStyle} in beans created by
 * {@link ProxyIBeanFactory}. It is the counterpart of
 * {@link org.coliper.ibean.codegen.BeanStyleSpecificCodeGenerator}, which does
 * the same for {@link org.coliper.ibean.codegen.CodegenIBeanFactory}.
 * <p>
 * A custom handler is necessary for a custom {@link BeanStyle} if
 * <ul>
 * <li>its setters do not return {@code void} or</li>
 * <li>its getters return a type other than the field type.</li>
 * </ul>
 * Otherwise {@link #DEFAULT_HANDLER} can be used. Style and handler are set
 * with {@link Builder#withBeanStyle(BeanStyle, BeanStyleHandler)}.
 *
 * @author alex@coliper.org
 */
public interface BeanStyleHandler {

    /**
     * Handler for {@link ClassicBeanStyle} and other styles whose getters
     * return the field type and whose setters return {@code void}.
     */
    BeanStyleHandler DEFAULT_HANDLER = new BeanStyleHandler() {
    };

    /**
     * Handler for {@link ClassicBeanStyleWithOptionalSupport}: getters
     * returning {@code Optional} wrap the field value.
     */
    BeanStyleHandler CLASSIC_WITH_OPTIONAL_SUPPORT_HANDLER = new BeanStyleHandler() {

        @Override
        public Object convertReturnValueOfGetterCall(Class<?> expectedReturnType,
                Object returnValueWithWrongType) {
            checkArgument(Optional.class == expectedReturnType,
                    "unexpected return type %s for getter", expectedReturnType);
            return Optional.ofNullable(returnValueWithWrongType);
        }

    };

    /**
     * Handler for {@link FluentBeanStyle}: setters return the bean, getters
     * returning {@code Optional} wrap the field value.
     */
    BeanStyleHandler FLUENT_HANDLER = new BeanStyleHandler() {

        @Override
        public Object convertReturnValueOfGetterCall(Class<?> expectedReturnType,
                Object returnValueWithWrongType) {
            checkArgument(Optional.class == expectedReturnType,
                    "unexpected return type %s for getter", expectedReturnType);
            return Optional.ofNullable(returnValueWithWrongType);
        }

        @Override
        public Object createReturnValueForSetterCall(Object instance, Method setterMethod,
                Object newValue) {
            return instance;
        }

    };

    /**
     * Creates the return value of a setter call. Only called for setters that
     * do not return {@code void}, so it only needs to be implemented for bean
     * styles with such setters. This default implementation throws an
     * {@code IllegalStateException}.
     * <p>
     * See {@link #FLUENT_HANDLER} for an implementation that returns the bean.
     *
     * @param instance
     *            the bean
     * @param setterMethod
     *            the called setter
     * @param newValue
     *            the new value of the field, given as a parameter to the setter
     * @return the value that will then be returned from the setter
     */
    default Object createReturnValueForSetterCall(Object instance, Method setterMethod,
            Object newValue) {
        throw new IllegalStateException("createReturnValueForSetterCall() must not be called"
                + "for bean style " + this.getClass().getName());
    }

    /**
     * Converts the field value into the return type of a getter. Only called
     * for getters whose return type differs from the field type, so it only
     * needs to be implemented for bean styles with such getters. This default
     * implementation throws an {@code IllegalStateException}.
     * <p>
     * See {@link #FLUENT_HANDLER} for an implementation that wraps the value
     * into an {@code Optional}.
     *
     * @param expectedReturnType
     *            the type the field value needs to be converted to
     * @param returnValueWithWrongType
     *            the field value that needs to be converted
     * @return the value that will then be returned from the getter
     */
    default Object convertReturnValueOfGetterCall(Class<?> expectedReturnType,
            Object returnValueWithWrongType) {
        throw new IllegalStateException("unexpected call of convertReturnValueOfGetterCall()"
                + "for bean style " + this.getClass().getName());
    }

}
