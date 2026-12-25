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

import static com.google.common.base.Preconditions.checkArgument;

import java.util.Collection;
import java.util.Map;

import com.google.common.collect.ImmutableMap;

/**
 * Names used in a generated bean class, provided to
 * {@link ExtensionCodeGenerator}s. Used internally by the framework.
 *
 * @author alex@coliper.org
 */
public class BeanCodeElements {
    private final String beanClassName;
    private final String beanPackageName;
    private final Map<String, String> fieldNameMap;
    private final boolean hasCustomExtensions;

    BeanCodeElements(String beanClassName, String beanPackageName,
            Map<String, String> fieldNameMap, boolean hasCustomExtensions) {
        this.beanClassName = beanClassName;
        this.beanPackageName = beanPackageName;
        this.fieldNameMap = ImmutableMap.copyOf(fieldNameMap);
        this.hasCustomExtensions = hasCustomExtensions;
    }

    /**
     * Tells if the bean class has custom extension interfaces. Then it has a
     * field {@value CommonCodeSnippets#CUSTOM_EXTENSIONS_FIELD_NAME} holding
     * its {@link CustomExtensionDispatcher}, which needs to be set up for new
     * instances created by generated code, for example clones, with
     * {@link CustomExtensionDispatcher#initializeClone(CustomExtensionBean)}.
     *
     * @return {@code true} if the bean has custom extension interfaces
     */
    public boolean hasCustomExtensions() {
        return this.hasCustomExtensions;
    }

    /**
     * Provides the simple name of the generated class.
     *
     * @return the class name without package
     */
    public String beanClassName() {
        return beanClassName;
    }

    /**
     * Provides the package of the generated class.
     *
     * @return the package name
     */
    public String beanPackageName() {
        return beanPackageName;
    }

    /**
     * Provides the name of the Java field that stores a bean property in the
     * generated class.
     *
     * @param propertyName
     *            the name of the property as in
     *            {@link org.coliper.ibean.IBeanFieldMetaInfo#fieldName()}
     * @return the Java field name
     * @throws IllegalArgumentException
     *             if the bean has no such property
     */
    public String fieldNameFromPropertyName(String propertyName) {
        final String ret = this.fieldNameMap.get(propertyName);
        checkArgument(ret != null, "invalid property name %s", propertyName);
        return ret;
    }

    /**
     * Provides the names of all Java fields that store bean properties.
     *
     * @return the Java field names
     */
    public Collection<String> fieldNames() {
        return this.fieldNameMap.values();
    }
}
