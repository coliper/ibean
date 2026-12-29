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

import org.coliper.ibean.IBean;
import org.coliper.ibean.IBeanFactory;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Jackson 3 deserializer for converting JSON to IBeans that implement extension
 * interface {@link Jackson3Support}. Registered by
 * {@link Jackson3ModuleForIBeans}.
 *
 * @author alex@coliper.org
 */
class Jackson3DeserializerForIBeans extends ValueDeserializer<Jackson3Support> {

    private final IBeanFactory iBeanFactory;
    private final Class<? extends Jackson3Support> beanType;

    /**
     * Creates a {@code Jackson3DeserializerForIBeans} for a specific IBean
     * interface.
     *
     * @param factory
     *            the factory to use for creating IBean instances during
     *            deserialization; if {@code null} the default factory in
     *            {@link IBean} is used
     * @param beanType
     *            the IBean interface
     */
    Jackson3DeserializerForIBeans(IBeanFactory factory, Class<? extends Jackson3Support> beanType) {
        this.iBeanFactory = factory;
        this.beanType = beanType;
    }

    private <T> T createBean(Class<T> type) {
        if (this.iBeanFactory != null) {
            return this.iBeanFactory.create(type);
        }
        return IBean.newOf(type);
    }

    /*
     * The parser is either positioned on START_OBJECT or, if a type id was
     * already consumed for polymorphic types, on the first remaining
     * PROPERTY_NAME respectively on END_OBJECT.
     */
    @Override
    public Jackson3Support deserialize(JsonParser p, DeserializationContext ctxt)
            throws JacksonException {
        JsonToken jsonToken = p.currentToken();
        if (JsonToken.START_OBJECT.equals(jsonToken)) {
            jsonToken = p.nextToken();
        }
        final Jackson3Support bean = this.createBean(this.beanType);
        while (JsonToken.PROPERTY_NAME.equals(jsonToken)) {
            final String propertyName = p.currentName();
            p.nextToken();
            bean.readPropertyValueFromJsonParser(propertyName, p, ctxt);
            jsonToken = p.nextToken();
        }
        if (!JsonToken.END_OBJECT.equals(jsonToken)) {
            ctxt.reportWrongTokenException(this, JsonToken.END_OBJECT,
                    "expected JSON object for IBean type %s", this.beanType.getName());
        }
        return bean;
    }
}
