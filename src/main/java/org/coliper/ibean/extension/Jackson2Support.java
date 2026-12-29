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

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonSerializable;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Extension interface that makes beans convertible to and from JSON with
 * Jackson 2. Besides extending this interface
 * <ul>
 * <li>Jackson 2 ({@code com.fasterxml.jackson.core:jackson-databind}, version
 * 2.10 or higher) needs to be on the classpath. <em>IBean</em> does not add it
 * to your project, it is an optional dependency.</li>
 * <li>{@link Jackson2ModuleForIBeans} needs to be registered in the Jackson
 * {@link ObjectMapper}.</li>
 * </ul>
 * Example:
 *
 * <pre>
 * <code>
 * public interface Person extends Jackson2Support {
 *     String getName();
 *     void setName(String name);
 * }
 *
 * ObjectMapper mapper = new ObjectMapper();
 * mapper.registerModule(new Jackson2ModuleForIBeans());
 * String json = mapper.writeValueAsString(person);       // {"name":"John"}
 * Person copy = mapper.readValue(json, Person.class);
 * </code>
 * </pre>
 *
 * All properties are written, also those with value {@code null}. Reading JSON
 * with a property that the bean does not have fails. Bean interfaces can also
 * be used as polymorphic types with {@code @JsonTypeInfo} and
 * {@code @JsonSubTypes}.
 * <p>
 * For Jackson 3 use {@link Jackson3Support}. A bean can extend both interfaces
 * if it is used with both Jackson versions.
 *
 * @see Jackson2ModuleForIBeans
 * @author alex@coliper.org
 */
public interface Jackson2Support extends JsonSerializable {

    /**
     * Reads a single property value from a {@link JsonParser} and sets the
     * related field of this bean to the retrieved value.
     * <p>
     * You normally do not use this method directly. It is called by
     * {@link Jackson2ModuleForIBeans} during JSON deserialization.
     *
     * @param propertyName
     *            the name of the property to read; the parser is positioned
     *            on the value of this property
     * @param p
     *            the {@link JsonParser} reading the JSON representation of
     *            this bean
     * @param ctxt
     *            the Jackson 2 deserialization context
     * @throws IOException
     *             if the value cannot be read
     * @throws RuntimeException
     *             (or an {@code IOException}) if the bean has no property with
     *             the given name; the exact type depends on the factory
     */
    void readPropertyValueFromJsonParser(String propertyName, JsonParser p,
            DeserializationContext ctxt) throws IOException;

}
