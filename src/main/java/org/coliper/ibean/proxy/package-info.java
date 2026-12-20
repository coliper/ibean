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
 * Contains {@link org.coliper.ibean.proxy.ProxyIBeanFactory}, the
 * {@link org.coliper.ibean.IBeanFactory} that creates beans as Java dynamic
 * proxies (see {@link java.lang.reflect.Proxy}). It is the fallback of the
 * default factory where runtime compilation is not possible, and currently the
 * only factory supporting custom extension interfaces.
 * <p>
 * Custom extension interfaces are implemented with an
 * {@link org.coliper.ibean.proxy.ExtensionHandler} and registered with an
 * {@link org.coliper.ibean.proxy.ExtensionSupport}. Handlers access beans via
 * {@link org.coliper.ibean.proxy.IBeanContext} and
 * {@link org.coliper.ibean.proxy.IBeanFieldAccess}.
 *
 * @author alex@coliper.org
 */
package org.coliper.ibean.proxy;