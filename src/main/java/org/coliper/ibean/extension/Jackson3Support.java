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

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonSerializable;
import tools.jackson.databind.ObjectMapper;

/**
 * Extension interface that makes IBeans serializable and deserializable with
 * Jackson 3. If an IBean interface extends {@code Jackson3Support} you are able
 * to convert any IBean instance from and to JSON. For this to work you need
 * another two prerequisites:
 * <ul>
 * <li>Jackson 3 ({@code tools.jackson.core:jackson-databind}, version 3.0 or
 * higher) needs to be in the classpath. <em>IBean</em> does not add it to your
 * project, it is an optional dependency.</li>
 * <li>{@link Jackson3ModuleForIBeans} needs to be registered in the used
 * Jackson {@link ObjectMapper}. See {@link Jackson3ModuleForIBeans} for
 * details.</li>
 * </ul>
 * <p>
 * Example:
 *
 * <pre>
 * <code>
 * public interface Person extends Jackson3Support {
 *     String getName();
 *     void setName(String name);
 * }
 *
 * JsonMapper mapper = JsonMapper.builder()
 *         .addModule(new Jackson3ModuleForIBeans())
 *         .build();
 * String json = mapper.writeValueAsString(person);       // {"name":"John"}
 * Person copy = mapper.readValue(json, Person.class);
 * </code>
 * </pre>
 * <p>
 * {@code Jackson3Support} works like {@link Jackson2Support} for Jackson 2. A
 * bean can extend both interfaces if it is used with both Jackson versions.
 *
 * @see Jackson3ModuleForIBeans
 * @see ObjectMapper
 * @author alex@coliper.org
 */
public interface Jackson3Support extends JacksonSerializable {

    /**
     * Reads a single property value from a {@link JsonParser} and sets the
     * related field of this IBean to the retrieved value.
     * <p>
     * You normally do not use this method directly. It is mainly called from
     * {@link Jackson3ModuleForIBeans} during JSON deserialization.
     *
     * @param propertyName
     *            the name of the property to read; the parser is positioned
     *            on the value of this property
     * @param p
     *            the {@link JsonParser} reading some JSON representation of
     *            this IBean
     * @param ctxt
     *            the Jackson 3 deserialization context
     * @throws JacksonException
     *             if the value cannot be read
     * @throws IllegalArgumentException
     *             if the bean has no property with the given name
     */
    void readPropertyValueFromJsonParser(String propertyName, JsonParser p,
            DeserializationContext ctxt) throws JacksonException;

}
