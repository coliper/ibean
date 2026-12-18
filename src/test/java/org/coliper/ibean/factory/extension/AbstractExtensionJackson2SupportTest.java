package org.coliper.ibean.factory.extension;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Date;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.BeanTestUtil;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.PrimitivesBeanClassic;
import org.coliper.ibean.PrimitivesBeanClassicImpl;
import org.coliper.ibean.SampleBeanModern;
import org.coliper.ibean.extension.Jackson2ModuleForIBeans;
import org.coliper.ibean.extension.Jackson2Support;
import org.coliper.ibean.factory.AbstractFactoryTest;
import org.junit.Before;
import org.junit.Test;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;

public abstract class AbstractExtensionJackson2SupportTest extends AbstractFactoryTest {

    private ObjectMapper jackson2Classic;
    private ObjectMapper jackson2Modern;

    public static interface PrimitivesBeanClassicJackson2
            extends PrimitivesBeanClassic, Jackson2Support {
    }

    public static interface SampleBeanModernJackson2 extends SampleBeanModern, Jackson2Support {
    }

    public static interface Nested extends Jackson2Support {
        SampleBeanModernJackson2 sample1();

        Nested sample1(SampleBeanModernJackson2 b);

        SampleBeanModernJackson2 sample2();

        Nested sample2(SampleBeanModernJackson2 b);

        SampleBeanModernJackson2 sample3();

        Nested sample3(SampleBeanModernJackson2 b);

        Nested date(Date d);

        Date date();
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY,
            property = "@type")
    @JsonSubTypes({ @JsonSubTypes.Type(value = Cat.class, name = "cat"),
            @JsonSubTypes.Type(value = Dog.class, name = "dog") })
    public static interface Animal extends Jackson2Support {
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

    public static interface Owner extends Jackson2Support {
        String name();

        Owner name(String n);

        Animal pet();

        Owner pet(Animal a);
    }

    @Before
    public void createObjectMappers() {
        this.jackson2Classic = this.createObjectMapper(factoryClassic);
        this.jackson2Modern = this.createObjectMapper(factoryModern);
    }

    private ObjectMapper createObjectMapper(IBeanFactory factory) {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new Jackson2ModuleForIBeans(factory));
        return mapper;
    }

    @Test
    public void testPrimitivesTestValuesIBeanRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = this.factoryClassic.create(PrimitivesBeanClassicJackson2.class)
                .fillWithTestValues();
        json = this.jackson2Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson2Classic.readValue(json, PrimitivesBeanClassicImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.jackson2Classic.readValue(json, PrimitivesBeanClassicJackson2.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesTestValuesClassRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = new PrimitivesBeanClassicImpl().fillWithTestValues();
        json = this.jackson2Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson2Classic.readValue(json, PrimitivesBeanClassicJackson2.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesNullValuesIBeanRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = this.factoryClassic.create(PrimitivesBeanClassicJackson2.class)
                .fillWithNullValues();
        json = this.jackson2Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson2Classic.readValue(json, PrimitivesBeanClassicImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.jackson2Classic.readValue(json, PrimitivesBeanClassicJackson2.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesNullValuesClassRoot() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = new PrimitivesBeanClassicImpl().fillWithNullValues();
        json = this.jackson2Classic.writeValueAsString(root);
        PrimitivesBeanClassic copy =
                this.jackson2Classic.readValue(json, PrimitivesBeanClassicJackson2.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testModernStyleTestValues() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanModern root = this.factoryModern.create(SampleBeanModernJackson2.class)
                .fillWithTestValues().self(null);
        json = this.jackson2Modern.writeValueAsString(root);
        assertThat(json).contains("\"booleanPrimitive\":true");
        assertThat(json).contains("\"date\":0");
        assertThat(json).contains("\"intObject\":2147483647");
        assertThat(json).contains("self\":null");
        assertThat(json).contains("\"string\":\"dummy 2134452\"");
        SampleBeanModern copy = this.jackson2Modern.readValue(json, SampleBeanModernJackson2.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testModernStyleNullValues() throws Exception {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanModern root =
                this.factoryModern.create(SampleBeanModernJackson2.class).fillWithNullValues();
        json = this.jackson2Modern.writeValueAsString(root);
        assertThat(json).contains("\"booleanPrimitive\":false");
        assertThat(json).contains("\"date\":null");
        assertThat(json).contains("\"intObject\":0");
        assertThat(json).contains("self\":null");
        assertThat(json).contains("\"string\":null");
        SampleBeanModern copy = this.jackson2Modern.readValue(json, SampleBeanModernJackson2.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testNested() throws Exception {
        final boolean requireNestedObjectsSame = false;
        final Date now = new Date(System.currentTimeMillis() / 1000 * 1000);
        String json;
        Nested root = this.factoryModern.create(Nested.class).date(now)
                .sample1(this.factoryModern.create(SampleBeanModernJackson2.class))
                .sample3(this.factoryModern.create(SampleBeanModernJackson2.class));
        json = this.jackson2Modern.writeValueAsString(root);
        Nested copy = this.jackson2Modern.readValue(json, Nested.class);
        BeanTestUtil.assertEqualsBean(Nested.class, BeanStyle.MODERN, root, copy,
                requireNestedObjectsSame);
    }

    @Test
    public void testPolymorphicRoot() throws Exception {
        Cat cat = this.factoryModern.create(Cat.class).name("Tom").lives(9);
        String json = this.jackson2Modern.writerFor(Animal.class).writeValueAsString(cat);
        assertThat(json).isEqualTo("{\"@type\":\"cat\",\"lives\":9,\"name\":\"Tom\"}");

        Animal copy = this.jackson2Modern.readValue(json, Animal.class);
        assertThat(copy).isInstanceOf(Cat.class).isEqualTo(cat);
    }

    @Test
    public void testPolymorphicTypeIdNotFirst() throws Exception {
        // the type id may appear anywhere in the object
        Animal copy = this.jackson2Modern
                .readValue("{\"lives\":7,\"@type\":\"cat\",\"name\":\"Tom\"}", Animal.class);
        assertThat(copy)
                .isEqualTo(this.factoryModern.create(Cat.class).name("Tom").lives(7));
    }

    @Test
    public void testPolymorphicProperty() throws Exception {
        Owner owner = this.factoryModern.create(Owner.class).name("Jon")
                .pet(this.factoryModern.create(Dog.class).name("Odie"));
        String json = this.jackson2Modern.writeValueAsString(owner);
        assertThat(json).contains("\"pet\":{\"@type\":\"dog\",\"name\":\"Odie\"}");

        Owner copy = this.jackson2Modern.readValue(json, Owner.class);
        assertThat(copy.pet()).isInstanceOf(Dog.class);
        assertThat(copy).isEqualTo(owner);
    }

    @Test
    public void testEmptyObject() throws Exception {
        Owner copy = this.jackson2Modern.readValue("{}", Owner.class);
        assertThat(copy).isEqualTo(this.factoryModern.create(Owner.class));
    }
}
