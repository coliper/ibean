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

package org.coliper.ibean;

/**
 * Thrown when a type is used as bean interface that does not follow the rules
 * described in {@link IBeanFactory}. For example if the type is not an
 * interface, if a setter or wither has no matching getter, if a getter has
 * neither a setter nor a wither or if a method is no wither and does not comply
 * with the {@link BeanStyle} of the factory. The message names the type and the
 * reason.
 *
 * @see IBeanMetaInfoParser#parse(Class, BeanStyle, java.util.List)
 * @see IBeanFactory#create(Class)
 * @author alex@coliper.org
 */
public class InvalidIBeanTypeException extends RuntimeException {
    private static final long serialVersionUID = 8825285745860015228L;

    /**
     * Creates a new {@code InvalidIBeanTypeException}.
     * 
     * @param beanType
     *            the class that does not match the bean type criteria
     * @param message
     *            a description why the bean type does not match
     */
    public InvalidIBeanTypeException(Class<?> beanType, String message) {
        super("invalid type " + beanType + ": " + message);
    }

}
