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
 * Marker extension interface that makes getters throw a
 * {@link NullSafetyException} instead of returning {@code null}:
 *
 * <pre>
 * <code>
 * public interface Person extends NullSafe {
 *     String getName();
 *     void setName(String name);
 * }
 *
 * Person person = IBean.newOf(Person.class);
 * person.getName();          // throws NullSafetyException
 * person.setName("John");
 * person.getName();          // "John"
 * </code>
 * </pre>
 *
 * This detects missing values early, where they are read, but it does not
 * prevent them. The check also applies to getters returning {@link Optional},
 * which throw instead of returning an empty {@code Optional}. For fields that
 * may legitimately be empty a bean style with {@code Optional} support
 * ({@link ClassicBeanStyleWithOptionalSupport} or {@link FluentBeanStyle})
 * together with {@link Completable} is usually the better choice.
 *
 * @author alex@coliper.org
 */
public interface NullSafe {

}
