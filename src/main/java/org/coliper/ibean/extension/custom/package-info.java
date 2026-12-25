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
 * Contains the API for defining custom extension interfaces: an
 * {@link org.coliper.ibean.extension.custom.ExtensionHandler} implements the
 * behavior of an extension interface, usually as subclass of
 * {@link org.coliper.ibean.extension.custom.StatelessExtensionHandler} or
 * {@link org.coliper.ibean.extension.custom.StatefulExtensionHandler}, and an
 * {@link org.coliper.ibean.extension.custom.ExtensionSupport} registers both
 * in a factory. Handlers get access to the bean via
 * {@link org.coliper.ibean.extension.custom.IBeanContext} and
 * {@link org.coliper.ibean.extension.custom.IBeanFieldAccess}.
 * <p>
 * Custom extension interfaces are currently supported by
 * {@link org.coliper.ibean.proxy.ProxyIBeanFactory} only. See
 * {@link org.coliper.ibean.extension.custom.ExtensionHandler} for an example.
 *
 * @author alex@coliper.org
 */
package org.coliper.ibean.extension.custom;
