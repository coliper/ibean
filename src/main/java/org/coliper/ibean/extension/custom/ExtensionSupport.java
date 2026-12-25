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

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.Objects.requireNonNull;

import java.util.List;

import org.coliper.ibean.util.ReflectionUtil;

/**
 * Bundles an extension interface with the {@link ExtensionHandler} that
 * implements it, for registration in a factory with
 * {@link org.coliper.ibean.codegen.CodegenIBeanFactory.Builder#withInterfaceSupport(ExtensionSupport)}
 * or
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory.Builder#withInterfaceSupport(ExtensionSupport)}:
 *
 * <pre>
 * <code>
 * new ExtensionSupport(Trimmed.class, TrimmedHandler.class)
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
            throw new IllegalArgumentException("class " + handlerType + " is not a valid handler "
                    + "type as it does not contain a public default constructor");
        }
    }

    private final Class<?> supportedInterface;
    private final Class<? extends ExtensionHandler> handlerType;

    /**
     * Creates a new immutable {@link ExtensionSupport}.
     *
     * @param supportedInterface
     *            the extension interface. Its super interfaces are supported
     *            as well, see {@link #supportedInterfaceAndSuperInterfaces()}.
     * @param handlerType
     *            the handler implementing the extension interface, a subclass
     *            of {@link StatefulExtensionHandler} or
     *            {@link StatelessExtensionHandler}; must be public and have a
     *            public constructor without parameters
     * @throws IllegalArgumentException
     *             if {@code supportedInterface} is not an interface or if
     *             {@code handlerType} cannot be instantiated
     */
    public ExtensionSupport(Class<?> supportedInterface,
            Class<? extends ExtensionHandler> handlerType) {
        requireNonNull(supportedInterface, "supportedInterface");
        requireNonNull(handlerType, "handlerType");
        checkArgument(supportedInterface.isInterface(), "supportedInterface %s is not an interface",
                supportedInterface);
        validateHandlerType(handlerType);
        this.supportedInterface = supportedInterface;
        this.handlerType = handlerType;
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
     * Tells if the handler is stateful, which means that each bean gets its
     * own handler instance. This is the case for subclasses of
     * {@link StatefulExtensionHandler}, whereas one instance of a
     * {@link StatelessExtensionHandler} serves all beans of a factory.
     *
     * @return {@code true} if {@link #handlerType()} is a
     *         {@link StatefulExtensionHandler}
     */
    public boolean handlerStateful() {
        return StatefulExtensionHandler.class.isAssignableFrom(this.handlerType);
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
