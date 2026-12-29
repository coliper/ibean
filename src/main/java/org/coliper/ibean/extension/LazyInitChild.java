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

/**
 * Extension interface for the automatic creation of nested beans. Chained
 * getter calls like {@code customer.getAddress().setCity(city)} fail with a
 * {@code NullPointerException} if the nested bean does not exist yet. The lazy
 * initialization interfaces create the nested bean on first access instead:
 *
 * <pre>
 * <code>
 * public interface Address extends LazyInitChild {
 *     String getCity();
 *     void setCity(String city);
 * }
 *
 * public interface Customer extends LazyInitParent {
 *     Address getAddress();
 *     void setAddress(Address address);
 * }
 *
 * Customer customer = IBean.newOf(Customer.class);
 * customer.getAddress().setCity("Springfield");    // the Address is created on first access
 * </code>
 * </pre>
 *
 * The feature consists of two interfaces:
 * <ul>
 * <li>{@code LazyInitChild} for the bean types that may be created this
 * way,</li>
 * <li>{@link LazyInitParent} for the bean types whose getters create missing
 * nested beans.</li>
 * </ul>
 * {@link LazyInit} combines both and is the simplest choice if there is no need
 * to distinguish.
 * <p>
 * Nested beans are created by the same factory as their parent, so they use
 * the same bean style.
 *
 * @author alex@coliper.org
 */
public interface LazyInitChild {

}
