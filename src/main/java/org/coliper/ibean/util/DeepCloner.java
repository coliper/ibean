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

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;

import org.apache.commons.lang3.ObjectUtils;
import org.coliper.ibean.extension.CloneableBean;

/**
 * Creates deep clones of bean field values following the rules documented in
 * {@link CloneableBean#deepClone()}:
 * <ul>
 * <li>{@link CloneableBean}s are recursively deep cloned.</li>
 * <li>{@link Collection}s that are {@link Cloneable} are cloned. If the clone
 * is modifiable (supports {@link Collection#clear()} and
 * {@link Collection#add(Object)}) its elements are replaced by their deep
 * clones.</li>
 * <li>Any other {@link Cloneable} (including arrays) is cloned via its
 * {@code clone()} method, without further deep cloning.</li>
 * <li>Any other value is returned as is.</li>
 * </ul>
 * <h2>Cycles and shared references</h2> During one deep cloning run, that is
 * one outermost {@link #deepClone(Object)} or {@link CloneableBean#deepClone()}
 * call, every cloned object is cloned exactly once. An object that is reached a
 * second time, via a reference cycle or because it is referenced from several
 * places, is replaced by its already created clone. So the cloned object graph
 * has the same structure as the original one, and cycles do not lead to
 * endless recursion. The bookkeeping exists only while a cloning run is in
 * progress and is released when the outermost call returns.
 * <h2>Implementing deepClone() of a bean</h2> Bean implementations take part in
 * the cycle detection with the following pattern (as used in generated and
 * proxy based beans):
 *
 * <pre>
 * public MyBean deepClone() {
 *     DeepCloner.enter();
 *     try {
 *         Object existing = DeepCloner.existingClone(this);
 *         if (existing != null) {
 *             return (MyBean) existing;
 *         }
 *         MyBeanImpl clone = new MyBeanImpl();
 *         DeepCloner.registerClone(this, clone); // before cloning any field!
 *         clone.field = (FieldType) DeepCloner.deepClone(this.field);
 *         return clone;
 *     } finally {
 *         DeepCloner.exit();
 *     }
 * }
 * </pre>
 *
 * @author alex@coliper.org
 */
public final class DeepCloner {

    // State of the cloning run of the current thread. Only present while a run
    // is in progress, so it does not pin any class loader in pooled threads.
    private static final ThreadLocal<CloningRun> CURRENT_RUN = new ThreadLocal<>();

    private static final class CloningRun {
        private final Map<Object, Object> clones = new IdentityHashMap<>();
        private int depth;
    }

    private DeepCloner() {
        // static utility, no instances
    }

    /**
     * Returns a deep clone of the given value as described in the class
     * documentation.
     *
     * @param value
     *            the value to clone, may be {@code null}
     * @return the clone, or {@code value} itself if it cannot be cloned, or
     *         {@code null} if {@code value} is {@code null}
     */
    public static Object deepClone(Object value) {
        if (value == null) {
            return null;
        }
        // CloneableBean must be checked before Cloneable, as CloneableBean
        // extends Cloneable and clone() of a bean is only a shallow copy.
        if (value instanceof CloneableBean) {
            // the bean takes care of the cycle detection itself
            return ((CloneableBean<?>) value).deepClone();
        }
        if (!(value instanceof Cloneable)) {
            return value;
        }
        enter();
        try {
            final Object existing = existingClone(value);
            if (existing != null) {
                return existing;
            }
            if (value instanceof Collection) {
                return cloneCollection((Collection<?>) value);
            }
            final Object clone = ObjectUtils.clone(value);
            registerClone(value, clone);
            return clone;
        } finally {
            exit();
        }
    }

    /**
     * Starts a cloning run, or joins the one already in progress on the
     * current thread. Every call must be followed by exactly one call of
     * {@link #exit()}, typically in a {@code finally} block.
     */
    public static void enter() {
        CloningRun run = CURRENT_RUN.get();
        if (run == null) {
            run = new CloningRun();
            CURRENT_RUN.set(run);
        }
        run.depth++;
    }

    /**
     * Counterpart of {@link #enter()}. Ends the cloning run when the outermost
     * {@link #enter()} call is matched.
     *
     * @throws IllegalStateException
     *             if there is no cloning run in progress
     */
    public static void exit() {
        final CloningRun run = CURRENT_RUN.get();
        if (run == null) {
            throw new IllegalStateException("DeepCloner.exit() without matching enter()");
        }
        run.depth--;
        if (run.depth == 0) {
            CURRENT_RUN.remove();
        }
    }

    /**
     * Returns the clone already created for the given object in the current
     * cloning run.
     *
     * @param original
     *            the object to be cloned
     * @return its clone, or {@code null} if it was not cloned yet in this run
     *         or if no run is in progress
     */
    public static Object existingClone(Object original) {
        final CloningRun run = CURRENT_RUN.get();
        return run == null ? null : run.clones.get(original);
    }

    /**
     * Registers a newly created clone in the current cloning run. Must be
     * called right after creating the clone and before cloning any of the
     * original's field values, so that references back to the original are
     * resolved to the clone.
     *
     * @param original
     *            the object that was cloned
     * @param clone
     *            its clone
     * @throws IllegalStateException
     *             if there is no cloning run in progress
     */
    public static void registerClone(Object original, Object clone) {
        final CloningRun run = CURRENT_RUN.get();
        if (run == null) {
            throw new IllegalStateException("DeepCloner.registerClone() outside of a cloning run");
        }
        run.clones.put(original, clone);
    }

    @SuppressWarnings("unchecked")
    private static <T> Collection<T> cloneCollection(Collection<T> original) {
        final Collection<T> clone = (Collection<T>) ObjectUtils.clone(original);
        registerClone(original, clone);
        try {
            clone.clear();
        } catch (UnsupportedOperationException e) {
            // unmodifiable collection, so the bare clone is all we can do
            return clone;
        }
        try {
            for (T element : original) {
                clone.add((T) deepClone(element));
            }
        } catch (UnsupportedOperationException e) {
            // clear() was supported but add() is not: fall back to a fresh
            // shallow copy
            final Collection<T> shallowClone = (Collection<T>) ObjectUtils.clone(original);
            registerClone(original, shallowClone);
            return shallowClone;
        }
        return clone;
    }
}
