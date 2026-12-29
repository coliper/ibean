package org.coliper.ibean.factory.extension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Date;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.BeanTestUtil;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.PrimitivesBeanClassic;
import org.coliper.ibean.PrimitivesBeanClassicImpl;
import org.coliper.ibean.SampleBeanFluent;
import org.coliper.ibean.extension.Jackson2ModuleForIBeans;
import org.coliper.ibean.extension.Jackson2Support;
import org.coliper.ibean.extension.Jackson3ModuleForIBeans;
import org.coliper.ibean.extension.Jackson3Support;
import org.coliper.ibean.factory.AbstractFactoryTest;
import org.junit.Before;
import org.junit.Test;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public abstract class AbstractExtensionJackson3SupportTest extends AbstractFactoryTest {

    private ObjectMapper jackson3Classic;
    private ObjectMapper jackson3Fluent;

    public static interface PrimitivesBeanClassicJackson3
            extends PrimitivesBeanClassic, Jackson3Support {
    }

    public static interface SampleBeanFluentJackson3 extends SampleBeanFluent, Jackson3Support {
    }

    public static interface Nested extends Jackson3Support {
        SampleBeanFluentJackson3 sample1();

        Nested sample1(SampleBeanFluentJackson3 b);

        SampleBeanFluentJackson3 sample2();

        Nested sample2(SampleBeanFluentJackson3 b);

        SampleBeanFluentJackson3 sample3();

        Nested sample3(SampleBeanFluentJackson3 b);

        Nested date(Date d);

        Date date();
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY,
            property = "@type")
    @JsonSubTypes({ @JsonSubTypes.Type(value = Cat.class, name = "cat"),
            @JsonSubTypes.Type(value = Dog.class, name = "dog") })
    public static interface Animal extends Jackson3Support {
    }

    public static interface Cat extends Animal {
        String name();

        Cat name(String n);

        int lives();

        Cat lives(int l);
    }

    public static interface Dog extends Animal {
        String name();

        Dog name(String n);
    }

    public static interface Owner extends Jackson3Support {
        String name();

        Owner name(String n);

        Animal pet();

        Owner pet(Animal a);
    }

    public static interface BothJacksonVersions extends Jackson2Support, Jackson3Support {
        String name();

        BothJacksonVersions name(String n);

        int age();

        BothJacksonVersions age(int a);
    }

    @Before
    public void createObjectMappers() {
        this.jackson3Classic = this.createObjectMapper(factoryClassic);
        this.jackson3Fluent = this.createObjectMapper(factoryFluent);
    }

    private ObjectMapper createObjectMapper(IBeanFactory factory) {
        return JsonMapper.builder().addModule(new Jackson3ModuleForIBeans(factory)).build();
    }

    @Test
    public void testPrimitivesTestValuesIBeanRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = this.factoryClassic.create(PrimitivesBeanClassicJackson3.class)
                .fillWithTestValues();
        json = this.jackson3Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson3Classic.readValue(json, PrimitivesBeanClassicImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.jackson3Classic.readValue(json, PrimitivesBeanClassicJackson3.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesTestValuesClassRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = new PrimitivesBeanClassicImpl().fillWithTestValues();
        json = this.jackson3Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson3Classic.readValue(json, PrimitivesBeanClassicJackson3.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesNullValuesIBeanRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = this.factoryClassic.create(PrimitivesBeanClassicJackson3.class)
                .fillWithNullValues();
        json = this.jackson3Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson3Classic.readValue(json, PrimitivesBeanClassicImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.jackson3Classic.readValue(json, PrimitivesBeanClassicJackson3.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesNullValuesClassRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = new PrimitivesBeanClassicImpl().fillWithNullValues();
        json = this.jackson3Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson3Classic.readValue(json, PrimitivesBeanClassicJackson3.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testFluentStyleTestValues() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanFluent root = this.factoryFluent.create(SampleBeanFluentJackson3.class)
                .fillWithTestValues().self(null);
        json = this.jackson3Fluent.writeValueAsString(root);
        assertThat(json).contains("\"booleanPrimitive\":true");
        // Jackson 3 writes dates as ISO-8601 strings by default
        assertThat(json).contains("\"date\":\"1970-01-01T00:00:00.000");
        assertThat(json).contains("\"intObject\":2147483647");
        assertThat(json).contains("self\":null");
        assertThat(json).contains("\"string\":\"dummy 2134452\"");
        SampleBeanFluent copy = this.jackson3Fluent.readValue(json, SampleBeanFluentJackson3.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testFluentStyleNullValues() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanFluent root =
                this.factoryFluent.create(SampleBeanFluentJackson3.class).fillWithNullValues();
        json = this.jackson3Fluent.writeValueAsString(root);
        assertThat(json).contains("\"booleanPrimitive\":false");
        assertThat(json).contains("\"date\":null");
        assertThat(json).contains("\"intObject\":0");
        assertThat(json).contains("self\":null");
        assertThat(json).contains("\"string\":null");
        SampleBeanFluent copy = this.jackson3Fluent.readValue(json, SampleBeanFluentJackson3.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testNested() throws Exception {
        final boolean requireNestedObjectsSame = false;
        final Date now = new Date(System.currentTimeMillis() / 1000 * 1000);
        String json;
        Nested root = this.factoryFluent.create(Nested.class).date(now)
                .sample1(this.factoryFluent.create(SampleBeanFluentJackson3.class))
                .sample3(this.factoryFluent.create(SampleBeanFluentJackson3.class));
        json = this.jackson3Fluent.writeValueAsString(root);
        Nested copy = this.jackson3Fluent.readValue(json, Nested.class);
        BeanTestUtil.assertEqualsBean(Nested.class, BeanStyle.FLUENT, root, copy,
                requireNestedObjectsSame);
    }

    @Test
    public void testPolymorphicRoot() throws Exception {
        Cat cat = this.factoryFluent.create(Cat.class).name("Tom").lives(9);
        String json = this.jackson3Fluent.writerFor(Animal.class).writeValueAsString(cat);
        assertThat(json).isEqualTo("{\"@type\":\"cat\",\"lives\":9,\"name\":\"Tom\"}");

        Animal copy = this.jackson3Fluent.readValue(json, Animal.class);
        assertThat(copy).isInstanceOf(Cat.class).isEqualTo(cat);
    }

    @Test
    public void testPolymorphicTypeIdNotFirst() throws Exception {
        // the type id may appear anywhere in the object
        Animal copy = this.jackson3Fluent
                .readValue("{\"lives\":7,\"@type\":\"cat\",\"name\":\"Tom\"}", Animal.class);
        assertThat(copy)
                .isEqualTo(this.factoryFluent.create(Cat.class).name("Tom").lives(7));
    }

    @Test
    public void testPolymorphicProperty() throws Exception {
        Owner owner = this.factoryFluent.create(Owner.class).name("Jon")
                .pet(this.factoryFluent.create(Dog.class).name("Odie"));
        String json = this.jackson3Fluent.writeValueAsString(owner);
        assertThat(json).contains("\"pet\":{\"@type\":\"dog\",\"name\":\"Odie\"}");

        Owner copy = this.jackson3Fluent.readValue(json, Owner.class);
        assertThat(copy.pet()).isInstanceOf(Dog.class);
        assertThat(copy).isEqualTo(owner);
    }

    @Test
    public void testUnknownPropertyIsRejected() {
        assertThatThrownBy(() -> this.jackson3Fluent
                .readValue("{\"name\":\"Tom\",\"color\":\"grey\"}", BothJacksonVersions.class))
                        .hasStackTraceContaining("unknown property")
                        .hasStackTraceContaining("color");
    }

    @Test
    public void testNoJsonObjectIsRejected() {
        assertThatThrownBy(
                () -> this.jackson3Fluent.readValue("[1,2]", BothJacksonVersions.class))
                        .isInstanceOf(tools.jackson.core.JacksonException.class);
    }

    @Test
    public void testEmptyObject() throws Exception {
        BothJacksonVersions copy = this.jackson3Fluent.readValue("{}", BothJacksonVersions.class);
        assertThat(copy).isEqualTo(this.factoryFluent.create(BothJacksonVersions.class));
    }

    @Test
    public void testBeanSupportingJackson2AndJackson3() throws Exception {
        BothJacksonVersions bean =
                this.factoryFluent.create(BothJacksonVersions.class).name("John").age(42);
        com.fasterxml.jackson.databind.ObjectMapper jackson2 =
                new com.fasterxml.jackson.databind.ObjectMapper()
                        .registerModule(new Jackson2ModuleForIBeans(this.factoryFluent));

        String json3 = this.jackson3Fluent.writeValueAsString(bean);
        String json2 = jackson2.writeValueAsString(bean);
        assertThat(json3).isEqualTo("{\"age\":42,\"name\":\"John\"}");
        assertThat(json2).isEqualTo(json3);

        assertThat(this.jackson3Fluent.readValue(json2, BothJacksonVersions.class))
                .isEqualTo(bean);
        assertThat(jackson2.readValue(json3, BothJacksonVersions.class)).isEqualTo(bean);
    }
}
