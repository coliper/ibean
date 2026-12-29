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

import tools.jackson.core.Version;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.Deserializers;

/**
 * Jackson 3 {@link JacksonModule} that enables the conversion of beans from
 * and to JSON. Prerequisites:
 * <ul>
 * <li>Jackson 3 ({@code tools.jackson.core:jackson-databind}, version 3.0 or
 * higher) must be on the classpath.</li>
 * <li>The bean interface must extend {@link Jackson3Support}.</li>
 * <li>The {@link ObjectMapper} needs to have this module registered. As Jackson
 * 3 mappers are immutable, this is done when building the mapper:
 *
 * <pre>
 * <code>
 * JsonMapper mapper = JsonMapper.builder()
 *         .addModule(new Jackson3ModuleForIBeans())
 *         .build();
 *
 * String json = mapper.writeValueAsString(person);
 * Person copy = mapper.readValue(json, Person.class);
 * </code>
 * </pre></li>
 * </ul>
 * In Spring Boot 4 the module is added to the {@code JsonMapper} of Spring Boot
 * with a {@code JsonMapperBuilderCustomizer}:
 *
 * <pre>
 * <code>
 * &#64;Bean
 * public JsonMapperBuilderCustomizer ibeanJacksonCustomizer() {
 *     return builder -&gt; builder.addModule(new Jackson3ModuleForIBeans());
 * }
 * </code>
 * </pre>
 *
 * For Jackson 2 use {@link Jackson2ModuleForIBeans}.
 *
 * @author alex@coliper.org
 */
public class Jackson3ModuleForIBeans extends JacksonModule {

    private static class IBeanDeserializers extends Deserializers.Base {

        private final IBeanFactory iBeanFactory;

        IBeanDeserializers(IBeanFactory iBeanFactory) {
            this.iBeanFactory = iBeanFactory;
        }

        @SuppressWarnings("unchecked")
        @Override
        public ValueDeserializer<?> findBeanDeserializer(JavaType type,
                DeserializationConfig config, BeanDescription.Supplier beanDescRef) {
            if (Jackson3Support.class.isAssignableFrom(type.getRawClass())) {
                return new Jackson3DeserializerForIBeans(this.iBeanFactory,
                        (Class<? extends Jackson3Support>) type.getRawClass());
            }
            return null;
        }

        @Override
        public boolean hasDeserializerFor(DeserializationConfig config, Class<?> valueType) {
            return Jackson3Support.class.isAssignableFrom(valueType);
        }
    }

    private final IBeanFactory iBeanFactory;

    /**
     * Creates a module that creates beans during deserialization with
     * {@link IBean#newOf(Class)}.
     */
    public Jackson3ModuleForIBeans() {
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
    public Jackson3ModuleForIBeans(IBeanFactory iBeanFactory) {
        this.iBeanFactory = iBeanFactory;
    }

    /**
     * Returns &quot;Jackson3ModuleForIBeans&quot; as name of the module.
     *
     * @see JacksonModule#getModuleName()
     */
    @Override
    public String getModuleName() {
        return ClassUtils.getShortClassName(this.getClass());
    }

    /**
     * Returns {@code Version.unknownVersion()}.
     *
     * @see JacksonModule#version()
     */
    @Override
    public Version version() {
        return Version.unknownVersion();
    }

    /**
     * Registers a deserializer factory ({@link Deserializers}) that supports
     * any {@link Jackson3Support} sub-interface.
     *
     * @see JacksonModule#setupModule(SetupContext)
     */
    @Override
    public void setupModule(SetupContext context) {
        context.addDeserializers(new IBeanDeserializers(this.iBeanFactory));
    }
}
