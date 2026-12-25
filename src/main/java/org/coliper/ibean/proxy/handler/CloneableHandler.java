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

package org.coliper.ibean.proxy.handler;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.UnaryOperator;

import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.extension.CloneableBean;
import org.coliper.ibean.extension.custom.ExtensionHandler;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.extension.custom.IBeanFieldAccess;
import org.coliper.ibean.extension.custom.StatelessExtensionHandler;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.coliper.ibean.util.DeepCloner;
import org.coliper.ibean.util.ReflectionUtil;

/**
 * {@link ExtensionHandler} implementation for bean extension interface
 * {@link CloneableBean}.
 * 
 * @author alex@coliper.org
 */
public class CloneableHandler extends StatelessExtensionHandler {

    /**
     * {@link ExtensionSupport} related to this handler supposed to be used when
     * configuring extension handlers in {@link IBeanFactory}s, for example in
     * {@link ProxyIBeanFactory.Builder#withInterfaceSupport(ExtensionSupport)}.
     */
    public static final ExtensionSupport SUPPORT = new ExtensionSupport(CloneableBean.class,
            CloneableHandler.class, false/* stateful */);

    private final static Method CLONE_METHOD =
            ReflectionUtil.lookupInterfaceMethod(CloneableBean.class, s -> s.clone());
    private final static Method DEEP_CLONE_METHOD =
            ReflectionUtil.lookupInterfaceMethod(CloneableBean.class, s -> s.deepClone());

    /*
     * Field values are copied directly between the bean value stores of origin
     * and clone, bypassing getters and setters. So no extension handler logic
     * is triggered (for example ModificationAware would otherwise mark all
     * fields of the clone as modified), and the clone keeps the initial
     * extension state of a newly created bean.
     */
    private static void copyFields(IBeanTypeMetaInfo<?> meta, IBeanFieldAccess source,
            Object targetProxy, UnaryOperator<Object> fieldOperator) {
        final IBeanFieldAccess target = (IBeanFieldAccess) Proxy.getInvocationHandler(targetProxy);
        for (IBeanFieldMetaInfo fieldMeta : meta.fieldMetaInfos()) {
            Object val = source.getFieldValue(fieldMeta);
            if (fieldOperator != null) {
                val = fieldOperator.apply(val);
            }
            target.setFieldValue(fieldMeta, val);
        }
    }

    /*
     * (non-Javadoc)
     * 
     * @see org.coliper.ibean.extension.custom.ExtensionHandler#
     * handleExtendedInterfaceCall(org.coliper.ibean.extension.custom.IBeanContext,
     * org.coliper.ibean.extension.custom.IBeanFieldAccess, java.lang.reflect.Method,
     * java.lang.Object[])
     */
    @Override
    public Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
            Object beanInstance, Method method, Object[] params) throws Throwable {
        if (CLONE_METHOD.equals(method)) {
            return this.handleCloneCall(context, bean);
        }
        if (DEEP_CLONE_METHOD.equals(method)) {
            return this.handleDeepCloneCall(context, bean, beanInstance);
        }
        throw new UnsupportedOperationException("unexpected call of " + method);
    }

    private Object handleCloneCall(IBeanContext<?> context, IBeanFieldAccess bean) {
        final Object clone = context.beanFactory().create(context.metaInfo().beanType());
        copyFields(context.metaInfo(), bean, clone, null /* no deep cloning */);
        return clone;
    }

    // See DeepCloner for the pattern used for cycle detection.
    private Object handleDeepCloneCall(IBeanContext<?> context, IBeanFieldAccess bean,
            Object beanInstance) {
        DeepCloner.enter();
        try {
            final Object existing = DeepCloner.existingClone(beanInstance);
            if (existing != null) {
                return existing;
            }
            final Object clone = context.beanFactory().create(context.metaInfo().beanType());
            DeepCloner.registerClone(beanInstance, clone);
            copyFields(context.metaInfo(), bean, clone, DeepCloner::deepClone);
            return clone;
        } finally {
            DeepCloner.exit();
        }
    }
}
