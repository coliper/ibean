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

package org.coliper.ibean;

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;
import java.util.Optional;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.coliper.ibean.util.ReflectionUtil;

/**
 * Meta information about a single property ("field") of a bean interface: its
 * name, type, getter, setter and wither. Part of an {@link IBeanTypeMetaInfo}.
 * Instances are immutable.
 *
 * @author alex@coliper.org
 */
public class IBeanFieldMetaInfo {
    private final String fieldName;
    private final Class<?> fieldType;
    private final Method getterMethod;
    private final Method setterMethod;
    private final Method witherMethod;
    private final int ordinal;

    /**
     * Creates a new {@code IBeanFieldMetaInfo} for a field with getter and
     * setter but without wither.
     * 
     * @param fieldName
     *            the case-sensitive name of the field
     * @param fieldType
     *            the type of the field
     * @param getterMethod
     *            the related getter method in the bean type
     * @param setterMethod
     *            the related setter method in the bean type
     * @param ordinal
     *            the sorting index of the field within its
     *            {@link IBeanTypeMetaInfo}
     */
    public IBeanFieldMetaInfo(String fieldName, Class<?> fieldType, Method getterMethod,
            Method setterMethod, int ordinal) {
        this(fieldName, fieldType, getterMethod, requireNonNull(setterMethod, "setterMethod"),
                null, ordinal);
    }

    /**
     * Creates a new {@code IBeanFieldMetaInfo} by providing all meta
     * information. At least one of {@code setterMethod} and
     * {@code witherMethod} is required.
     * 
     * @param fieldName
     *            the case-sensitive name of the field
     * @param fieldType
     *            the type of the field
     * @param getterMethod
     *            the related getter method in the bean type
     * @param setterMethod
     *            the related setter method in the bean type; may be
     *            {@code null} if there is a wither
     * @param witherMethod
     *            the related wither method in the bean type; may be
     *            {@code null} if there is a setter
     * @param ordinal
     *            the sorting index of the field within its
     *            {@link IBeanTypeMetaInfo}
     */
    public IBeanFieldMetaInfo(String fieldName, Class<?> fieldType, Method getterMethod,
            Method setterMethod, Method witherMethod, int ordinal) {
        requireNonNull(fieldName, "fieldName");
        requireNonNull(fieldType, "fieldType");
        requireNonNull(getterMethod, "getterMethod");
        checkArgument(setterMethod != null || witherMethod != null,
                "either setterMethod or witherMethod is required");
        checkArgument(
                setterMethod == null
                        || ReflectionUtil.areClassesRelated(getterMethod.getDeclaringClass(),
                                setterMethod.getDeclaringClass()),
                "getterMethod and setterMethod must belong to the same class or class hierarchy");
        checkArgument(ordinal >= 0, "ordinal must be a positive integer");

        this.fieldName = fieldName;
        this.fieldType = fieldType;
        this.getterMethod = getterMethod;
        this.setterMethod = setterMethod;
        this.witherMethod = witherMethod;
        this.ordinal = ordinal;
    }

    /**
     * Provides the name of the field belonging to the IBean type.
     * 
     * @return some label that complies to the rules for field names defined in
     *         the bean style; usually some camel case string
     */
    public String fieldName() {
        return fieldName;
    }

    /**
     * Provides the getter method in the bean type related to the field.
     * 
     * @return a {@code Method} contained in the bean interface
     */
    public Method getterMethod() {
        return getterMethod;
    }

    /**
     * Provides the setter method in the bean type related to the field.
     * 
     * @return a {@code Method} contained in the bean interface or an empty
     *         {@code Optional} if the field has no setter but only a wither
     */
    public Optional<Method> setterMethod() {
        return Optional.ofNullable(setterMethod);
    }

    /**
     * Provides the wither method in the bean type related to the field, that
     * is, the method that returns a copy of the bean with a new value of the
     * field.
     * 
     * @return a {@code Method} contained in the bean interface or an empty
     *         {@code Optional} if the field has no wither
     */
    public Optional<Method> witherMethod() {
        return Optional.ofNullable(witherMethod);
    }

    /**
     * Provides the type of the field.
     * 
     * @return any allowed primitive or object type that complies to the bean
     *         style. Usually only {@code void} is forbidden.
     */
    public Class<?> fieldType() {
        return this.fieldType;
    }

    /**
     * Provides the position of the field within
     * {@link IBeanTypeMetaInfo#fieldMetaInfos()}. Fields are sorted by name.
     *
     * @return a zero based index
     */
    public int ordinal() {
        return this.ordinal;
    }

    /**
     * Determines if the getter method returns {@link Optional} although the
     * field type is not {@code Optional}. Such fields are optional, the getter
     * wraps the field value into an {@code Optional}.
     *
     * @return {@code true} if the getter returns an {@link Optional} of the
     *         field type
     */
    public boolean hasOptionalSupport() {
        return this.fieldType != Optional.class
                && this.getterMethod.getReturnType() == Optional.class;
    }

    /*
     * (non-Javadoc)
     * 
     * @see java.lang.Object#toString()
     */
    @Override
    public String toString() {
        return "IBeanFieldMetaInfo [fieldName=" + fieldName + ", ordinal=" + ordinal
                + ", fieldType=" + fieldType + ", getterMethod=" + getterMethod + ", setterMethod="
                + setterMethod + ", witherMethod=" + witherMethod + "]";
    }

    /*
     * (non-Javadoc)
     * 
     * @see java.lang.Object#hashCode()
     */
    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ordinal;
        result = prime * result + ((fieldName == null) ? 0 : fieldName.hashCode());
        result = prime * result + ((fieldType == null) ? 0 : fieldType.getName().hashCode());
        return result;
    }

    /**
     * Compares this instance with any other object, preferably with another
     * {@code IBeanFieldMetaInfo}. Two {@code IBeanFieldMetaInfo} are considered
     * equal if field name, field type and ordinal are equal.
     * 
     * @see java.lang.Object#equals(java.lang.Object)
     */
    @Override
    public boolean equals(Object obj) {
        return EqualsBuilder.reflectionEquals(this, obj, "getterMethod", "setterMethod",
                "witherMethod");
    }

}
