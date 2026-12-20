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

import org.coliper.ibean.beanstyle.ModernBeanStyle;

/**
 * Extension interface that makes a bean immutable ("frozen"): after
 * {@link #freeze()} every setter throws a {@link BeanFrozenException}.
 *
 * <pre>
 * <code>
 * public interface Person extends Freezable&lt;Person&gt; {
 *     String getName();
 *     void setName(String name);
 * }
 *
 * Person person = IBean.newOf(Person.class);
 * person.setName("John");
 * person.freeze();
 * person.setName("Paul");    // throws BeanFrozenException
 * </code>
 * </pre>
 *
 * The type parameter {@code T} should be the bean type. It is the return type
 * of {@link #freeze()}, which allows to chain it with setters of the
 * {@link ModernBeanStyle}, for example {@code bean.name("John").freeze()}.
 * <p>
 * Freezing affects only the bean itself, not the objects it references, like
 * nested beans or collections. Clones of a frozen bean (see
 * {@link CloneableBean}) are not frozen. To make a bean mutable again use
 * {@link TempFreezable}.
 *
 * @param <T>
 *            the bean type
 * @author alex@coliper.org
 */
public interface Freezable<T> {
    /**
     * Makes the bean immutable, so that all further setter calls throw a
     * {@link BeanFrozenException}. Calling it on a frozen bean has no effect.
     *
     * @return this bean, for chaining with setter calls in
     *         {@link ModernBeanStyle}
     */
    T freeze();

    /**
     * Tells if the bean is frozen.
     *
     * @return {@code true} if {@link #freeze()} was called (and, for a
     *         {@link TempFreezable}, not reverted by
     *         {@link TempFreezable#unfreeze()})
     */
    boolean isFrozen();
}
