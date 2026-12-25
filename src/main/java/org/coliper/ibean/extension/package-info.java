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

/**
 * Contains the built-in extension interfaces and the classes used by them.
 * Extension interfaces add features to beans, much like aspect oriented
 * programming but with interfaces instead of annotations. A bean gets a
 * feature by extending the extension interface:
 *
 * <pre>
 * <code>
 * public interface Customer extends NullSafe, Freezable&lt;Customer&gt; {
 *     String getName();
 *     void setName(String name);
 * }
 * </code>
 * </pre>
 *
 * The default factory behind {@link org.coliper.ibean.IBean#newOf(Class)}
 * supports all of them. The JSON related ones, {@link GsonSupport},
 * {@link Jackson2Support} and {@link Jackson3Support}, additionally need the
 * respective JSON library on the classpath. Factories built on your own
 * support only the extension interfaces enabled in their builder.
 * <p>
 * Custom extension interfaces are currently supported by
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory} only. They are defined
 * with the classes of package {@link org.coliper.ibean.extension.custom}.
 */
package org.coliper.ibean.extension;