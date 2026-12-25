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

package org.coliper.ibean.codegen;

/**
 * Implemented by the bean classes that {@link CodegenIBeanFactory} generates
 * for bean types with custom extension interfaces. Gives
 * {@link CustomExtensionDispatcher} direct access to the fields of the bean.
 * Used internally by the framework. The method names start with {@code $_} to
 * avoid clashes with methods of bean interfaces.
 *
 * @author alex@coliper.org
 */
public interface CustomExtensionBean {

    /**
     * Reads a field directly, without calling the getter.
     *
     * @param ordinal
     *            the {@link org.coliper.ibean.IBeanFieldMetaInfo#ordinal()} of
     *            the field
     * @return the field value, primitive values as their wrapper types
     * @throws IllegalArgumentException
     *             if there is no field with this ordinal
     */
    Object $_getFieldValue(int ordinal);

    /**
     * Writes a field directly, without calling the setter.
     *
     * @param ordinal
     *            the {@link org.coliper.ibean.IBeanFieldMetaInfo#ordinal()} of
     *            the field
     * @param value
     *            the new value, of the field type, respectively its wrapper
     *            type for primitive fields
     * @throws IllegalArgumentException
     *             if there is no field with this ordinal or if {@code value} is
     *             {@code null} for a primitive field
     * @throws ClassCastException
     *             if {@code value} is not of the field type
     */
    void $_setFieldValue(int ordinal, Object value);

    /**
     * Sets the dispatcher of the bean. Called once by the framework right after
     * the bean was created.
     *
     * @param dispatcher
     *            the dispatcher for the extension handlers of this bean
     */
    void $_setCustomExtensionDispatcher(CustomExtensionDispatcher dispatcher);
}
