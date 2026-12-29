package org.coliper.ibean.factory.extension;

import java.util.Date;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.BeanTestUtil;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.PrimitivesBeanClassic;
import org.coliper.ibean.PrimitivesBeanClassicImpl;
import org.coliper.ibean.SampleBeanFluent;
import org.coliper.ibean.SampleBeanFluentImpl;
import org.coliper.ibean.extension.GsonSerializerDeserializerForIBeans;
import org.coliper.ibean.extension.GsonSupport;
import org.coliper.ibean.factory.AbstractFactoryTest;
import org.junit.Before;
import org.junit.Test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public abstract class AbstractExtensionGsonSupportTest extends AbstractFactoryTest {

    private Gson gsonClassic;
    private Gson gsonFluent;

    public static interface PrimitivesBeanClassicGson extends PrimitivesBeanClassic, GsonSupport {
    }

    public static interface SampleBeanFluentGson extends SampleBeanFluent, GsonSupport {
    }

    public static interface Nested extends GsonSupport {
        SampleBeanFluentGson sample1();

        Nested sample1(SampleBeanFluentGson b);

        SampleBeanFluentGson sample2();

        Nested sample2(SampleBeanFluentGson b);

        SampleBeanFluentGson sample3();

        Nested sample3(SampleBeanFluentGson b);

        Nested date(Date d);

        Date date();
    }

    @Before
    public void initGson() {
        this.gsonClassic = new GsonBuilder().registerTypeHierarchyAdapter(GsonSupport.class,
                new GsonSerializerDeserializerForIBeans(factoryClassic)).create();
        this.gsonFluent = new GsonBuilder().registerTypeHierarchyAdapter(GsonSupport.class,
                new GsonSerializerDeserializerForIBeans(factoryFluent)).create();
    }

    protected abstract IBeanFactory createBeanFactory(final BeanStyle beanStyle);

    @Test
    public void testPrimitivesTestValuesIBeanRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root =
                this.factoryClassic.create(PrimitivesBeanClassicGson.class).fillWithTestValues();
        json = this.gsonClassic.toJson(root);
        PrimitivesBeanClassic copy =
                this.gsonClassic.fromJson(json, PrimitivesBeanClassicImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.gsonClassic.fromJson(json, PrimitivesBeanClassicGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesTestValuesClassRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = new PrimitivesBeanClassicImpl().fillWithTestValues();
        json = this.gsonClassic.toJson(root);
        PrimitivesBeanClassic copy =
                this.gsonClassic.fromJson(json, PrimitivesBeanClassicGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesNullValuesIBeanRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root =
                this.factoryClassic.create(PrimitivesBeanClassicGson.class).fillWithNullValues();
        json = this.gsonClassic.toJson(root);
        PrimitivesBeanClassic copy =
                this.gsonClassic.fromJson(json, PrimitivesBeanClassicImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.gsonClassic.fromJson(json, PrimitivesBeanClassicGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testPrimitivesNullValuesClassRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        PrimitivesBeanClassic root = new PrimitivesBeanClassicImpl().fillWithNullValues();
        json = this.gsonClassic.toJson(root);
        PrimitivesBeanClassic copy =
                this.gsonClassic.fromJson(json, PrimitivesBeanClassicGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testFluentStyleTestValuesIBeanRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanFluent root = this.factoryFluent.create(SampleBeanFluentGson.class)
                .fillWithTestValues().self(null);
        json = this.gsonFluent.toJson(root);
        SampleBeanFluent copy = this.gsonFluent.fromJson(json, SampleBeanFluentImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.gsonFluent.fromJson(json, SampleBeanFluentGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testFluentStyleTestValuesClassRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanFluent root = new SampleBeanFluentImpl().fillWithTestValues().self(null);
        json = this.gsonFluent.toJson(root);
        SampleBeanFluent copy = this.gsonFluent.fromJson(json, SampleBeanFluentGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testFluentStyleNullValuesIBeanRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanFluent root =
                this.factoryFluent.create(SampleBeanFluentGson.class).fillWithNullValues();
        json = this.gsonFluent.toJson(root);
        SampleBeanFluent copy = this.gsonFluent.fromJson(json, SampleBeanFluentImpl.class);
        copy.assertEqual(root, requireNestedObjectsSame);
        copy = this.gsonFluent.fromJson(json, SampleBeanFluentGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testFluentStyleNullValuesClassRoot() {
        final boolean requireNestedObjectsSame = false;
        String json;
        SampleBeanFluent root = new SampleBeanFluentImpl().fillWithNullValues();
        json = this.gsonFluent.toJson(root);
        SampleBeanFluent copy = this.gsonFluent.fromJson(json, SampleBeanFluentGson.class);
        copy.assertEqual(root, requireNestedObjectsSame);
    }

    @Test
    public void testNested() {
        final boolean requireNestedObjectsSame = false;
        final Date now = new Date(System.currentTimeMillis() / 1000 * 1000);
        String json;
        Nested root = this.factoryFluent.create(Nested.class).date(now)
                .sample1(this.factoryFluent.create(SampleBeanFluentGson.class))
                .sample3(this.factoryFluent.create(SampleBeanFluentGson.class));
        json = this.gsonFluent.toJson(root);
        Nested copy = this.gsonFluent.fromJson(json, Nested.class);
        BeanTestUtil.assertEqualsBean(Nested.class, BeanStyle.FLUENT, root, copy,
                requireNestedObjectsSame);
    }
}
