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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;

import org.coliper.ibean.IBeanFieldMetaInfo;

/**
 * Base class for {@link ExtensionHandler}s that store data per bean, like the
 * modification flag of {@link org.coliper.ibean.extension.ModificationAware}.
 * Each bean gets its own handler instance.
 * <p>
 * The easiest way to implement the methods of the extension interface is to
 * let the handler implement the extension interface as well:
 * {@link #handleExtendedInterfaceCall(IBeanContext, IBeanFieldAccess, Object, Method, Object[])}
 * forwards every call of an extension interface method on the bean to the
 * same method of the handler. Getter and setter calls can be intercepted by
 * overriding
 * {@link #interceptGetterCall(IBeanContext, IBeanFieldMetaInfo, IBeanFieldAccess, Object, Object)}
 * respectively
 * {@link #interceptSetterCall(IBeanContext, IBeanFieldMetaInfo, Object, Object)}.
 * <p>
 * The data of the handler can be included in {@code equals()},
 * {@code hashCode()} and {@code toString()} of the bean by overriding
 * {@link #fieldValuesForEquals()} and {@link #fieldValuesForToString()}. By
 * default it is not included.
 * <p>
 * The following handler counts the setter calls of a bean. The count is shown
 * in {@code toString()}, but does not affect {@code equals()}:
 *
 * <pre>
 * <code>
 * public interface Versioned {
 *     int version();
 * }
 *
 * public class VersionedHandler extends StatefulExtensionHandler implements Versioned {
 *     private int version = 0;
 *
 *     &#64;Override
 *     public Object interceptSetterCall(IBeanContext&lt;?&gt; context, IBeanFieldMetaInfo fieldMeta,
 *             Object newValue, Object beanInstance) {
 *         this.version++;
 *         return newValue;
 *     }
 *
 *     &#64;Override
 *     public int version() {
 *         return this.version;
 *     }
 *
 *     &#64;Override
 *     public Map&lt;String, Object&gt; fieldValuesForToString() {
 *         return Map.of("version", this.version);
 *     }
 * }
 * </code>
 * </pre>
 *
 * See {@link org.coliper.ibean.proxy.handler.FreezableHandler} for another
 * example.
 *
 * @author alex@coliper.org
 */
public abstract non-sealed class StatefulExtensionHandler implements ExtensionHandler {

    /**
     * Calls the same method with the same parameters on the handler itself,
     * which therefore needs to implement the extension interface. Exceptions
     * thrown by the handler method are passed on unchanged. Override this
     * method if the handler does not implement the extension interface.
     *
     * @see ExtensionHandler#handleExtendedInterfaceCall(IBeanContext,
     *      IBeanFieldAccess, Object, Method, Object[])
     */
    @Override
    public Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
            Object beanInstance, Method method, Object[] params) throws Throwable {
        try {
            return method.invoke(this, params);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /**
     * Provides the data of this handler that is part of the bean's
     * {@code equals()} and {@code hashCode()}. Two beans are only equal if,
     * besides their field values, the maps of their stateful handlers are
     * equal. The hash code of the bean is calculated from the field values and
     * these maps.
     * <p>
     * Values are compared with their {@code equals()} methods. Beans with a
     * custom {@code _equals()} respectively {@code _hashCode()} method (see
     * {@link org.coliper.ibean.IBeanTypeMetaInfo#customEqualsMethod()}) do not
     * use this method.
     * <p>
     * The default implementation returns an empty map, so the handler does not
     * affect {@code equals()} and {@code hashCode()}.
     *
     * @return an immutable map from names to values, values may be
     *         {@code null}; never {@code null} itself
     */
    public Map<String, Object> fieldValuesForEquals() {
        return Map.of();
    }

    /**
     * Provides the data of this handler that is part of the bean's
     * {@code toString()}. The entries are appended after the bean fields, in
     * the iteration order of the map, formatted by the
     * {@link org.apache.commons.lang3.builder.ToStringStyle} of the factory. For
     * a predictable order with more than one entry use a map with a defined
     * order, for example an unmodifiable {@link java.util.LinkedHashMap}.
     * <p>
     * The default implementation returns an empty map, so the handler does not
     * affect {@code toString()}.
     *
     * @return an immutable map from names to values, values may be
     *         {@code null}; never {@code null} itself
     */
    public Map<String, Object> fieldValuesForToString() {
        return Map.of();
    }
}
