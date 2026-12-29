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

import java.util.Collection;

/**
 * Extension interface that adds {@link #clone()} and {@link #deepClone()} to a
 * bean.
 *
 * <pre>
 * <code>
 * public interface Order extends CloneableBean&lt;Order&gt; {
 *     List&lt;String&gt; getItems();
 *     void setItems(List&lt;String&gt; items);
 * }
 *
 * Order copy = order.clone();
 * copy.getItems() == order.getItems();         // true, the list is shared
 *
 * Order deepCopy = order.deepClone();
 * deepCopy.getItems() == order.getItems();     // false, the list was copied
 * deepCopy.equals(order);                      // true
 * </code>
 * </pre>
 *
 * The type parameter {@code T} is the return type of both methods. It should
 * be the bean type or one of its super types, which saves casting the clone.
 * A clone always has the same type as the original bean.
 * <p>
 * A clone gets the field values of the original, but the initial state of all
 * other extension interfaces. For example the clone of a frozen
 * {@link Freezable} bean is not frozen, and a clone is not marked as modified
 * by {@link ModificationAware}.
 *
 * @param <T>
 *            the bean type
 * @author alex@coliper.org
 */
public interface CloneableBean<T> extends Cloneable {
    /**
     * Creates a shallow copy of this bean: the clone references the same
     * field values as the original. Use {@link #deepClone()} to copy the field
     * values as well.
     *
     * @return a new bean of the same type
     */
    T clone();

    /**
     * Creates a deep copy of this bean, which also copies the field values:
     * <ul>
     * <li>Fields of type {@link CloneableBean} are deep cloned
     * recursively.</li>
     * <li>{@link Collection}s that are {@link Cloneable} (like
     * {@code ArrayList} or {@code HashSet}) are cloned. If the clone is
     * modifiable, that is, supports {@link Collection#clear()} and
     * {@link Collection#add(Object)}, its elements are replaced by their deep
     * clones.</li>
     * <li>Other {@link Cloneable} values, like arrays or {@code Date}, are
     * cloned with their {@code clone()} method, without deep cloning their
     * content.</li>
     * <li>All other values are shared, which is fine for immutable values like
     * {@code String} or {@code LocalDate}. This includes collections that are
     * not {@code Cloneable}, like the ones from {@code List.of()}.</li>
     * </ul>
     * Within one {@code deepClone()} call every object is cloned only once.
     * Objects that are referenced several times, also via reference cycles,
     * are replaced by the same clone, so the copy has the same structure as the
     * original. For more sophisticated deep cloning use a dedicated
     * library.
     *
     * @return a new bean of the same type
     */
    T deepClone();
}
