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

package org.coliper.ibean.extension;

/**
 * {@link Freezable} that can be made mutable again with {@link #unfreeze()}.
 * Can for example be used to protect a bean only while it is passed through
 * parts of the code that must not change it:
 *
 * <pre>
 * <code>
 * settings.freeze();
 * validator.validate(settings);    // cannot modify settings
 * settings.unfreeze();
 * settings.setTimeout(10);         // fine
 * </code>
 * </pre>
 *
 * @param <T>
 *            the bean type
 * @author alex@coliper.org
 */
public interface TempFreezable<T> extends Freezable<T> {
    /**
     * Makes a frozen bean mutable again. Calling it on a bean that is not
     * frozen has no effect.
     *
     * @return this bean, for chaining with setter calls in
     *         {@link org.coliper.ibean.beanstyle.FluentBeanStyle}
     */
    T unfreeze();
}
