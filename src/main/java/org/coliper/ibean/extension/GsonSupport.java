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

import com.google.gson.Gson;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.annotations.JsonAdapter;

/**
 * Extension interface that makes beans convertible to and from JSON with Gson.
 * Besides extending this interface
 * <ul>
 * <li>Gson ({@code com.google.code.gson:gson}) needs to be on the classpath.
 * <em>IBean</em> does not add it to your project, it is an optional
 * dependency.</li>
 * <li>{@link GsonSerializerDeserializerForIBeans} needs to be registered in
 * the {@link Gson} instance, see there for an example.</li>
 * </ul>
 * All properties are written, also those with value {@code null}. Reading JSON
 * with a property that the bean does not have fails.
 *
 * @see GsonSerializerDeserializerForIBeans
 * @author alex@coliper.org
 */
@JsonAdapter(GsonSerializerDeserializerForIBeans.class)
public interface GsonSupport {

    /**
     * Reads the field values from a {@link JsonObject} and sets the fields of
     * this bean to the retrieved values.
     * <p>
     * You normally do not use this method directly. It is called by
     * {@link GsonSerializerDeserializerForIBeans} during JSON deserialization.
     *
     * @param jsonObject
     *            the JSON representation of this bean
     * @param context
     *            the Gson deserialization context
     */
    void readFromJsonObject(JsonObject jsonObject, JsonDeserializationContext context);

    /**
     * Writes the field values of this bean into a {@link JsonObject}.
     * <p>
     * You normally do not use this method directly. It is called by
     * {@link GsonSerializerDeserializerForIBeans} during JSON serialization.
     *
     * @param jsonObject
     *            the target to write the field values to
     * @param context
     *            the Gson serialization context
     */
    void writeToJsonObject(JsonObject jsonObject, JsonSerializationContext context);

}
