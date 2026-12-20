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
 * Extension interface that tells whether a bean was modified since its
 * creation or since the last call of {@link #resetModified()}. A bean counts
 * as modified as soon as a setter is called, even if the setter did not change
 * the value. This can for example be used to decide whether a bean needs to be
 * saved.
 *
 * <pre>
 * <code>
 * Person person = IBean.newOf(Person.class);    // Person extends ModificationAware
 * person.isModified();      // false
 * person.setName("John");
 * person.isModified();      // true
 * person.resetModified();
 * person.isModified();      // false
 * </code>
 * </pre>
 *
 * To find out which fields were set use {@link ModificationAwareExt}.
 *
 * @author alex@coliper.org
 */
public interface ModificationAware {
    /**
     * Tells if the bean was modified.
     *
     * @return {@code true} if a setter has been called since creation or the
     *         last {@link #resetModified()}
     */
    boolean isModified();

    /**
     * Marks the bean as not modified.
     */
    void resetModified();
}
