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

import static java.util.Objects.requireNonNull;

import org.apache.commons.lang3.builder.ToStringStyle;
import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanTypeMetaInfo;

/**
 * Information about the bean type and factory of a bean, provided to
 * {@link ExtensionHandler}s with every call, for example in
 * {@link ExtensionHandler#handleExtendedInterfaceCall(IBeanContext, IBeanFieldAccess, Object, java.lang.reflect.Method, Object[])}.
 * There is one context per bean type and factory.
 *
 * @param <T>
 *            the bean interface type
 *
 * @author alex@coliper.org
 */
public class IBeanContext<T> {
    private final IBeanFactory beanFactory;
    private final IBeanTypeMetaInfo<T> metaInfo;
    private final ToStringStyle toStringStyle;
    private final BeanStyle beanStyle;

    /**
     * Creates a new context. Contexts are created by the bean factories, not
     * by applications or handlers.
     *
     * @param beanFactory
     *            the factory that creates the beans
     * @param metaInfo
     *            meta information about the bean type
     * @param toStringStyle
     *            the style used in {@link Object#toString()} of the beans
     * @param beanStyle
     *            the bean style of the bean type
     */
    public IBeanContext(IBeanFactory beanFactory, IBeanTypeMetaInfo<T> metaInfo,
            ToStringStyle toStringStyle, BeanStyle beanStyle) {
        this.beanFactory = requireNonNull(beanFactory, "beanFactory");
        this.metaInfo = requireNonNull(metaInfo, "metaInfo");
        this.toStringStyle = requireNonNull(toStringStyle, "toStringStyle");
        this.beanStyle = requireNonNull(beanStyle, "beanStyle");
    }

    /**
     * Provides the factory that created the IBean. Especially useful if the
     * {@link ExtensionHandler} itself needs to create other IBeans.
     *
     * @return the factory which is handling the method call this context
     *         relates to
     */
    public IBeanFactory beanFactory() {
        return this.beanFactory;
    }

    /**
     * Provides the meta information about the IBean.
     * 
     * @return meta information about bean type {@code T}
     */
    public IBeanTypeMetaInfo<T> metaInfo() {
        return metaInfo;
    }

    /**
     * Provides the style used in IBean's {@link Object#toString()} method.
     * 
     * @return the {@code ToStringStyle}
     */
    public ToStringStyle toStringStyle() {
        return toStringStyle;
    }

    /**
     * Provides the {@link BeanStyle} of the IBean.
     * 
     * @return the bean style this bean complies to
     */
    public BeanStyle beanStyle() {
        return beanStyle;
    }

}
