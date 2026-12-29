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

import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.util.CycleGuard;

/**
 * Names shared by the code generators. Used internally by the framework.
 *
 * @author alex@coliper.org
 */
public abstract class CommonCodeSnippets {

    /**
     * Name of the parameter of generated setters.
     */
    public static final String SETTER_ARGUMENT_NAME = "newValue";
    /**
     * Name of the local variable holding the field value in generated getters
     * and setters.
     */
    public static final String TEMP_VALUE_VARIABLE_NAME = "value";
    /**
     * Name of the field holding the factory that created the bean.
     */
    public static final String FACTORY_FIELD_NAME = "factory";
    /**
     * Prefix of fields added by {@link ExtensionCodeGenerator}s.
     */
    public static final String EXTENSION_SPECIFIC_FIELD_NAME_PREFIX = "$_";
    /**
     * Name of the field holding the {@link CustomExtensionDispatcher} in beans
     * with custom extension interfaces.
     */
    public static final String CUSTOM_EXTENSIONS_FIELD_NAME =
            EXTENSION_SPECIFIC_FIELD_NAME_PREFIX + "customExtensions";

    /**
     * Tells if generated {@code equals()} and {@code hashCode()} of the given
     * bean type need {@link CycleGuard} protection, which is the case if at
     * least one field may reference other beans.
     */
    static boolean needsCycleGuard(IBeanTypeMetaInfo<?> metaInfo) {
        for (IBeanFieldMetaInfo field : metaInfo.fieldMetaInfos()) {
            if (!CycleGuard.isAcyclicType(field.fieldType())) {
                return true;
            }
        }
        return false;
    }
}
