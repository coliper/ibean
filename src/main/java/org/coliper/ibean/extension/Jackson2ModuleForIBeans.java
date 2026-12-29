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

import org.apache.commons.lang3.ClassUtils;
import org.coliper.ibean.IBean;
import org.coliper.ibean.IBeanFactory;

import com.fasterxml.jackson.core.Version;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.deser.Deserializers;

/**
 * Jackson 2 {@link Module} that enables the conversion of beans from and to
 * JSON. Prerequisites:
 * <ul>
 * <li>Jackson 2 ({@code com.fasterxml.jackson.core:jackson-databind}, version
 * 2.10 or higher) must be on the classpath.</li>
 * <li>The bean interface must extend {@link Jackson2Support}.</li>
 * <li>The {@link ObjectMapper} needs to have this module registered:
 *
 * <pre>
 * <code>
 * ObjectMapper mapper = new ObjectMapper();
 * mapper.registerModule(new Jackson2ModuleForIBeans());
 *
 * String json = mapper.writeValueAsString(person);
 * Person copy = mapper.readValue(json, Person.class);
 * </code>
 * </pre></li>
 * </ul>
 * In Spring Boot 2 and 3 it is sufficient to declare the module as a bean,
 * Spring Boot then registers it in its {@code ObjectMapper}:
 *
 * <pre>
 * <code>
 * &#64;Bean
 * public Module ibeanModule() {
 *     return new Jackson2ModuleForIBeans();
 * }
 * </code>
 * </pre>
 *
 * For Jackson 3 use {@link Jackson3ModuleForIBeans}.
 *
 * @author alex@coliper.org
 */
public class Jackson2ModuleForIBeans extends Module {
    @SuppressWarnings("unused")
    private static final long serialVersionUID = 1L;

    private static class IBeanDeserializers extends Deserializers.Base {

        private final IBeanFactory iBeanFactory;

        IBeanDeserializers(IBeanFactory iBeanFactory) {
            this.iBeanFactory = iBeanFactory;
        }

        @SuppressWarnings("unchecked")
        @Override
        public JsonDeserializer<?> findBeanDeserializer(JavaType type, DeserializationConfig config,
                BeanDescription beanDesc) throws JsonMappingException {
            if (Jackson2Support.class.isAssignableFrom(type.getRawClass())) {
                return new Jackson2DeserializerForIBeans(this.iBeanFactory,
                        (Class<? extends Jackson2Support>) type.getRawClass());
            }
            return null;
        }

    }

    private final IBeanFactory iBeanFactory;

    /**
     * Creates a module that creates beans during deserialization with
     * {@link IBean#newOf(Class)}.
     */
    public Jackson2ModuleForIBeans() {
        this(null);
    }

    /**
     * Creates a module that creates beans during deserialization with the
     * given factory.
     *
     * @param iBeanFactory
     *            the factory used for creating beans; if {@code null}
     *            {@link IBean#newOf(Class)} is used
     */
    public Jackson2ModuleForIBeans(IBeanFactory iBeanFactory) {
        this.iBeanFactory = iBeanFactory;
    }

    /**
     * Returns &quot;Jackson2ModuleForIBeans&quot; as name of the Jackson2
     * {@link Module}.
     * 
     * @see Module#getModuleName()
     */
    @Override
    public String getModuleName() {
        return ClassUtils.getShortClassName(this.getClass());
    }

    /**
     * Returns {@code Version.unknownVersion()}.
     * 
     * @see Module#version()
     */
    @Override
    public Version version() {
        return Version.unknownVersion();
    }

    /**
     * Registers a deserializer factory ({@link Deserializers}) that supports
     * any {@link Jackson2Support} sub-interface.
     * 
     * @see Module#setupModule(SetupContext)
     */
    @Override
    public void setupModule(SetupContext context) {
        context.addDeserializers(new IBeanDeserializers(iBeanFactory));
    }

}
