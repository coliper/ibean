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

import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.proxy.ProxyIBeanFactory;

//@formatter:off 
/**
 * Creates bean instances for bean interfaces:
 *
 * <pre>
 * <code>
 *     IBeanFactory factory = CodegenIBeanFactory.builder().withDefaultInterfaceSupport().build();
 *     Person person = factory.create(Person.class);
 * </code>
 * </pre>
 *
 * Usually the factory behind {@link IBean#newOf(Class)} is used, but factories
 * can also be used directly, for example to inject them with a dependency
 * injection framework. There are two implementations:
 * {@link CodegenIBeanFactory}, which compiles bean implementations at runtime and
 * is used by default, and {@link ProxyIBeanFactory}, which is based on Java
 * dynamic proxies and serves as a fallback where runtime compilation is not
 * possible. Both are thread safe.
 *
 * <h2>Valid bean interfaces</h2>
 *
 * A factory can create beans of an interface that follows these rules:
 * <ul>
 * <li>Every abstract method is either a getter, a setter, a wither or a method of an
 *     extension interface that is supported by the factory. Default and static
 *     methods are ignored, so they can be used for additional logic, but they
 *     can not implement getters or setters, and they are not treated as
 *     withers.</li>
 * <li>A getter and a setter for the same name define a property. Every setter
 *     needs a matching getter, and every getter needs a matching setter or
 *     wither (see below). In this example
 *     {@code firstName} and {@code dateOfBirth} are the properties:
 * <pre>
 * <code>
 *     public interface Person {
 *         String getFirstName();
 *         void setFirstName(String s);
 *
 *         LocalDate getDateOfBirth();
 *         void setDateOfBirth(LocalDate d);
 *     }
 * </code>
 * </pre></li>
 * <li>In addition to the setter or instead of it a property can have a
 *     <em>wither</em>, in any bean style: a method named "with" plus the
 *     capitalized property name, with one parameter of the property type,
 *     returning the bean interface or one of its super interfaces. For example
 *     {@code Person withFirstName(String s)}. A wither also needs a matching
 *     getter. It returns a shallow copy of the
 *     bean with the new property value and never changes the bean itself. The
 *     copy is a new bean with the initial state of all extension interfaces, so
 *     for example the copy of a frozen bean is not frozen.</li>
 * <li>All methods of all super interfaces count, regardless of the level on
 *     which they are declared. So getters, setters and withers can be
 *     declared in different interfaces, as long as the interface passed to
 *     {@link #create(Class)} contains a getter and a setter or wither for each
 *     property.</li>
 * <li>Which methods are getters and setters and which types they must have is
 *     defined by the {@link BeanStyle} of the factory. All built-in bean styles
 *     require getter and setter of a property to use exactly the same type: a
 *     {@code boolean} getter does not match a {@code Boolean} setter. Only
 *     getters may return an {@code Optional} of this type, if the bean style
 *     supports it. The same applies to getter and wither.</li>
 * <li>Methods of extension interfaces, like {@code freeze()} of
 *     {@link org.coliper.ibean.extension.Freezable}, are not treated as getters,
 *     setters or withers. The factory implements them, but only for the extension
 *     interfaces that are enabled in the factory. See package
 *     {@link org.coliper.ibean.extension} for the built-in extension
 *     interfaces.</li>
 * </ul>
 * If an interface violates these rules {@link #create(Class)} throws an
 * {@link InvalidIBeanTypeException}.
 *
 * @author alex@coliper.org
 */
//@formatter:on 
public interface IBeanFactory {

    /**
     * Creates a new instance of a given bean interface.
     *
     * @param beanType
     *            a bean interface that follows the rules described above,
     *            using the bean style and only extension interfaces supported
     *            by this factory
     * @param <T>
     *            the bean interface type
     * @return a new bean, never {@code null}, with all properties set to their
     *         Java default values: {@code null} for objects, zero for numbers
     *         and {@code false} for {@code boolean}
     * @throws InvalidIBeanTypeException
     *             if {@code beanType} is not a valid bean interface for this
     *             factory
     */
    <T> T create(Class<T> beanType) throws InvalidIBeanTypeException;

}
