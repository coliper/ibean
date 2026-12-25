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

import org.coliper.ibean.IBeanFieldMetaInfo;

/**
 * Base class for {@link ExtensionHandler}s that store data per bean, like the
 * modification flag of {@link org.coliper.ibean.extension.ModificationAware}.
 * Each bean gets its own handler instance. Such handlers need to be registered
 * with {@code handlerStateful} set to {@code true} in their
 * {@link ExtensionSupport}.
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
 * See {@link org.coliper.ibean.proxy.handler.FreezableHandler} for an example.
 *
 * @author alex@coliper.org
 */
public abstract class StatefulExtensionHandler implements ExtensionHandler {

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

}
