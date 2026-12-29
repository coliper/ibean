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

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Objects;

import javax.lang.model.element.Modifier;

import org.apache.commons.lang3.ClassUtils;

import com.google.common.base.Preconditions;
import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.MethodSpec.Builder;

/**
 * Helper methods for creating code with JavaPoet. Used internally by the
 * framework.
 *
 * @author alex@coliper.org
 */
public class JavaPoetUtil {

    /**
     * Creates a method builder for overriding the given method, with the same
     * name, visibility, return type, parameter types and exceptions.
     *
     * @param method
     *            the method to override
     * @param argNames
     *            the names of the parameters, one per parameter
     * @return the method builder, without code
     * @throws IllegalArgumentException
     *             if the number of names does not match the number of
     *             parameters
     */
    public static MethodSpec.Builder methodSpecBuilderFromOverride(Method method,
            String... argNames) {
        Objects.requireNonNull(method, "method");
        Builder builder = MethodSpec.methodBuilder(method.getName()).addAnnotation(Override.class)
                .returns(method.getReturnType());
        final Modifier visibility = getMethodVisibility(method);
        if (visibility != null) {
            builder.addModifiers(visibility);
        }
        Class<?>[] paramTypes = method.getParameterTypes();
        Preconditions.checkArgument(paramTypes.length == argNames.length,
                "invalid number of argument names provided");
        int i = 0;
        for (Class<?> paramType : paramTypes) {
            builder.addParameter(paramType, argNames[i++]);
        }
        Type[] thrownExceptionTypes = method.getGenericExceptionTypes();
        for (Type type : thrownExceptionTypes) {
            builder.addException(type);
        }
        builder.returns(method.getReturnType());
        return builder;
    }

    /**
     * Determines the visibility modifier of a method.
     *
     * @param method
     *            the method
     * @return {@code PUBLIC}, {@code PROTECTED}, {@code PRIVATE} or
     *         {@code null} for package-private methods
     */
    public static Modifier getMethodVisibility(Method method) {
        Objects.requireNonNull(method, "method");
        final int modifiers = method.getModifiers();
        if (java.lang.reflect.Modifier.isPublic(modifiers)) {
            return Modifier.PUBLIC;
        }
        if (java.lang.reflect.Modifier.isPrivate(modifiers)) {
            return Modifier.PRIVATE;
        }
        if (java.lang.reflect.Modifier.isProtected(modifiers)) {
            return Modifier.PROTECTED;
        }
        return null;
    }

    /**
     * Creates a JavaPoet format string that boxes a value of the given type,
     * for example {@code "Integer.valueOf($L)"} for {@code int}.
     *
     * @param literalType
     *            the type of the value
     * @return the format string with one {@code $L} placeholder; just
     *         {@code "$L"} for non-primitive types
     */
    public static String createLiteralBoxingSnippet(Class<?> literalType) {
        if (!literalType.isPrimitive()) {
            return "$L"; // no conversion code required
        }

        // do manual boxing for primitive types
        if (byte.class == literalType) {
            return "Byte.valueOf($L)";
        }
        if (short.class == literalType) {
            return "Short.valueOf($L)";
        }
        if (int.class == literalType) {
            return "Integer.valueOf($L)";
        }
        if (long.class == literalType) {
            return "Long.valueOf($L)";
        }
        if (float.class == literalType) {
            return "Float.valueOf($L)";
        }
        if (double.class == literalType) {
            return "Double.valueOf($L)";
        }
        if (char.class == literalType) {
            return "Character.valueOf($L)";
        }
        if (boolean.class == literalType) {
            return "Boolean.valueOf($L)";
        }

        throw new RuntimeException("unexpected primitive type " + literalType);
    }

    /**
     * Creates code that converts an expression of type {@code Object} into the
     * given type: a cast for reference types, a cast to the wrapper type plus
     * unboxing for primitive types, for example
     * {@code ((Integer) expr).intValue()} for {@code int}. For primitive types a
     * {@code null} value leads to a {@code NullPointerException}, a value of
     * another type to a {@code ClassCastException}.
     *
     * @param targetType
     *            the type to convert into; not {@code void}
     * @param objectExpression
     *            the expression of type {@code Object}
     * @return the code of the converting expression
     */
    public static CodeBlock createCastFromObjectSnippet(Class<?> targetType,
            CodeBlock objectExpression) {
        Objects.requireNonNull(targetType, "targetType");
        Objects.requireNonNull(objectExpression, "objectExpression");
        Preconditions.checkArgument(targetType != void.class, "void is not supported");
        if (targetType == Object.class) {
            return objectExpression;
        }
        if (!targetType.isPrimitive()) {
            return CodeBlock.of("(($T) $L)", targetType, objectExpression);
        }
        final Class<?> wrapperType = ClassUtils.primitiveToWrapper(targetType);
        return CodeBlock.of("(($T) $L).$LValue()", wrapperType, objectExpression,
                targetType.getName());
    }

    /**
     * Not implemented yet.
     *
     * @param method
     *            not used
     * @return always {@code null}
     */
    public static String callInstanceMethodSnippet(Method method) {
        return null;
    }

    /**
     * Not implemented yet.
     *
     * @param type
     *            not used
     * @param methodName
     *            not used
     * @return always {@code null}
     */
    public static String callStaticMethodSnippet(Class<?> type, String methodName) {
        return null;
    }

    private static String callMethodSnippet(Class<?> type, String methodName, String instance) {
        return null;
    }

}
