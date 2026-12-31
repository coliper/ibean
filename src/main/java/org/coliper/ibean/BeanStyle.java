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

package org.coliper.ibean;

import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;

import org.coliper.ibean.beanstyle.ClassicBeanStyle;
import org.coliper.ibean.beanstyle.ClassicBeanStyleWithOptionalSupport;
import org.coliper.ibean.beanstyle.FluentBeanStyle;
import org.coliper.ibean.proxy.BeanStyleHandler;

/**
 * Defines how getters and setters of a bean interface are named and which
 * signatures they have.
 * <p>
 * The best known bean style is the one of the <a href=
 * "https://www.oracle.com/java/technologies/javase/javabeans-spec.html">
 * JavaBeans specification</a>. For a property <em>xyz</em> of type <em>T</em>
 * it defines the getter {@code T getXyz()} and the setter
 * {@code void setXyz(T t)}. This is the default style of <em>IBean</em>,
 * available as {@link #CLASSIC}. The other built-in styles are
 * {@link #CLASSIC_WITH_OPTIONAL} and {@link #FLUENT}. A factory uses exactly
 * one bean style, which is set when building the factory, for example with
 * {@link org.coliper.ibean.codegen.CodegenIBeanFactory.Builder#withBeanStyleFluent()}.
 *
 * <h2>Custom bean styles</h2>
 *
 * A custom style is a subclass of {@code BeanStyle} implementing its five
 * abstract methods. They are called once per bean interface by
 * {@link IBeanMetaInfoParser}, which uses them to validate the interface and to
 * find its properties:
 * <ol>
 * <li>For each abstract method of the interface it calls
 * {@link #isGetterMethod(Method)} and {@link #isSetterMethod(Method)}. A method
 * that is neither a getter nor a setter, nor a wither (see below), makes the
 * interface invalid.</li>
 * <li>For each getter and setter it derives the property name with
 * {@link #convertGetterNameToFieldName(String)} respectively
 * {@link #convertSetterNameToFieldName(String)}.</li>
 * <li>For each pair of getter and setter with the same property name it
 * determines the property type with
 * {@link #determineFieldTypeFromGetterAndSetter(Class, Method, Method)}, which
 * also checks that both methods fit together. For properties that have a
 * wither but no setter, the wither is passed instead of the setter.</li>
 * </ol>
 * Withers like {@code Person withName(String name)}, which return a changed
 * copy of the bean, are the same in all bean styles, so a custom style does not
 * need to consider them.
 * <p>
 * A bean style can also change the runtime behavior of getters and setters.
 * {@link FluentBeanStyle} for example returns the bean from setters, and
 * getters returning {@code Optional} wrap the property value. Such behavior is
 * implemented separately for each factory:
 * <ul>
 * <li>for {@link org.coliper.ibean.codegen.CodegenIBeanFactory} with a
 * {@link org.coliper.ibean.codegen.BeanStyleSpecificCodeGenerator}, passed
 * together with the style to
 * {@link org.coliper.ibean.codegen.CodegenIBeanFactory.Builder#withBeanStyleCustom(BeanStyle, org.coliper.ibean.codegen.BeanStyleSpecificCodeGenerator)},</li>
 * <li>for {@link org.coliper.ibean.proxy.ProxyIBeanFactory} with a
 * {@link BeanStyleHandler}, passed together with the style to
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory.Builder#withBeanStyle(BeanStyle, BeanStyleHandler)}.</li>
 * </ul>
 * Bean styles are stateless: all instances of the same class are equal.
 *
 * @author alex@coliper.org
 */
public abstract class BeanStyle {

    /**
     * Predefined bean style following the commonly known Java beans
     * specification.
     * 
     * @see ClassicBeanStyle
     */
    public static final BeanStyle CLASSIC = ClassicBeanStyle.INSTANCE;

    /**
     * Predefined bean style with getters and setters named like the property,
     * setters returning the bean for chaining, and with {@code Optional}
     * support in getters.
     *
     * @see FluentBeanStyle
     */
    public static final BeanStyle FLUENT = FluentBeanStyle.INSTANCE;

    /**
     * Predefined bean style mostly following the commonly known Java beans
     * specification with the exception of an {@code Optional} support in
     * getters.
     *
     * @see ClassicBeanStyleWithOptionalSupport
     */
    public static final BeanStyle CLASSIC_WITH_OPTIONAL =
            ClassicBeanStyleWithOptionalSupport.INSTANCE;

    /**
     * Helper method checking if a given method has exactly one argument.
     * 
     * @param method
     *            the method to check
     * @return <code>true</code> if method has one param
     */
    protected static boolean isOneParameterInMethod(Method method) {
        requireNonNull(method, "method");
        return method.getParameterTypes().length == 1;
    }

    /**
     * Helper method checking if a given method has no arguments.
     * 
     * @param method
     *            the method to check
     * @return <code>true</code> if method does not have any params
     */
    protected static boolean isNoParameterInMethod(Method method) {
        requireNonNull(method, "method");
        return method.getParameterTypes().length == 0;
    }

    /**
     * Throws an {@link InvalidIBeanTypeException} if a given condition is not
     * met.
     * 
     * @param beanType
     *            the related IBean class that will be passed to the thrown
     *            Exception in case exception is thrown
     * @param condition
     *            if this parameter evaluates to <code>false</code> the
     *            exception will be thrown
     * @param message
     *            the message to be passed to the exception in case exception is
     *            thrown
     * @throws InvalidIBeanTypeException
     *             if the given condition is not met
     */
    protected static void assertForBeanType(Class<?> beanType, boolean condition, String message)
            throws InvalidIBeanTypeException {
        if (!condition) {
            throw new InvalidIBeanTypeException(beanType, message);
        }
    }

    /**
     * Determines if a given method is a potential getter method in this bean
     * style. Typically it checks if the method conforms to the required
     * signature and naming convention of the style. This method should not do
     * any checks about the type the method belongs to.
     * <p>
     * See {@link ClassicBeanStyle#isGetterMethod(Method)} for a concrete
     * example.
     * 
     * @param method
     *            the {@code Method} to test
     * @return <code>true</code> if the method matches the requirements for a
     *         getter
     */
    public abstract boolean isGetterMethod(Method method);

    /**
     * Determines if a given method is a potential setter method in this bean
     * style. Typically it checks if the method conforms to the required
     * signature and naming convention of the style. This method should not do
     * any checks about the type the method belongs to.
     * <p>
     * See {@link ClassicBeanStyle#isSetterMethod(Method)} for a concrete
     * example.
     * 
     * @param method
     *            the {@code Method} to test
     * @return <code>true</code> if the method matches the requirements for a
     *         setter
     */
    public abstract boolean isSetterMethod(Method method);

    /**
     * Derives the name of a bean field from the name of its corresponding
     * getter method. This method can assume that the given getter name has been
     * checked for compliance via {@link #isGetterMethod(Method)}.
     * 
     * @param getterName
     *            the name of a method that has been identified as a potential
     *            getter
     * @return the name of the bean field; names are case sensitive
     * @throws IllegalArgumentException
     *             if a conversion is not possible
     */
    public abstract String convertGetterNameToFieldName(String getterName)
            throws IllegalArgumentException;

    /**
     * Derives the name of a bean field from the name of its corresponding
     * setter method. This method can assume that the given setter name has been
     * checked for compliance via {@link #isSetterMethod(Method)}.
     * 
     * @param setterName
     *            the name of a method that has been identified as a potential
     *            setter
     * @return the name of the bean field; names are case sensitive
     * @throws IllegalArgumentException
     *             if a conversion is not possible
     */
    public abstract String convertSetterNameToFieldName(String setterName)
            throws IllegalArgumentException;

    /**
     * Determines the type of a bean field from given corresponding getter and
     * setter method. Implementations of this method can assume that both given
     * methods have been checked for getter and setter compliance and that both
     * methods match in terms of method names. Implementations need to determine
     * the type of the field and need to check if both getter and setter match
     * to the type. That means that for example not only the given setter should
     * be looked at to find out the field type.
     * 
     * @param beanType
     *            the examined bean class
     * @param getterMethod
     *            a method of the {@code beanType} that is proven to be a
     *            potential getter
     * @param setterMethod
     *            a method of the {@code beanType} that is proven to be a
     *            potential setter, or the wither if the field has no setter
     * @return the type of the bean field
     * @throws InvalidIBeanTypeException
     *             if either the type cannot be determined for any reason or if
     *             the concluded types of setter and getter do not match
     */
    public abstract Class<?> determineFieldTypeFromGetterAndSetter(Class<?> beanType,
            Method getterMethod, Method setterMethod) throws InvalidIBeanTypeException;

    /**
     * Bean styles are stateless, therefore all instances of the same
     * {@link BeanStyle} subclass are equal.
     *
     * @param obj
     *            the object to compare with
     * @return {@code true} if {@code obj} is of exactly the same class
     * @see java.lang.Object#equals(java.lang.Object)
     */
    @Override
    public boolean equals(Object obj) {
        if (obj == null) {
            return false;
        }
        return this.getClass() == obj.getClass();
    }

    /*
     * (non-Javadoc)
     * 
     * @see java.lang.Object#hashCode()
     */
    @Override
    public int hashCode() {
        return this.getClass().hashCode();
    }

}
