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

package org.coliper.ibean.proxy;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.extension.ModificationAware;
import org.coliper.ibean.extension.NullSafe;
import org.coliper.ibean.proxy.ProxyIBeanFactory.Builder;
import org.coliper.ibean.proxy.handler.NullSafeHandler;
import org.coliper.ibean.proxy.handler.StatefulExtensionHandler;
import org.coliper.ibean.proxy.handler.StatelessExtensionHandler;

/**
 * Implements the behavior of an extension interface in beans created by
 * {@link ProxyIBeanFactory}. Each extension interface has its own handler, for
 * example the built-in extension interface {@link NullSafe} is implemented by
 * {@link NullSafeHandler}. Handlers are only relevant for implementing custom
 * extension interfaces, which are currently only supported by
 * {@link ProxyIBeanFactory}.
 * <p>
 * A custom extension interface needs
 * <ol>
 * <li>the extension interface itself, which may be a marker interface without
 * methods or declare methods that the beans get,</li>
 * <li>an implementation of {@code ExtensionHandler}, usually as subclass of
 * {@link StatelessExtensionHandler} or {@link StatefulExtensionHandler},
 * and</li>
 * <li>the registration of both as {@link ExtensionSupport} in the factory with
 * {@link Builder#withInterfaceSupport(ExtensionSupport)}.</li>
 * </ol>
 * The following example trims all strings passed to setters of beans that
 * extend marker interface {@code Trimmed}:
 *
 * <pre>
 * <code>
 * public interface Trimmed {
 * }
 *
 * public class TrimmedHandler extends StatelessExtensionHandler {
 *     &#64;Override
 *     public Object interceptSetterCall(IBeanContext&lt;?&gt; context, IBeanFieldMetaInfo fieldMeta,
 *             Object newValue, Object proxyInstance) {
 *         return newValue instanceof String ? ((String) newValue).trim() : newValue;
 *     }
 * }
 *
 * IBeanFactory factory = ProxyIBeanFactory.builder()
 *         .withDefaultInterfaceSupport()
 *         .withInterfaceSupport(new ExtensionSupport(Trimmed.class, TrimmedHandler.class, false))
 *         .build();
 * </code>
 * </pre>
 *
 * A handler can
 * <ul>
 * <li>implement the methods of its extension interface with
 * {@link #handleExtendedInterfaceCall(IBeanContext, IBeanFieldAccess, Object, Method, Object[])},
 * the only method without default implementation,</li>
 * <li>intercept getter calls with
 * {@link #interceptGetterCall(IBeanContext, IBeanFieldMetaInfo, IBeanFieldAccess, Object, Object)}
 * and</li>
 * <li>intercept setter calls with
 * {@link #interceptSetterCall(IBeanContext, IBeanFieldMetaInfo, Object, Object)}.</li>
 * </ul>
 * <h2>Stateful and stateless handlers</h2>
 *
 * A stateless handler has a single instance that serves all beans of a
 * factory. A stateful handler has an instance per bean, so it can store data
 * for the bean. For example {@link ModificationAware} needs a stateful handler
 * to store the modification flag of each bean, whereas {@link NullSafe} gets
 * along with a stateless one. Whether a handler is stateful is set in its
 * {@link ExtensionSupport}.
 * <p>
 * The factory creates handler instances itself. Therefore handler classes need
 * to be public and have a public constructor without parameters.
 *
 * @see <a href="{@docRoot}/org/coliper/ibean/extension/package-summary.html">
 *      org.coliper.ibean.extension (built in extension interfaces)</a>
 * @see <a href=
 *      "{@docRoot}/org/coliper/ibean/proxy/handler/package-summary.html">
 *      org.coliper.ibean.proxy.handler (built in handlers)</a>
 * @author alex@coliper.org
 *
 */
public interface ExtensionHandler {
    /**
     * Handles all calls to methods of the related extension interface. This
     * is the only method without default implementation.
     * <p>
     * The call is very similar to
     * {@link InvocationHandler#invoke(Object, Method, Object[])}, extended by
     * some bean related information. The last three parameters
     * ({@code proxyInstance}, {@code method} and {@code params}) are passed
     * through from the {@link InvocationHandler} of the bean, so the same rules
     * apply, for example in terms of thrown exceptions or return types.
     * <p>
     * Field values of the bean can be read and changed with parameter
     * {@code bean}. The return value or exception of this method becomes the
     * return value or exception of the extension method call.
     *
     * @param context
     *            provides meta information about the bean
     * @param bean
     *            allows this method to read or change field values of the IBean
     * @param proxyInstance
     *            the IBean instance object (see
     *            {@link InvocationHandler#invoke(Object, Method, Object[])} for
     *            more details)
     * @param method
     *            the {@link Method} of the extension interface that was called
     *            on the IBean (see
     *            {@link InvocationHandler#invoke(Object, Method, Object[])} for
     *            more details)
     * @param params
     *            the parameters passed to the extension method call (see
     *            {@link InvocationHandler#invoke(Object, Method, Object[])} for
     *            more details)
     * @return an object that matches to the return type of the extension
     *         method; return <code>null</code> if the return type is
     *         <code>void</code>. (see
     *         {@link InvocationHandler#invoke(Object, Method, Object[])} for
     *         more details)
     * @throws Throwable
     *             can be any {@link Error}, {@link RuntimeException} or checked
     *             exception that is defined in the signature of the extension
     *             method. (see
     *             {@link InvocationHandler#invoke(Object, Method, Object[])}
     *             for more details)
     */
    Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
            Object proxyInstance, Method method, Object[] params) throws Throwable;

    /**
     * Hook called with every getter call of a bean. The handler can look at
     * the return value, replace it or throw an exception.
     * <p>
     * If several handlers are registered for a bean type, they are called in
     * the order in which they were registered with
     * {@link Builder#withInterfaceSupport(ExtensionSupport)}.
     * <p>
     * The default implementation just returns {@code returnValue}.
     *
     * @param context
     *            provides meta information about the bean
     * @param fieldMeta
     *            provides meta information about the field related to the
     *            getter
     * @param bean
     *            allows to read or change field values of the bean
     * @param returnValue
     *            the current return value of the getter. This is not
     *            necessarily the field value, as the value might have already
     *            been changed by other handlers. Getters returning
     *            {@code Optional} are called with the unwrapped field value.
     * @param proxyInstance
     *            the bean itself
     * @return the value to be returned from the getter call; return
     *         {@code returnValue} to leave it unchanged
     */
    default Object interceptGetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
            IBeanFieldAccess bean, Object returnValue, Object proxyInstance) {
        return returnValue;
    }

    /**
     * Hook called with every setter call of a bean, before the field is set.
     * The handler can look at the new value, replace it or throw an exception
     * to reject it.
     * <p>
     * If several handlers are registered for a bean type, they are called in
     * the order in which they were registered with
     * {@link Builder#withInterfaceSupport(ExtensionSupport)}.
     * <p>
     * The default implementation just returns {@code newValue}.
     *
     * @param context
     *            provides meta information about the bean
     * @param fieldMeta
     *            provides meta information about the field related to the
     *            setter
     * @param newValue
     *            the current new value of the field. This is not necessarily
     *            the value passed to the setter, as the value might have
     *            already been changed by other handlers
     * @param proxyInstance
     *            the bean itself
     * @return the value the field is set to; return {@code newValue} to leave
     *         it unchanged
     */
    default Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
            Object newValue, Object proxyInstance) {
        return newValue;
    }

    /**
     * Called after a new bean and its handlers were created. Mainly useful for
     * stateful handlers, which get a new instance for each bean and can, for
     * example, keep a reference to the bean here. Stateless handlers are
     * called as well, with each new bean.
     * <p>
     * The default implementation does nothing.
     *
     * @param proxyInstance
     *            the new bean
     * @param metaInfo
     *            meta information about the bean
     * @param factory
     *            the factory that created the bean
     */
    default void onInitStateful(Object proxyInstance, IBeanTypeMetaInfo<?> metaInfo,
            IBeanFactory factory) {
    }
}
