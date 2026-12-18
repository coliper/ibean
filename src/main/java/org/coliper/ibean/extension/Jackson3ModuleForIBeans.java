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
 * Jackson 3 {@link JacksonModule} for IBean support. Needs to be registered in
 * a Jackson 3 {@link ObjectMapper} to enable JSON serialization and
 * deserialization of IBeans. Three prerequisites need to be fulfilled so that
 * an IBean can be converted to and from JSON with Jackson 3:
 * <ul>
 * <li>Jackson 3 ({@code tools.jackson.core:jackson-databind}, version 3.0 or
 * higher) must be found on the classpath.</li>
 * <li>The IBean must implement extension interface
 * {@link Jackson3Support}.</li>
 * <li>The {@code ObjectMapper} used for conversion needs to have
 * {@link Jackson3ModuleForIBeans} added to its configuration.</li>
 * </ul>
 * <p>
 * As Jackson 3 mappers are immutable, the module is added when building the
 * mapper:
 *
 * <pre>
 * <code>
 *     IBeanFactory factory = ...;
 *     // Interface BeanType needs to extend Jackson3Support
 *     BeanType someBean = factory.create(BeanType.class);
 *     ...
 *
 *     // Configure Jackson JsonMapper
 *     JsonMapper mapper = JsonMapper.builder()
 *             .addModule(new Jackson3ModuleForIBeans(factory))
 *             .build();
 *
 *     // Serialize to JSON and back
 *     String json = mapper.writeValueAsString(someBean);
 *     BeanType deserializedBean = mapper.readValue(json, BeanType.class);
 * </code>
 * </pre>
 *
 * This is the Jackson 3 counterpart of {@link Jackson2ModuleForIBeans}.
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
     * Creates a {@code Jackson3ModuleForIBeans} without having a
     * {@link IBeanFactory} provided. In this case the deserializer will use the
     * default factory in {@link IBean} when creating new IBeans.
     */
    public Jackson3ModuleForIBeans() {
        this(null);
    }

    /**
     * Creates a {@code Jackson3ModuleForIBeans} for a given
     * {@link IBeanFactory}. In this case the JSON deserializer will use the
     * provided factory when creating new IBeans.
     *
     * @param iBeanFactory
     *            the factory used by the deserializer; if {@code null} the
     *            deserializer will use the default factory in {@link IBean} for
     *            IBean creation.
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
