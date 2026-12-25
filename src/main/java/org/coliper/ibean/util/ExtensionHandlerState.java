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

package org.coliper.ibean.util;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.coliper.ibean.extension.custom.ExtensionHandler;
import org.coliper.ibean.extension.custom.StatefulExtensionHandler;

/**
 * Includes the data of {@link StatefulExtensionHandler}s, provided by
 * {@link StatefulExtensionHandler#fieldValuesForEquals()} and
 * {@link StatefulExtensionHandler#fieldValuesForToString()}, in
 * {@code equals()}, {@code hashCode()} and {@code toString()} of beans. Used
 * internally by both factories, so that they behave the same.
 * <p>
 * The methods get the handlers of a bean in the order of their registration.
 * Stateless handlers in these lists are ignored.
 *
 * @author alex@coliper.org
 */
public final class ExtensionHandlerState {

    private ExtensionHandlerState() {
    }

    private static List<StatefulExtensionHandler> statefulHandlers(
            List<? extends ExtensionHandler> handlers) {
        final List<StatefulExtensionHandler> list = new ArrayList<>(handlers.size());
        for (ExtensionHandler handler : handlers) {
            if (handler instanceof StatefulExtensionHandler) {
                list.add((StatefulExtensionHandler) handler);
            }
        }
        return list;
    }

    private static Map<String, Object> valuesForEquals(StatefulExtensionHandler handler) {
        return requireNonNull(handler.fieldValuesForEquals(),
                () -> handler.getClass().getName() + ".fieldValuesForEquals() returned null");
    }

    private static Map<String, Object> valuesForToString(StatefulExtensionHandler handler) {
        return requireNonNull(handler.fieldValuesForToString(),
                () -> handler.getClass().getName() + ".fieldValuesForToString() returned null");
    }

    /**
     * Compares the {@link StatefulExtensionHandler#fieldValuesForEquals()} of
     * the stateful handlers of two beans, handler by handler.
     *
     * @param handlers
     *            the handlers of one bean
     * @param otherHandlers
     *            the handlers of the other bean
     * @return {@code true} if both beans have stateful handlers of the same
     *         types in the same order and their maps are equal
     */
    public static boolean valuesForEqualsAreEqual(List<? extends ExtensionHandler> handlers,
            List<? extends ExtensionHandler> otherHandlers) {
        final List<StatefulExtensionHandler> stateful = statefulHandlers(handlers);
        final List<StatefulExtensionHandler> otherStateful = statefulHandlers(otherHandlers);
        if (stateful.size() != otherStateful.size()) {
            return false;
        }
        for (int i = 0; i < stateful.size(); i++) {
            final StatefulExtensionHandler handler = stateful.get(i);
            final StatefulExtensionHandler otherHandler = otherStateful.get(i);
            if (handler.getClass() != otherHandler.getClass()) {
                return false;
            }
            if (!Objects.equals(valuesForEquals(handler), valuesForEquals(otherHandler))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Combines the hash code of the bean fields with the hash codes of the
     * {@link StatefulExtensionHandler#fieldValuesForEquals()} of the stateful
     * handlers. Empty maps do not change the hash code.
     *
     * @param fieldsHashCode
     *            the hash code calculated from the bean fields
     * @param handlers
     *            the handlers of the bean
     * @return the hash code of the bean
     */
    public static int hashCode(int fieldsHashCode, List<? extends ExtensionHandler> handlers) {
        int hashCode = fieldsHashCode;
        for (ExtensionHandler handler : handlers) {
            if (handler instanceof StatefulExtensionHandler) {
                final Map<String, Object> values =
                        valuesForEquals((StatefulExtensionHandler) handler);
                if (!values.isEmpty()) {
                    hashCode = 31 * hashCode + values.hashCode();
                }
            }
        }
        return hashCode;
    }

    /**
     * Appends the {@link StatefulExtensionHandler#fieldValuesForToString()} of
     * the stateful handlers to a {@link ToStringBuilder} that already contains
     * the bean fields.
     *
     * @param builder
     *            the builder of the bean's {@code toString()}
     * @param handlers
     *            the handlers of the bean
     */
    public static void appendToString(ToStringBuilder builder,
            List<? extends ExtensionHandler> handlers) {
        for (ExtensionHandler handler : handlers) {
            if (handler instanceof StatefulExtensionHandler) {
                for (Entry<String, Object> entry : valuesForToString(
                        (StatefulExtensionHandler) handler).entrySet()) {
                    builder.append(entry.getKey(), entry.getValue());
                }
            }
        }
    }
}
