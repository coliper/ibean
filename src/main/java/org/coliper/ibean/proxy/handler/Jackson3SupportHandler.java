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

package org.coliper.ibean.proxy.handler;

import java.lang.reflect.Method;
import java.util.Objects;

import org.apache.commons.lang3.ClassUtils;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.extension.Jackson3Support;
import org.coliper.ibean.extension.custom.ExtensionHandler;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.extension.custom.IBeanFieldAccess;
import org.coliper.ibean.extension.custom.StatelessExtensionHandler;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.coliper.ibean.util.ReflectionUtil;

import com.google.common.base.Preconditions;
import com.google.common.primitives.Primitives;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.type.WritableTypeId;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.jsontype.TypeSerializer;

/**
 * {@link ExtensionHandler} implementation for bean extension interface
 * {@link Jackson3Support}.
 *
 * @author alex@coliper.org
 */
public class Jackson3SupportHandler extends StatelessExtensionHandler {
    /**
     * {@link ExtensionSupport} related to this handler supposed to be used when
     * configuring extension handlers in {@link IBeanFactory}s, for example in
     * {@link ProxyIBeanFactory.Builder#withInterfaceSupport(ExtensionSupport)}.
     */
    public static final ExtensionSupport SUPPORT = new ExtensionSupport(Jackson3Support.class,
            Jackson3SupportHandler.class, false/* stateful */);

    private static final Method READ_PROPERTY_VALUE_FROM_JSON_PARSER_METHOD =
            ReflectionUtil.lookupFailableInterfaceMethod(Jackson3Support.class,
                    s -> s.readPropertyValueFromJsonParser(null, null, null));
    private static final Method SERIALIZE_METHOD = ReflectionUtil
            .lookupFailableInterfaceMethod(Jackson3Support.class, s -> s.serialize(null, null));
    private static final Method SERIALIZE_WITH_TYPE_METHOD =
            ReflectionUtil.lookupFailableInterfaceMethod(Jackson3Support.class,
                    s -> s.serializeWithType(null, null, null));

    @Override
    public Object handleExtendedInterfaceCall(IBeanContext<?> context, IBeanFieldAccess bean,
            Object beanInstance, Method method, Object[] params) throws Throwable {
        if (READ_PROPERTY_VALUE_FROM_JSON_PARSER_METHOD.equals(method)) {
            Objects.requireNonNull(params, "params");
            Preconditions.checkArgument(params.length == 3);
            this.readPropertyValueFromJsonParser((String) params[0], (JsonParser) params[1],
                    (DeserializationContext) params[2], context, bean);
        } else if (SERIALIZE_METHOD.equals(method)) {
            Objects.requireNonNull(params, "params");
            Preconditions.checkArgument(params.length == 2);
            this.serialize((JsonGenerator) params[0], (SerializationContext) params[1], context,
                    bean);
        } else if (SERIALIZE_WITH_TYPE_METHOD.equals(method)) {
            Objects.requireNonNull(params, "params");
            Preconditions.checkArgument(params.length == 3);
            this.serializeWithType((JsonGenerator) params[0], (SerializationContext) params[1],
                    (TypeSerializer) params[2], beanInstance, context, bean);
        } else {
            throw new IllegalStateException("unexpected method call " + method);
        }
        return null;
    }

    private void readPropertyValueFromJsonParser(String propertyName, JsonParser parser,
            DeserializationContext ctxt, IBeanContext<?> context, IBeanFieldAccess bean) {
        final IBeanFieldMetaInfo meta = context.metaInfo().findFieldMetaWithFieldName(propertyName)
                .orElseThrow(() -> new IllegalArgumentException("unknown property '"
                        + propertyName + "' for type " + context.metaInfo().beanType()));
        final Object value = this.readFieldValue(parser, ctxt, meta.fieldType());
        bean.setFieldValue(meta, value);
    }

    private Object readFieldValue(JsonParser parser, DeserializationContext ctxt,
            Class<?> fieldType) {
        if (JsonToken.VALUE_NULL.equals(parser.currentToken())) {
            return null;
        } else if (ClassUtils.isPrimitiveOrWrapper(fieldType)) {
            return this.readPrimitiveElement(parser, fieldType);
        } else if (String.class == fieldType) {
            return parser.getValueAsString();
        } else {
            return ctxt.readValue(parser, fieldType);
        }
    }

    private Object readPrimitiveElement(JsonParser parser, Class<?> fieldType) {
        Class<?> prim = Primitives.unwrap(fieldType);
        if (boolean.class == prim) {
            return Boolean.valueOf(parser.getBooleanValue());
        }
        if (byte.class == prim) {
            return Byte.valueOf(parser.getByteValue());
        }
        if (char.class == prim) {
            return Character.valueOf(parser.getValueAsString().charAt(0));
        }
        if (int.class == prim) {
            return Integer.valueOf(parser.getIntValue());
        }
        if (short.class == prim) {
            return Short.valueOf(parser.getShortValue());
        }
        if (long.class == prim) {
            return Long.valueOf(parser.getLongValue());
        }
        if (double.class == prim) {
            return Double.valueOf(parser.getDoubleValue());
        }
        if (float.class == prim) {
            return Float.valueOf(parser.getFloatValue());
        }
        throw new IllegalStateException("unexpected type " + fieldType);
    }

    /*
     * The type id is derived from the bean interface, not from the class of the
     * proxy instance. With START_OBJECT as shape the type prefix starts the JSON
     * object (and writes the type id if needed) and the type suffix ends it.
     */
    private void serializeWithType(JsonGenerator gen, SerializationContext serializers,
            TypeSerializer typeSer, Object beanInstance, IBeanContext<?> context,
            IBeanFieldAccess bean) {
        final String id = typeSer.getTypeIdResolver().idFromValueAndType(serializers, null,
                context.metaInfo().beanType());
        final WritableTypeId typeId = typeSer.writeTypePrefix(gen, serializers,
                typeSer.typeId(beanInstance, JsonToken.START_OBJECT, id));
        this.serializeFields(gen, serializers, context, bean);
        typeSer.writeTypeSuffix(gen, serializers, typeId);
    }

    private void serialize(JsonGenerator gen, SerializationContext serializers,
            IBeanContext<?> context, IBeanFieldAccess bean) {
        gen.writeStartObject();
        this.serializeFields(gen, serializers, context, bean);
        gen.writeEndObject();
    }

    private void serializeFields(JsonGenerator gen, SerializationContext serializers,
            IBeanContext<?> context, IBeanFieldAccess bean) {
        for (IBeanFieldMetaInfo meta : context.metaInfo().fieldMetaInfos()) {
            serializers.defaultSerializeProperty(meta.fieldName(), bean.getFieldValue(meta), gen);
        }
    }
}
