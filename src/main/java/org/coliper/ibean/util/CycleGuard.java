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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.UUID;

import org.apache.commons.lang3.ClassUtils;

/**
 * Lightweight, allocation-free recursion cycle detection for the {@link Object}
 * methods {@code equals()}, {@code hashCode()} and {@code toString()} of
 * beans. Used internally by the framework.
 * <p>
 * Beans may reference each other, directly or indirectly via collections, and
 * thereby form cycles. Without protection, these methods would recurse
 * endlessly on such object graphs and end in a {@link StackOverflowError}.
 * {@link CycleGuard} keeps track of the bean instances whose methods are
 * currently executing on the current thread, so
 * that a re-entrant call on the same instance can be detected and answered with
 * a fallback value instead.
 * <p>
 * Usage pattern (as used in generated IBean code):
 *
 * <pre>
 * public int hashCode() {
 *     if (!CycleGuard.enter(this, CycleGuard.HASH_CODE)) {
 *         return CycleGuard.HASH_CODE_IF_CYCLE;
 *     }
 *     try {
 *         return ...; // regular hash code calculation
 *     } finally {
 *         CycleGuard.exit();
 *     }
 * }
 * </pre>
 *
 * {@link #exit()} must be called exactly once for each call of
 * {@link #enter(Object, int)} that returned {@code true}, and never after a call
 * that returned {@code false}.
 * <p>
 * Memory footprint: each thread that ever enters the guard holds a single small
 * {@code Object[]} that is used as a stack of (instance, operation) pairs.
 * Lookups are done by a linear identity scan, which for typical bean nesting
 * depths is faster than a hash based lookup and creates no garbage. Slots are
 * cleared on {@link #exit()}, so no bean is kept reachable after the outermost
 * call returned. The thread local value is a plain JDK array, so it does not
 * pin the IBean class loader in pooled threads (for example in application
 * servers). If the stack ever grew beyond {@value #RETAINED_CAPACITY} slots
 * because of a deep object graph, it is released once it is empty again.
 *
 * @author alex@coliper.org
 */
public final class CycleGuard {

    /**
     * Operation tag for {@link Object#equals(Object)}.
     */
    public static final int EQUALS = 1;

    /**
     * Operation tag for {@link Object#hashCode()}.
     */
    public static final int HASH_CODE = 2;

    /**
     * Operation tag for {@link Object#toString()}.
     */
    public static final int TO_STRING = 3;

    /**
     * Hash code to return for a bean whose {@code hashCode()} is called again
     * while its hash code is already being computed.
     */
    public static final int HASH_CODE_IF_CYCLE = 1;

    /**
     * Value to return for a bean whose {@code equals()} is called again while
     * an equality check of the same bean is already running.
     */
    public static final boolean EQUALS_IF_CYCLE = false;

    // Slots used per stack frame: instance followed by operation tag.
    private static final int FRAME_SIZE = 2;
    private static final int INITIAL_CAPACITY = 8 * FRAME_SIZE;
    private static final int RETAINED_CAPACITY = 64 * FRAME_SIZE;

    // Operation tags boxed once, so that the stack never needs to allocate
    // boxed integers.
    private static final Object[] OPERATION_TAGS =
            { null, Integer.valueOf(EQUALS), Integer.valueOf(HASH_CODE), Integer.valueOf(TO_STRING) };

    // Deliberately a plain ThreadLocal without initializer and with a JDK type
    // as value, so no IBean class is referenced from the threads' maps.
    private static final ThreadLocal<Object[]> STACK = new ThreadLocal<>();

    private CycleGuard() {
        // static utility, no instances
    }

    /**
     * Registers the start of an operation on the given instance for the current
     * thread, unless the same operation is already running on the same
     * instance.
     *
     * @param instance
     *            the bean the operation is executed on; must not be
     *            {@code null}
     * @param operation
     *            one of {@link #EQUALS}, {@link #HASH_CODE} or
     *            {@link #TO_STRING}
     * @return {@code true} if the operation may proceed, in which case
     *         {@link #exit()} must be called when it is finished;
     *         {@code false} if a cycle was detected, in which case the caller
     *         must return its fallback value and must not call {@link #exit()}
     */
    public static boolean enter(Object instance, int operation) {
        final Object tag = OPERATION_TAGS[operation];
        Object[] stack = STACK.get();
        if (stack == null) {
            stack = new Object[INITIAL_CAPACITY];
            STACK.set(stack);
        }
        int index = 0;
        while (index < stack.length && stack[index] != null) {
            if (stack[index] == instance && stack[index + 1] == tag) {
                return false;
            }
            index += FRAME_SIZE;
        }
        if (index == stack.length) {
            stack = Arrays.copyOf(stack, stack.length * 2);
            STACK.set(stack);
        }
        stack[index] = instance;
        stack[index + 1] = tag;
        return true;
    }

    /**
     * Removes the most recent operation registered by a successful
     * {@link #enter(Object, int)} call of the current thread.
     *
     * @throws IllegalStateException
     *             if there is no registered operation
     */
    public static void exit() {
        final Object[] stack = STACK.get();
        if (stack == null || stack[0] == null) {
            throw new IllegalStateException("CycleGuard.exit() without matching enter()");
        }
        int top = 0;
        while (top + FRAME_SIZE < stack.length && stack[top + FRAME_SIZE] != null) {
            top += FRAME_SIZE;
        }
        stack[top] = null;
        stack[top + 1] = null;
        if (top == 0 && stack.length > RETAINED_CAPACITY) {
            STACK.remove();
        }
    }

    /**
     * Tells if values of the given type can never take part in a reference
     * cycle, because they cannot (directly or indirectly) reference other
     * beans. Beans whose fields are all of such types do not need cycle
     * protection.
     * <p>
     * The check is conservative: it returns {@code true} only for primitives,
     * primitive wrappers, {@link String}, enums, {@link BigDecimal},
     * {@link BigInteger}, {@link UUID}, types of package {@code java.time} and
     * arrays of primitives.
     *
     * @param type
     *            the declared type of a bean field
     * @return {@code true} if values of this type cannot be part of a cycle
     */
    public static boolean isAcyclicType(Class<?> type) {
        if (type.isArray()) {
            return type.getComponentType().isPrimitive();
        }
        return type.isPrimitive() || ClassUtils.isPrimitiveWrapper(type) || type == String.class
                || type.isEnum() || type == BigDecimal.class || type == BigInteger.class
                || type == UUID.class || "java.time".equals(type.getPackageName());
    }
}
