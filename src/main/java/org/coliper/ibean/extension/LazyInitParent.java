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
 * Extension interface for the automatic creation of nested beans. If a getter
 * of a {@code LazyInitParent} bean is called for a field whose type extends
 * {@link LazyInitChild} and whose value is {@code null}, a new bean of the
 * field type is created, stored in the field and returned. See
 * {@link LazyInitChild} for a description and an example.
 * 
 * @author alex@coliper.org
 */
public interface LazyInitParent {

}
