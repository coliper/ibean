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

package org.coliper.ibean.extension.custom;

import org.coliper.ibean.IBeanFieldMetaInfo;

/**
 * Read and write access to the field values of a bean, provided to
 * {@link ExtensionHandler}s, for example in
 * {@link ExtensionHandler#handleExtendedInterfaceCall(IBeanContext, IBeanFieldAccess, Object, java.lang.reflect.Method, Object[])}.
 * Accessing fields this way bypasses getters, setters and all handlers.
 * <p>
 * Values are not converted. They need to be of the field type, respectively of
 * its wrapper type for primitive fields. A value of another type, for example
 * an {@code Integer} for a {@code long} field, leads to a
 * {@link ClassCastException}: with
 * {@link org.coliper.ibean.codegen.CodegenIBeanFactory} when the field is set,
 * with {@link org.coliper.ibean.proxy.ProxyIBeanFactory} only when the field is
 * read by its getter.
 *
 * @author alex@coliper.org
 */
public interface IBeanFieldAccess {

    /**
     * Changes the value of a field.
     *
     * @param fieldName
     *            the name of an existing field
     * @param newValue
     *            the new value of the field, of the field type; may be
     *            {@code null} unless the field type is primitive
     * @throws IllegalArgumentException
     *             if the field does not exist or if {@code null} is passed for
     *             a primitive field
     */
    void setFieldValue(String fieldName, Object newValue);

    /**
     * Retrieves the value of a field.
     *
     * @param fieldName
     *            the name of an existing field
     * @return the field value, may be {@code null}. Values of primitive fields
     *         are returned as their wrapper types.
     * @throws IllegalArgumentException
     *             if the field does not exist
     */
    Object getFieldValue(String fieldName);

    /**
     * Changes the value of a field.
     *
     * @param fieldMeta
     *            the field, which must belong to the bean type
     * @param newValue
     *            the new value of the field, of the field type; may be
     *            {@code null} unless the field type is primitive
     * @throws IllegalArgumentException
     *             if {@code null} is passed for a primitive field
     */
    void setFieldValue(IBeanFieldMetaInfo fieldMeta, Object newValue);

    /**
     * Retrieves the value of a field.
     *
     * @param fieldMeta
     *            the field, which must belong to the bean type
     * @return the field value, may be {@code null}. Values of primitive fields
     *         are returned as their wrapper types.
     */
    Object getFieldValue(IBeanFieldMetaInfo fieldMeta);

}
