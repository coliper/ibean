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
 * Contains the {@link org.coliper.ibean.extension.custom.ExtensionHandler}s that
 * implement the built-in extension interfaces of package
 * {@link org.coliper.ibean.extension} for
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory}. They extend the base
 * classes {@link org.coliper.ibean.extension.custom.StatelessExtensionHandler}
 * and {@link org.coliper.ibean.extension.custom.StatefulExtensionHandler}.
 * <p>
 * The handlers are enabled with
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory.Builder#withDefaultInterfaceSupport()}
 * or individually with their {@code SUPPORT} constants. They are also good
 * examples for implementing handlers of custom extension interfaces.
 *
 * @author alex@coliper.org
 */
package org.coliper.ibean.proxy.handler;