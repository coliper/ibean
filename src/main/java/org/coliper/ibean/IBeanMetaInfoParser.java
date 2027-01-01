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

import static com.google.common.base.Preconditions.checkState;
import static java.util.Objects.requireNonNull;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.util.ReflectionUtil;

import com.google.common.reflect.TypeToken;

/**
 * Used for creating IBean relevant meta information for a given IBean
 * interface. See {@link #parse(Class, BeanStyle, List)} for details.
 * 
 * @author alex@coliper.org
 */
public class IBeanMetaInfoParser {

    private static final String WITHER_PREFIX = "with";

    private static final String CUSTOM_EQUALS_METHOD_NAME = "_equals";
    private static final String CUSTOM_HASHCODE_METHOD_NAME = "_hashCode";

    /**
     * Validates if a given class is a valid bean interface and, if so, collects
     * the meta information about all its fields. See
     * {@link IBeanFieldMetaInfo} about what information is gathered for each
     * field.
     * <p>
     * A given type is a valid bean interface if
     * <ul>
     * <li>it is an interface,</li>
     * <li>all its abstract methods are getters or setters according to the
     * given {@link BeanStyle} or withers, except the methods of
     * {@code ignorableSuperInterfaces},</li>
     * <li>every getter has a matching setter or wither, or both, and every
     * setter and wither has a matching getter,</li>
     * <li>getter, setter and wither of a field use the same type, except that
     * the getter may return an {@code Optional} of it if the bean style allows
     * it, and</li>
     * <li>it has at most one default method {@code _equals} with one parameter
     * and at most one default method {@code _hashCode} without parameters.</li>
     * </ul>
     * Default and static methods are ignored otherwise, also if they are named
     * like a wither. The fields of the
     * result are sorted by name.
     * <p>
     * Withers are independent of the bean style: a wither is named "with" plus
     * the capitalized field name, has one parameter of the field type and
     * returns the bean type or one of its super interfaces. If such a method
     * is also a setter in the given bean style and there is a getter for the
     * same field, it is treated as setter. For example in the fluent style
     * {@code withName(String)} is the setter of field "withName" if the bean
     * type has a getter {@code withName()}, otherwise it is the wither of
     * field "name".
     * 
     * @param beanType
     *            the IBean interface candidate to parse
     * @param beanStyle
     *            the bean style to use for parsing
     * @param ignorableSuperInterfaces
     *            a list of super interfaces of the provided {@code beanType}
     *            whose methods should be excluded from being considered as
     *            getters, setters and withers. These interfaces are typically extension
     *            interfaces like {@link Freezable}.
     * @param <T>
     *            generic type {@code T} is the bean class provided with
     *            parameter {@code beanType}
     * @return the meta information for the IBean interface
     * @throws InvalidIBeanTypeException
     *             if the given {@code beanType} does not match the criteria for
     *             being a valid IBean interface
     */
    public <T> IBeanTypeMetaInfo<T> parse(Class<T> beanType, BeanStyle beanStyle,
            List<Class<?>> ignorableSuperInterfaces) throws InvalidIBeanTypeException {
        requireNonNull(beanType, "beanType");
        requireNonNull(beanStyle, "beanStyle");
        requireNonNull(ignorableSuperInterfaces, "ignorableSuperInterfaces");
        this.assertOrThrowException(beanType.isInterface(), beanType, "type is not an interface");

        final List<Method> getterSetterMethods =
                this.lookupPotentialGettersAndSetters(beanType, ignorableSuperInterfaces);
        final List<IBeanFieldMetaInfo> fieldMetaList =
                this.createFieldMetaInfo(beanType, beanStyle, getterSetterMethods);
        final Method customEqualsMethod = this.lookupCustomEqualsMethod(beanType);
        final Method customHashCodeMethod = this.lookupCustomHashCodeMethod(beanType);
        return new IBeanTypeMetaInfo<>(beanType, beanStyle, fieldMetaList, customEqualsMethod,
                customHashCodeMethod);
    }

    private Method lookupCustomEqualsMethod(Class<?> beanType) {
        final int noOfParams = 1;
        return this.lookupUniqueDefaultMethodWithName(beanType, CUSTOM_EQUALS_METHOD_NAME,
                noOfParams);
    }

    private Method lookupCustomHashCodeMethod(Class<?> beanType) {
        final int noOfParams = 0;
        return this.lookupUniqueDefaultMethodWithName(beanType, CUSTOM_HASHCODE_METHOD_NAME,
                noOfParams);
    }

    private List<Method> lookupPotentialGettersAndSetters(Class<?> beanType,
            List<Class<?>> ignorableSuperInterfaces) {
        Method[] allMethods = beanType.getMethods();
        final List<Method> filteredMethods = new ArrayList<>();
        for (Method method : allMethods) {
            if (method.getDeclaringClass() == Object.class) {
                continue; // toString(), equals() etc can be ignored
            }
            if (method.isDefault() || Modifier.isStatic(method.getModifiers())) {
                continue; // ignore static and Java8 default methods
            }
            if (isIgnorableMethod(method, ignorableSuperInterfaces)) {
                continue;
            }
            filteredMethods.add(method);
        }
        return filteredMethods;
    }

    /**
     * @return
     */
    private boolean isIgnorableMethod(Method method, List<Class<?>> ignorableSuperInterfaces) {
        for (Class<?> ignorableType : ignorableSuperInterfaces) {
            if (ReflectionUtil.doesMethodBelongToType(method, ignorableType)) {
                return true;
            }
        }
        return false;
    }

    // datastructure to temporary hold the (incomplete) field meta information
    private static class TempFieldMeta {
        static final Function<TempFieldMeta, IBeanFieldMetaInfo> CONVERTER =
                t -> new IBeanFieldMetaInfo(t.name, t.type, t.getter, t.setter, t.wither,
                        t.ordinal);
        String name;
        int ordinal;
        Class<?> type;
        Method getter;
        Method setter;
        Method wither;

        TempFieldMeta(String name) {
            this.name = name;
        }
    }

    /**
     * @param beanType
     * @param beanStyle
     * @param getterSetterMethods
     * @return
     */
    private List<IBeanFieldMetaInfo> createFieldMetaInfo(final Class<?> beanType,
            BeanStyle beanStyle, List<Method> getterSetterMethods) {
        // we use a sorted map to have a predictable order of field metas
        // (sorted by field name)
        final Map<String, TempFieldMeta> metaMap = new TreeMap<>();
        final Set<String> getterFieldNames = getterSetterMethods.stream()
                .filter(beanStyle::isGetterMethod)
                .map(m -> beanStyle.convertGetterNameToFieldName(m.getName()))
                .collect(Collectors.toSet());
        final List<Method> withers = new ArrayList<>();
        for (Method method : getterSetterMethods) {
            if (this.isWither(beanStyle, getterFieldNames, method)) {
                withers.add(method);
            } else {
                this.addMethodToMetaMap(beanType, beanStyle, metaMap, method);
            }
        }
        // withers come last as they need the names and types of the fields
        for (Method wither : withers) {
            this.addWitherToMetaMap(beanType, beanStyle, metaMap, wither);
        }

        TempFieldMeta[] tmpMeta = metaMap.values().toArray(new TempFieldMeta[metaMap.size()]);
        for (int i = 0; i < tmpMeta.length; i++) {
            tmpMeta[i].ordinal = i;
            this.validateMeta(beanType, tmpMeta[i]);
        }
        return Arrays.stream(tmpMeta).map(TempFieldMeta.CONVERTER).collect(Collectors.toList());
    }

    /**
     * Checks name and number of parameters only. The other rules for withers
     * are checked in addWitherToMetaMap(), to get specific error messages.
     */
    private boolean isWither(BeanStyle beanStyle, Set<String> getterFieldNames, Method method) {
        final String name = method.getName();
        // names like "withdrawal" or "without" are no withers
        if (method.getParameterCount() != 1 || !name.startsWith(WITHER_PREFIX)
                || name.length() == WITHER_PREFIX.length()
                || Character.isLowerCase(name.charAt(WITHER_PREFIX.length()))) {
            return false;
        }
        // In styles without setter prefix this may also be the setter of a
        // field whose name starts with "with". The getter makes the difference.
        return !(beanStyle.isSetterMethod(method)
                && getterFieldNames.contains(beanStyle.convertSetterNameToFieldName(name)));
    }

    private void addWitherToMetaMap(Class<?> beanType, BeanStyle beanStyle,
            Map<String, TempFieldMeta> metaMap, Method wither) {
        final String capitalizedName = wither.getName().substring(WITHER_PREFIX.length());
        TempFieldMeta meta = metaMap.get(StringUtils.uncapitalize(capitalizedName));
        if (meta == null) {
            // bean styles may allow field names starting with upper case
            meta = metaMap.get(capitalizedName);
        }
        this.assertOrThrowException(meta != null && meta.getter != null, beanType,
                "missing getter for wither %s", wither);
        this.assertOrThrowException(meta.wither == null, beanType, "clashing withers %s and %s",
                wither, meta.wither);
        // resolves type variables, like T in "interface Named<T> { T withName(String n); }"
        final Class<?> returnType =
                TypeToken.of(beanType).resolveType(wither.getGenericReturnType()).getRawType();
        this.assertOrThrowException(
                returnType.isInterface() && returnType.isAssignableFrom(beanType), beanType,
                "wither %s does not return the bean type or one of its super interfaces", wither);
        if (meta.type == null) {
            // no setter; the signature rules of its parameter are the same
            meta.type = beanStyle.determineFieldTypeFromGetterAndSetter(beanType, meta.getter,
                    wither);
        }
        this.assertOrThrowException(meta.type == wither.getParameterTypes()[0], beanType,
                "incompatible types of getter %s and wither %s", meta.getter, wither);
        meta.wither = wither;
    }

    /**
     * @param metaMap
     * @param method
     */
    private void addMethodToMetaMap(Class<?> beanType, BeanStyle beanStyle,
            Map<String, TempFieldMeta> metaMap, Method method) {
        boolean isSetterOrGetter = false;
        if (beanStyle.isGetterMethod(method)) {
            addGetterToMetaMap(beanType, beanStyle, metaMap, method);
            isSetterOrGetter = true;
        }
        if (beanStyle.isSetterMethod(method)) {
            addSetterToMetaMap(beanType, beanStyle, metaMap, method);
            isSetterOrGetter = true;
        }
        this.assertOrThrowException(isSetterOrGetter, beanType,
                "method %s is not getter, setter or wither", method);
    }

    /**
     */
    private void addSetterToMetaMap(Class<?> beanType, BeanStyle beanStyle,
            Map<String, TempFieldMeta> metaMap, Method setter) {
        String fieldName = beanStyle.convertSetterNameToFieldName(setter.getName());
        TempFieldMeta meta = metaMap.computeIfAbsent(fieldName, k -> new TempFieldMeta(k));
        this.assertOrThrowException(meta.setter == null, beanType, "clashing setters %s and %s",
                setter, meta.setter);
        meta.setter = setter;
        this.setFieldTypeIfNullAndGetterSetterGiven(beanType, beanStyle, meta);
    }

    /**
     */
    private void addGetterToMetaMap(Class<?> beanType, BeanStyle beanStyle,
            Map<String, TempFieldMeta> metaMap, Method method) {
        String fieldName = beanStyle.convertGetterNameToFieldName(method.getName());
        metaMap.computeIfAbsent(fieldName, k -> new TempFieldMeta(k));
        TempFieldMeta meta = metaMap.get(fieldName);
        this.assertOrThrowException(meta.getter == null, beanType, "clashing getters %s and %s",
                method, meta.getter);
        meta.getter = method;
        this.setFieldTypeIfNullAndGetterSetterGiven(beanType, beanStyle, meta);
    }

    /**
     * @param method
     * @param meta
     */
    private void setFieldTypeIfNullAndGetterSetterGiven(Class<?> beanType, BeanStyle beanStyle,
            TempFieldMeta meta) {
        if (meta.type != null) {
            return; // already set, nothing to do
        }
        if (meta.getter != null && meta.setter != null) {
            meta.type = beanStyle.determineFieldTypeFromGetterAndSetter(beanType, meta.getter,
                    meta.setter);
        }
    }

    private void validateMeta(Class<?> beanType, TempFieldMeta meta) {
        checkState(meta.name != null, "missing fieldName in internal structure");
        checkState(meta.getter != null || meta.setter != null,
                "missing methods in internal structure");
        this.assertOrThrowException(meta.getter != null, beanType, "missing getter for setter %s",
                meta.setter);
        this.assertOrThrowException(meta.setter != null || meta.wither != null, beanType,
                "missing setter or wither for getter %s", meta.getter);
        checkState(meta.type != null, "missing field type in internal structure");
    }

    private void assertOrThrowException(boolean condition, Class<?> beanType, String message,
            Object... args) {
        if (!condition) {
            throw new InvalidIBeanTypeException(beanType, String.format(message, args));
        }
    }

    private Method lookupUniqueDefaultMethodWithName(Class<?> beanType, String methodName,
            int noOfParams) {
        final Method[] allMethods = beanType.getMethods();
        Method foundMethod = null;

        for (Method method : allMethods) {
            if (!method.isDefault()) {
                continue;
            }
            if (!methodName.equals(method.getName())) {
                continue;
            }
            if (method.getParameterCount() != noOfParams) {
                continue;
            }
            if (foundMethod != null) {
                throw new InvalidIBeanTypeException(beanType,
                        "several default methods with name '" + methodName + "' found");
            }
            foundMethod = method;
        }

        return foundMethod;
    }

}
