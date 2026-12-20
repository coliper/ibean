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

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.Objects.requireNonNull;

import java.util.List;

import org.coliper.ibean.proxy.ProxyIBeanFactory.Builder;
import org.coliper.ibean.util.ReflectionUtil;

/**
 * Bundles an extension interface with the {@link ExtensionHandler} that
 * implements it, for registration in a {@link ProxyIBeanFactory} with
 * {@link Builder#withInterfaceSupport(ExtensionSupport)}:
 *
 * <pre>
 * <code>
 * new ExtensionSupport(Trimmed.class, TrimmedHandler.class, false)
 * </code>
 * </pre>
 *
 * See {@link ExtensionHandler} for the complete example and the extension
 * concept in general. Instances are immutable.
 *
 * @author alex@coliper.org
 */
public class ExtensionSupport {

    private static void validateHandlerType(Class<? extends ExtensionHandler> handlerType) {
        try {
            handlerType.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("class " + handlerType + "is not a valid handler "
                    + "type as it does not contain a public default constructor");
        }
    }

    private final Class<?> supportedInterface;
    private final Class<? extends ExtensionHandler> handlerType;
    private final boolean handlerStateful;

    /**
     * Creates a new immutable {@link ExtensionSupport}.
     *
     * @param supportedInterface
     *            the extension interface. Its super interfaces are supported
     *            as well, see {@link #supportedInterfaceAndSuperInterfaces()}.
     * @param handlerType
     *            the {@link ExtensionHandler} implementing the extension
     *            interface; must be public and have a public constructor
     *            without parameters
     * @param handlerStateful
     *            {@code true} if each bean gets its own handler instance (see
     *            {@link org.coliper.ibean.proxy.handler.StatefulExtensionHandler}),
     *            {@code false} if one handler instance serves all beans (see
     *            {@link org.coliper.ibean.proxy.handler.StatelessExtensionHandler})
     * @throws IllegalArgumentException
     *             if {@code supportedInterface} is not an interface or if
     *             {@code handlerType} cannot be instantiated
     */
    public ExtensionSupport(Class<?> supportedInterface,
            Class<? extends ExtensionHandler> handlerType, boolean handlerStateful) {
        requireNonNull(supportedInterface, "supportedInterface");
        requireNonNull(handlerType, "handlerType");
        checkArgument(supportedInterface.isInterface(), "supportedInterface %s is not an interface",
                supportedInterface);
        validateHandlerType(handlerType);
        this.supportedInterface = supportedInterface;
        this.handlerType = handlerType;
        this.handlerStateful = handlerStateful;
    }

    /**
     * Provides the interface that is covered by the corresponding handler.
     * 
     * @return the extension interface type
     */
    public Class<?> supportedInterface() {
        return this.supportedInterface;
    }

    /**
     * Provides the {@link ExtensionHandler} implementation responsible for the
     * supported interface.
     * 
     * @return the {@code ExtensionHandler} implementation
     */
    public Class<? extends ExtensionHandler> handlerType() {
        return handlerType;
    }

    /**
     * Returns <code>true</code> if the handler is stateful and needs to have an
     * individual instance per IBean object.
     * 
     * @return <code>false</code> if a single handler instance can handle all
     *         bean objects
     */
    public boolean handlerStateful() {
        return handlerStateful;
    }

    /**
     * Returns the {@link #supportedInterface()} together with all its super
     * interfaces. For example the support of
     * {@link org.coliper.ibean.extension.TempFreezable} also covers
     * {@link org.coliper.ibean.extension.Freezable}.
     *
     * @return a list of interface types, never empty
     */
    public List<Class<?>> supportedInterfaceAndSuperInterfaces() {
        return ReflectionUtil.getSuperTypesInclRoot(this.supportedInterface);
    }

}
