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
 * Extends {@link ModificationAware} with functionality to determine which
 * fields have been modified.
 * 
 * @see ModificationAware
 * @author alex@coliper.org
 */
public interface ModificationAwareExt extends ModificationAware {

    /**
     * Gives the names of all fields whose setter has been called since
     * creation or the last call of {@link #resetModified()}.
     *
     * @return the names of the modified fields, an empty array if no field
     *         was modified. Field names are derived from getter and setter
     *         names according to the bean style, for example "name" for
     *         {@code setName()}. The order of the names is not defined.
     */
    String[] getModifiedFieldNames();

    /**
     * Checks if the setter of every field has been called since creation or
     * the last call of {@link #resetModified()}. Can for example be used to
     * check if an initialization is complete. To check field values instead
     * of setter calls use {@link Completable}.
     *
     * @return {@code true} if every setter has been called
     */
    boolean allFieldsModified();
}
