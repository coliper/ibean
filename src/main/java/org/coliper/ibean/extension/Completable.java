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

package org.coliper.ibean.extension;

import java.util.Optional;

import org.coliper.ibean.beanstyle.ClassicBeanStyleWithOptionalSupport;
import org.coliper.ibean.beanstyle.FluentBeanStyle;

/**
 * Extension interface that checks whether all mandatory fields of a bean have
 * a value other than {@code null}.
 * <ul>
 * <li>Fields with a getter returning {@link Optional} are optional and are not
 * checked. Such getters require a bean style with {@code Optional} support,
 * {@link ClassicBeanStyleWithOptionalSupport} or {@link FluentBeanStyle}.</li>
 * <li>Primitive fields always have a value and are not checked either.</li>
 * <li>All other fields are mandatory.</li>
 * </ul>
 * The type parameter {@code T} should be the bean type. It is the return type
 * of {@link #assertComplete()}, which allows to put the check at the end of a
 * chain of setter calls. For example with {@link FluentBeanStyle}:
 *
 * <pre>
 * <code>
 * public interface Person extends Completable&lt;Person&gt; {
 *     String firstName();
 *     Person firstName(String s);
 *
 *     String lastName();
 *     Person lastName(String s);
 *
 *     Optional&lt;LocalDate&gt; dateOfBirth();    // optional
 *     Person dateOfBirth(LocalDate d);
 * }
 *
 * // IBean configured with the fluent bean style
 * // fine, dateOfBirth is optional
 * Person p1 = IBean.newOf(Person.class).firstName("John").lastName("Doe").assertComplete();
 *
 * // throws BeanIncompleteException, firstName is missing
 * Person p2 = IBean.newOf(Person.class).lastName("Doe").assertComplete();
 *
 * // throws BeanIncompleteException, lastName is null
 * Person p3 = IBean.newOf(Person.class).firstName("John").lastName(null).assertComplete();
 * </code>
 * </pre>
 *
 * {@code Completable} checks values, not setter calls. To find out which
 * setters were called use {@link ModificationAwareExt}.
 *
 * @param <T>
 *            the bean type
 * @author alex@coliper.org
 */
public interface Completable<T> {
    /**
     * Checks if all mandatory fields have a value other than {@code null}.
     *
     * @return {@code true} if all mandatory fields are set
     * @see Completable
     */
    boolean isComplete();

    /**
     * Checks if all mandatory fields have a value other than {@code null} and
     * throws an exception otherwise.
     *
     * @return this bean, for chaining
     * @throws BeanIncompleteException
     *             if a mandatory field is {@code null}
     * @see Completable
     */
    T assertComplete() throws BeanIncompleteException;
}
