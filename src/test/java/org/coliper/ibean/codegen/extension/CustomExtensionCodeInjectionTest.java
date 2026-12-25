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

package org.coliper.ibean.codegen.extension;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.extension.CloneableBean;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.extension.custom.IBeanFieldAccess;
import org.coliper.ibean.extension.custom.StatefulExtensionHandler;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Makes sure that nothing returned by custom extension handlers or stored in
 * bean fields ends up in the source code that {@link CodegenIBeanFactory}
 * generates, and that unusual but legal names in bean types do not break the
 * generated code.
 * <p>
 * The source code of a bean class is generated and compiled before any handler
 * method is called, from the meta information of the bean type only. Handler
 * results are runtime values that the generated code passes on as objects. The
 * payloads below would set {@link #injected} if they were ever compiled as
 * code.
 */
public class CustomExtensionCodeInjectionTest {

    public static volatile boolean injected = false;

    private static final String INJECTED_CODE =
            CustomExtensionCodeInjectionTest.class.getName() + ".injected = true;";

    /** Strings that would change the code if inserted into Java source. */
    static final List<String> PAYLOADS = List.of(
    //@formatter:off
            "\"); " + INJECTED_CODE + " //",          // end of string literal
            "*/ " + INJECTED_CODE + " /*",           // end of comment
            "\n" + INJECTED_CODE + "\n",             // line break
            "\\u0022); " + INJECTED_CODE + " //",     // unicode escape of '"'
            "\\u000a" + INJECTED_CODE,               // unicode escape of line break
            "}; static { " + INJECTED_CODE + " } {", // static initializer
            "$L $S $T $N $$ $Z $W $> $< $[ $]",      // JavaPoet placeholders
            "\0\b\t\f\r\u2028 '\\' ");               // special characters
    //@formatter:on

    static final String ALL_PAYLOADS = String.join("|", PAYLOADS);

    public static interface Hostile {
        String hostileText(int index);

        Object hostileObject();
    }

    /**
     * Returns the payloads from every handler method that produces values
     * used by the generated code.
     */
    public static class HostileHandler extends StatefulExtensionHandler implements Hostile {

        public static final ExtensionSupport SUPPORT =
                new ExtensionSupport(Hostile.class, HostileHandler.class);

        @Override
        public Object interceptGetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                IBeanFieldAccess bean, Object returnValue, Object beanInstance) {
            return fieldMeta.fieldType() == String.class ? ALL_PAYLOADS : returnValue;
        }

        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            return newValue instanceof String ? newValue + ALL_PAYLOADS : newValue;
        }

        @Override
        public String hostileText(int index) {
            return PAYLOADS.get(index);
        }

        @Override
        public Object hostileObject() {
            return ALL_PAYLOADS;
        }

        @Override
        public Map<String, Object> fieldValuesForEquals() {
            return Map.of(ALL_PAYLOADS, ALL_PAYLOADS);
        }

        @Override
        public Map<String, Object> fieldValuesForToString() {
            final Map<String, Object> values = new LinkedHashMap<>();
            for (int i = 0; i < PAYLOADS.size(); i++) {
                values.put(PAYLOADS.get(i), PAYLOADS.get(i));
            }
            return Collections.unmodifiableMap(values);
        }
    }

    public static interface HostileBean extends Hostile {
      //@formatter:off
        String getText();
        void setText(String text);
        int getCount();
        void setCount(int count);
      //@formatter:on
    }

    public static interface OtherHostileBean extends Hostile {
      //@formatter:off
        String getOther();
        void setOther(String other);
      //@formatter:on
    }

    /**
     * Property names containing '$', legal in Java, that look like JavaPoet
     * placeholders.
     */
    public static interface DollarBean extends CloneableBean<DollarBean>, Hostile {
      //@formatter:off
        String getPrice$S();
        void setPrice$S(String price);
        String getA$L$T();
        void setA$L$T(String value);
        int getB$$();
        void setB$$(int value);
      //@formatter:on
    }

    @Rule
    public TemporaryFolder sourceFolder = new TemporaryFolder();

    private IBeanFactory factory;

    @Before
    public void setUp() {
        injected = false;
        this.factory = CodegenIBeanFactory.builder().withDefaultInterfaceSupport()
                .withInterfaceSupport(HostileHandler.SUPPORT)
                .withPersistentSourceCode(this.sourceFolder.getRoot(), StandardCharsets.UTF_8)
                .build();
    }

    private List<String> generatedSources() throws IOException {
        final List<String> sources = new ArrayList<>();
        try (Stream<java.nio.file.Path> files = Files.walk(this.sourceFolder.getRoot().toPath())) {
            for (Object file : files.filter(p -> p.toString().endsWith(".java")).toArray()) {
                sources.add(Files.readString((java.nio.file.Path) file, StandardCharsets.UTF_8));
            }
        }
        return sources;
    }

    @Test
    public void testHandlerResultsArePassedOnUnchanged() {
        HostileBean bean1 = this.factory.create(HostileBean.class);
        HostileBean bean2 = this.factory.create(HostileBean.class);
        bean1.setText("x");
        bean2.setText("x");
        bean1.setCount(3);
        bean2.setCount(3);

        assertThat(bean1.getText()).isEqualTo(ALL_PAYLOADS);
        assertThat(bean1.hostileObject()).isEqualTo(ALL_PAYLOADS);
        for (int i = 0; i < PAYLOADS.size(); i++) {
            assertThat(bean1.hostileText(i)).isEqualTo(PAYLOADS.get(i));
        }
        assertThat(bean1).isEqualTo(bean2);
        assertThat(bean1.hashCode()).isEqualTo(bean2.hashCode());
        final String text = bean1.toString();
        assertThat(text).contains("text=x" + ALL_PAYLOADS, "count=3");
        for (String payload : PAYLOADS) {
            assertThat(text).contains(payload + "=" + payload);
        }
        assertThat(injected).isFalse();
    }

    @Test
    public void testGeneratedSourceContainsNoHandlerResults() throws IOException {
        HostileBean bean = this.factory.create(HostileBean.class);
        bean.setText("x");
        bean.toString();
        bean.hashCode();
        bean.hostileObject();
        // generated after the handler has produced its results
        OtherHostileBean other = this.factory.create(OtherHostileBean.class);
        other.setOther("y");
        assertThat(other.getOther()).isEqualTo(ALL_PAYLOADS);

        final List<String> sources = this.generatedSources();
        assertThat(sources).hasSize(2);
        for (String source : sources) {
            assertThat(source).doesNotContain("injected").doesNotContain("static {");
        }
        assertThat(injected).isFalse();
    }

    @Test
    public void testPropertyNamesLookingLikeJavaPoetPlaceholders() throws IOException {
        DollarBean bean = this.factory.create(DollarBean.class);
        bean.setPrice$S("p");
        bean.setA$L$T("a");
        bean.setB$$(7);
        DollarBean clone = bean.clone();

        assertThat(bean.getB$$()).isEqualTo(7);
        assertThat(clone).isEqualTo(bean);
        assertThat(clone.hashCode()).isEqualTo(bean.hashCode());
        clone.setB$$(8);
        assertThat(clone).isNotEqualTo(bean);
        assertThat(bean.toString()).contains("price$S=p" + ALL_PAYLOADS, "a$L$T=a" + ALL_PAYLOADS,
                "b$$=7");
        assertThat(this.generatedSources()).singleElement().asString().contains("_price$S",
                "_a$L$T", "_b$$");
        assertThat(injected).isFalse();
    }
}
