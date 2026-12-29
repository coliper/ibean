/**
 * 
 */
package org.coliper.ibean.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertNotNull;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.BeanTestUtil;
import org.coliper.ibean.EmptyBean;
import org.coliper.ibean.EmptyBeanImpl;
import org.coliper.ibean.PrimitivesBeanClassic;
import org.coliper.ibean.PrimitivesBeanClassicImpl;
import org.coliper.ibean.SampleBeanClassic;
import org.coliper.ibean.SampleBeanClassicImpl;
import org.coliper.ibean.SampleBeanFluent;
import org.coliper.ibean.SampleBeanFluentImpl;
import org.junit.Test;

public abstract class AbstractBeanSetterGetterTest extends AbstractFactoryTest {

    @Test
    public void testEmptyBeanDefaultValues() {
        EmptyBeanImpl expected = new EmptyBeanImpl();
        EmptyBean bean = this.factory.create(EmptyBean.class);
        BeanTestUtil.assertEqualsBean(EmptyBean.class, BeanStyle.CLASSIC, expected, bean);
    }

    @Test
    public void testPrimitivesBeanClassicDefaultValues() {
        PrimitivesBeanClassicImpl expected = new PrimitivesBeanClassicImpl();
        PrimitivesBeanClassic bean = this.factory.create(PrimitivesBeanClassic.class);
        BeanTestUtil.assertEqualsBean(PrimitivesBeanClassic.class, BeanStyle.CLASSIC, expected,
                bean);
    }

    @Test
    public void testSampleBeanClassicDefaultValues() {
        SampleBeanClassicImpl expected = new SampleBeanClassicImpl();
        SampleBeanClassic bean = this.factory.create(SampleBeanClassic.class);
        BeanTestUtil.assertEqualsBean(SampleBeanClassic.class, BeanStyle.CLASSIC, expected, bean);
    }

    @Test
    public void testSampleBeanFluentDefaultValues() {
        SampleBeanFluentImpl expected = new SampleBeanFluentImpl();
        SampleBeanFluent bean = this.factoryFluent.create(SampleBeanFluent.class);
        BeanTestUtil.assertEqualsBean(SampleBeanFluent.class, BeanStyle.FLUENT, expected, bean);
    }

    @Test
    public void testSampleBeanClassicWithValues() throws Exception {
        SampleBeanClassic expected = new SampleBeanClassicImpl().fillWithTestValues();
        SampleBeanClassic bean = this.factory.create(SampleBeanClassic.class);
        assertNotNull(bean);

        expected.copyTo(bean);
        BeanTestUtil.assertEqualsBean(SampleBeanClassic.class, BeanStyle.CLASSIC, expected, bean);

        expected.fillWithNullValues();
        expected.copyTo(bean);
        BeanTestUtil.assertEqualsBean(SampleBeanClassic.class, BeanStyle.CLASSIC, expected, bean);
    }

    @Test
    public void testSampleBeanFluentWithValues() throws Exception {
        SampleBeanFluent expected = new SampleBeanFluentImpl().fillWithTestValues();
        SampleBeanFluent bean = this.factoryFluent.create(SampleBeanFluent.class);
        assertNotNull(bean);

        expected.copyTo(bean);
        BeanTestUtil.assertEqualsBean(SampleBeanFluent.class, BeanStyle.FLUENT, expected, bean);

        expected.fillWithNullValues();
        expected.copyTo(bean);
        BeanTestUtil.assertEqualsBean(SampleBeanFluent.class, BeanStyle.FLUENT, expected, bean);
    }

    @Test
    public void testPrimitivesBeanClassicWithValues() throws Exception {
        PrimitivesBeanClassic expected = new PrimitivesBeanClassicImpl().fillWithTestValues();
        PrimitivesBeanClassic bean = this.factory.create(PrimitivesBeanClassic.class);
        assertNotNull(bean);

        expected.copyTo(bean);
        BeanTestUtil.assertEqualsBean(PrimitivesBeanClassic.class, BeanStyle.CLASSIC, expected,
                bean);

        expected.fillWithNullValues();
        expected.copyTo(bean);
        BeanTestUtil.assertEqualsBean(PrimitivesBeanClassic.class, BeanStyle.CLASSIC, expected,
                bean);
    }

    @Test
    public void testDefaultMethods() {
        SampleBeanClassic bean = this.factory.create(SampleBeanClassic.class);
        bean.fillWithTestValues();
        assertThat(bean.getString()).isEqualTo(SampleBeanClassic.STRING_DEFAULT_VALUE);
    }
}
