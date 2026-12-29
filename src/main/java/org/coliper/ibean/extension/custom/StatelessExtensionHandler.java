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

import java.lang.reflect.Method;

import org.coliper.ibean.IBeanFieldMetaInfo;

/**
 * Base class for {@link ExtensionHandler}s that do not store data per bean, like
 * the handler of {@link org.coliper.ibean.extension.NullSafe}. A single
 * instance serves all beans of a factory, so implementations must be thread
 * safe. As a stateless handler has no data of its own per bean, it does not
 * contribute to {@code equals()}, {@code hashCode()} and {@code toString()} of
 * the bean.
 * <p>
 * Subclasses override the methods they need:
 * {@link #handleExtendedInterfaceCall(IBeanContext, IBeanFieldAccess, Object, Method, Object[])}
 * if the extension interface has methods,
 * {@link #interceptGetterCall(IBeanContext, IBeanFieldMetaInfo, IBeanFieldAccess, Object, Object)}
 * and
 * {@link #interceptSetterCall(IBeanContext, IBeanFieldMetaInfo, Object, Object)}
 * to change the behavior of getters and setters. See {@link org.coliper.ibean.proxy.handler.NullSafeHandler}
 * for an example.
 *
 * @author alex@coliper.org
 */
public abstract non-sealed class StatelessExtensionHandler implements ExtensionHandler {

    /**
     * This default implementation always throws an
     * {@link UnsupportedOperationException}. It needs to be overridden if the
     * extension interface has methods.
     * 
     * @see ExtensionHandler#handleExtendedInterfaceCall(IBeanContext,
     *      IBeanFieldAccess, Object, Method, Object[])
     */
    @Override
    public Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
            Object beanInstance, Method method, Object[] params) throws Throwable {
        throw new UnsupportedOperationException("unexpected call of " + method);
    }

}
