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

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.InvalidIBeanTypeException;

/**
 * The default bean style, following the <a href=
 * "https://www.oracle.com/java/technologies/javase/javabeans-spec.html">
 * JavaBeans specification</a>. Available as {@link BeanStyle#CLASSIC}.
 * <p>
 * For each property there is
 * <ul>
 * <li>a getter without parameters, returning the property type and named
 * "get" plus the capitalized property name. Getters of primitive
 * {@code boolean} properties may start with "is" instead.</li>
 * <li>a setter with one parameter of the property type, returning
 * {@code void} and named "set" plus the capitalized property name.</li>
 * </ul>
 * For example:
 *
 * <pre>
 * <code>
 * public interface Address {
 *     String getZipCode();
 *     void setZipCode(String zipCode);
 *
 *     boolean isVerified();
 *     void setVerified(boolean verified);
 * }
 * </code>
 * </pre>
 *
 * In addition to the setter or instead of it a property can have a wither like
 * {@code Address withZipCode(String zipCode)}, see {@link IBeanFactory}.
 * <p>
 * A variant that also allows getters returning {@code Optional} is
 * {@link ClassicBeanStyleWithOptionalSupport}.
 *
 * @author alex@coliper.org
 */
public class ClassicBeanStyle extends BeanStyle {
    private static final String GETTER_PREFIX = "get";
    private static final String SETTER_PREFIX = "set";
    private static final String GETTER_BOOL_PREFIX = "is";

    /**
     * The instance of this bean style, also available as
     * {@link BeanStyle#CLASSIC}.
     */
    public static final ClassicBeanStyle INSTANCE = new ClassicBeanStyle();

    /**
     * Only for subclasses, use {@link #INSTANCE} otherwise.
     */
    protected ClassicBeanStyle() {
    }

    /**
     * Checks if the given method
     * <ul>
     * <li>does not return void,</li>
     * <li>has no parameters</li>
     * <li>and has a name that starts with "get" followed by at least one
     * character, or with "is" followed by at least one character if it returns
     * {@code boolean}.</li>
     * </ul>
     * 
     * @see org.coliper.ibean.BeanStyle#isGetterMethod(java.lang.reflect.Method)
     */
    @Override
    public boolean isGetterMethod(Method method) {
        requireNonNull(method, "method");
        if (this.hasGetterMethodSignature(method)) {
            return this.hasMethodNameRealPrefix(method, GETTER_PREFIX)
                    || isBoolGetterWithIsPrefix(method);
        }
        return false;
    }

    /**
     * @return
     */
    private boolean isBoolGetterWithIsPrefix(Method method) {
        return method.getReturnType() == boolean.class
                && this.hasMethodNameRealPrefix(method, GETTER_BOOL_PREFIX);
    }

    /**
     * Checks if the given method
     * <ul>
     * <li>returns void,</li>
     * <li>has exactly one parameter</li>
     * <li>and has a name that starts with "set" followed by at least one
     * character.</li>
     * </ul>
     * 
     * @see org.coliper.ibean.BeanStyle#isSetterMethod(java.lang.reflect.Method)
     */
    @Override
    public boolean isSetterMethod(Method method) {
        requireNonNull(method, "method");
        return hasSetterMethodSignature(method) && hasMethodNameRealPrefix(method, SETTER_PREFIX);
    }

    private boolean hasMethodNameRealPrefix(Method method, String prefix) {
        return method.getName().startsWith(prefix) && prefix.length() < method.getName().length();
    }

    /**
     * Checks the signature of a potential getter, regardless of its name.
     *
     * @param method
     *            the method to check
     * @return {@code true} if the method has no parameters and does not return
     *         {@code void}
     */
    protected boolean hasGetterMethodSignature(Method method) {
        return isNoParameterInMethod(method) && method.getReturnType() != void.class;
    }

    /**
     * Checks the signature of a potential setter, regardless of its name.
     *
     * @param method
     *            the method to check
     * @return {@code true} if the method has exactly one parameter and returns
     *         {@code void}
     */
    protected boolean hasSetterMethodSignature(Method method) {
        return isOneParameterInMethod(method) && method.getReturnType() == void.class;
    }

    /**
     * Cuts off "get" respectively "is" and converts the first character of
     * the remainder to lower case, for example "getZipCode" to "zipCode".
     * 
     * @see org.coliper.ibean.BeanStyle#convertGetterNameToFieldName(java.lang.String)
     */
    @Override
    public String convertGetterNameToFieldName(String getterName) {
        requireNonNull(getterName, "getterName");
        if (getterName.startsWith(GETTER_PREFIX)) {
            return this.cutOffPrefixAndDecapitalize(getterName, GETTER_PREFIX);
        }
        if (getterName.startsWith(GETTER_BOOL_PREFIX)) {
            return this.cutOffPrefixAndDecapitalize(getterName, GETTER_BOOL_PREFIX);
        }
        throw new IllegalArgumentException("invalid setter method name '" + getterName + "'");
    }

    /**
     * Cuts off "set" and converts the first character of the remainder to
     * lower case, for example "setZipCode" to "zipCode".
     * 
     * @see org.coliper.ibean.BeanStyle#convertSetterNameToFieldName(java.lang.String)
     */
    @Override
    public String convertSetterNameToFieldName(String setterName) {
        requireNonNull(setterName, "setterName");
        checkArgument(setterName.startsWith(SETTER_PREFIX), "invalid setter method name '%s'",
                setterName);
        return this.cutOffPrefixAndDecapitalize(setterName, SETTER_PREFIX);
    }

    /**
     * Returns the parameter type of the setter, which must be identical to the
     * return type of the getter.
     *
     * @see org.coliper.ibean.BeanStyle#determineFieldTypeFromGetterAndSetter(Class,
     *      Method, Method)
     */
    @Override
    public Class<?> determineFieldTypeFromGetterAndSetter(Class<?> beanType, Method getterMethod,
            Method setterMethod) throws InvalidIBeanTypeException {
        requireNonNull(getterMethod, "getterMethod");
        requireNonNull(setterMethod, "setterMethod");
        Class<?>[] argTypes = setterMethod.getParameterTypes();
        assertForBeanType(beanType, argTypes.length == 1,
                "unexpected no of arguments in setter " + setterMethod);
        assertForBeanType(beanType, argTypes[0] == getterMethod.getReturnType(),
                "incompatible types of getter " + getterMethod + "with setter " + setterMethod);
        return argTypes[0];
    }

    private String cutOffPrefixAndDecapitalize(String methodName, String prefix) {
        final StringBuilder fieldName = new StringBuilder(methodName);
        fieldName.delete(0, prefix.length()); // cut off prefix
        // convert first character to lower case
        fieldName.setCharAt(0, Character.toLowerCase(fieldName.charAt(0)));
        return fieldName.toString();
    }

}
