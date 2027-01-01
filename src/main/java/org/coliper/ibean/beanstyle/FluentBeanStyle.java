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

package org.coliper.ibean.beanstyle;

import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;
import java.util.Optional;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.InvalidIBeanTypeException;
import org.coliper.ibean.util.ReflectionUtil;

/**
 * Bean style with getters and setters named like the property and with
 * setters returning the bean, so that setter calls can be chained. Available
 * as {@link BeanStyle#FLUENT}.
 * <p>
 * For each property there is
 * <ul>
 * <li>a getter without parameters, returning the property type or an
 * {@code Optional} of it,</li>
 * <li>a setter with one parameter of the property type, returning the bean
 * interface or a super or sub interface of it. The setter always returns the
 * bean itself.</li>
 * </ul>
 * For example:
 *
 * <pre>
 * <code>
 * public interface Address {
 *     String zipCode();
 *     Address zipCode(String zipCode);
 *
 *     Optional&lt;String&gt; city();
 *     Address city(String city);
 * }
 *
 * Address address = factory.create(Address.class).zipCode("12345").city("Springfield");
 * </code>
 * </pre>
 *
 * A getter returning {@code Optional} returns an empty {@code Optional} if the
 * property value is {@code null}.
 * <p>
 * In addition to the setter or instead of it a property can have a wither like
 * {@code Address withCity(String city)}, see {@link IBeanFactory}.
 * If there is also a getter {@code withCity()}, the method is the setter of
 * property "withCity" instead.
 * <p>
 * As every abstract method without parameters counts as a getter, a bean
 * interface can not have other abstract methods. Use default methods for
 * additional logic.
 *
 * @author alex@coliper.org
 */
public class FluentBeanStyle extends BeanStyle {

    /**
     * The instance of this bean style, also available as
     * {@link BeanStyle#FLUENT}.
     */
    public static final FluentBeanStyle INSTANCE = new FluentBeanStyle();

    /**
     * Only for subclasses, use {@link #INSTANCE} otherwise.
     */
    protected FluentBeanStyle() {
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.BeanStyle#isGetterMethod(java.lang.Class,
     * java.lang.reflect.Method)
     */
    @Override
    public boolean isGetterMethod(Method method) {
        requireNonNull(method, "method");
        return isNoParameterInMethod(method) && (method.getReturnType() != void.class
                || method.getReturnType() == Optional.class);
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.BeanStyle#isSetterMethod(java.lang.Class,
     * java.lang.reflect.Method)
     */
    @Override
    public boolean isSetterMethod(Method method) {
        requireNonNull(method, "method");
        return isOneParameterInMethod(method) && this.methodReturnsDeclaringType(method);
    }

    private boolean methodReturnsDeclaringType(Method method) {
        return ReflectionUtil.areClassesRelated(method.getDeclaringClass(), method.getReturnType());
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.BeanStyle#convertGetterNameToFieldName(java.lang.
     * String)
     */
    @Override
    public String convertGetterNameToFieldName(String getterName) {
        requireNonNull(getterName, "getterName");
        return getterName;
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.BeanStyle#convertSetterNameToFieldName(java.lang.
     * String)
     */
    @Override
    public String convertSetterNameToFieldName(String setterName) {
        requireNonNull(setterName, "setterName");
        return setterName;
    }

    @Override
    public Class<?> determineFieldTypeFromGetterAndSetter(Class<?> beanType, Method getterMethod,
            Method setterMethod) throws InvalidIBeanTypeException {
        requireNonNull(getterMethod, "getterMethod");
        requireNonNull(setterMethod, "setterMethod");
        Class<?>[] argTypes = setterMethod.getParameterTypes();
        assertForBeanType(beanType, argTypes.length == 1,
                "unexpected no of arguments in setter " + setterMethod);
        final Class<?> getterRetType = getterMethod.getReturnType();
        final Class<?> setterArgType = argTypes[0];
        assertForBeanType(beanType,
                setterArgType == getterRetType || getterRetType == Optional.class,
                "incompatible types of getter " + getterMethod + "with setter " + setterMethod);
        return setterArgType;
    }

}
