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

package org.coliper.ibean.codegen;

import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.extension.custom.ExtensionHandler;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;

/**
 * Custom extension setup of one bean type in one {@link CodegenIBeanFactory}:
 * the {@link ExtensionSupport}s that apply to the bean type in registration
 * order, their shared stateless handlers and the extension interface methods
 * the generated class implements. The index of a method in
 * {@link #methods()} is the index the generated code passes to
 * {@link CustomExtensionDispatcher#handleExtensionMethodCall(int, Object[])}.
 *
 * @author alex@coliper.org
 */
final class CustomExtensionTypeSetup {

    /**
     * Creates the setup for a bean type.
     *
     * @param context
     *            the context of the bean type
     * @param registeredSupports
     *            all custom extensions registered in the factory, in
     *            registration order
     * @param statelessHandlers
     *            the shared handler instances of the stateless extensions
     * @return the setup or {@code null} if no custom extension applies to the
     *         bean type
     */
    static CustomExtensionTypeSetup createIfApplicable(IBeanContext<?> context,
            List<ExtensionSupport> registeredSupports,
            Map<ExtensionSupport, ExtensionHandler> statelessHandlers) {
        final Class<?> beanType = context.metaInfo().beanType();
        final List<ExtensionSupport> supports = new ArrayList<>();
        for (ExtensionSupport support : registeredSupports) {
            if (isApplicable(support, beanType)) {
                supports.add(support);
            }
        }
        if (supports.isEmpty()) {
            return null;
        }
        return new CustomExtensionTypeSetup(context, supports, statelessHandlers);
    }

    private static boolean isApplicable(ExtensionSupport support, Class<?> beanType) {
        for (Class<?> intf : support.supportedInterfaceAndSuperInterfaces()) {
            if (intf.isAssignableFrom(beanType)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isObjectMethod(Method method) {
        try {
            Object.class.getMethod(method.getName(), method.getParameterTypes());
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private static boolean isImplementableMethod(Method method) {
        final int modifiers = method.getModifiers();
        return !Modifier.isStatic(modifiers) && !Modifier.isPrivate(modifiers)
                && !method.isSynthetic() && !isObjectMethod(method);
    }

    static ExtensionHandler newHandler(ExtensionSupport support) {
        try {
            return support.handlerType().getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            // unexpected as this was checked when creating the support
            throw new IllegalStateException(
                    "cannot create handler " + support.handlerType().getName(), e);
        }
    }

    private final IBeanContext<?> context;
    private final ExtensionSupport[] supports;
    // shared handler per support, null for stateful handlers
    private final ExtensionHandler[] sharedHandlers;
    private final Method[] methods;
    // index into supports per method
    private final int[] methodSupportIndexes;

    private CustomExtensionTypeSetup(IBeanContext<?> context, List<ExtensionSupport> supports,
            Map<ExtensionSupport, ExtensionHandler> statelessHandlers) {
        this.context = requireNonNull(context, "context");
        this.supports = supports.toArray(new ExtensionSupport[supports.size()]);
        this.sharedHandlers = new ExtensionHandler[this.supports.length];
        for (int i = 0; i < this.supports.length; i++) {
            if (!this.supports[i].handlerStateful()) {
                this.sharedHandlers[i] =
                        requireNonNull(statelessHandlers.get(this.supports[i]), "handler");
            }
        }

        final Class<?> beanType = context.metaInfo().beanType();
        final List<Method> methodList = new ArrayList<>();
        final List<Integer> indexList = new ArrayList<>();
        final Set<String> signatures = new HashSet<>();
        for (int i = 0; i < this.supports.length; i++) {
            for (Class<?> intf : this.supports[i].supportedInterfaceAndSuperInterfaces()) {
                if (!intf.isAssignableFrom(beanType)) {
                    continue;
                }
                for (Method method : intf.getDeclaredMethods()) {
                    final String signature =
                            method.getName() + Arrays.toString(method.getParameterTypes());
                    if (isImplementableMethod(method) && signatures.add(signature)) {
                        methodList.add(method);
                        indexList.add(i);
                    }
                }
            }
        }
        this.methods = methodList.toArray(new Method[methodList.size()]);
        this.methodSupportIndexes = indexList.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Creates the handlers and the dispatcher of a new bean, sets the
     * dispatcher in the bean and calls
     * {@link ExtensionHandler#onInitStateful(Object, IBeanTypeMetaInfo, org.coliper.ibean.IBeanFactory)}
     * of all handlers.
     *
     * @param bean
     *            the new bean
     */
    void initialize(CustomExtensionBean bean) {
        final ExtensionHandler[] handlers = new ExtensionHandler[this.supports.length];
        for (int i = 0; i < handlers.length; i++) {
            handlers[i] = this.sharedHandlers[i] != null ? this.sharedHandlers[i]
                    : newHandler(this.supports[i]);
        }
        bean.$_setCustomExtensionDispatcher(new CustomExtensionDispatcher(this, bean, handlers));
        for (ExtensionHandler handler : handlers) {
            handler.onInitStateful(bean, this.context.metaInfo(), this.context.beanFactory());
        }
    }

    IBeanContext<?> context() {
        return this.context;
    }

    /**
     * Provides the extension interface methods that the generated bean class
     * implements by calling
     * {@link CustomExtensionDispatcher#handleExtensionMethodCall(int, Object[])}
     * with the index of the method in this list.
     *
     * @return the methods, may be empty
     */
    List<Method> methods() {
        return List.of(this.methods);
    }

    Method method(int index) {
        return this.methods[index];
    }

    int supportIndexOfMethod(int methodIndex) {
        return this.methodSupportIndexes[methodIndex];
    }
}
