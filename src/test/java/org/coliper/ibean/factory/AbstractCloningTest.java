/**
 * 
 */
package org.coliper.ibean.factory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.BeanTestUtil;
import org.coliper.ibean.EmptyBean;
import org.coliper.ibean.PrimitivesBeanClassic;
import org.coliper.ibean.PrimitivesBeanClassicImpl;
import org.coliper.ibean.SampleBeanClassic;
import org.coliper.ibean.SampleBeanClassicImpl;
import org.coliper.ibean.extension.CloneableBean;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.ModificationAware;
import org.junit.Test;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;

public abstract class AbstractCloningTest extends AbstractFactoryTest {

    public static interface EmptyBeanCloneable
            extends EmptyBean, CloneableBean<EmptyBeanCloneable> {
    }

    @Test
    public void testEmptyBean() throws Exception {
        EmptyBeanCloneable bean = this.factory.create(EmptyBeanCloneable.class);
        EmptyBeanCloneable clone = bean.clone();
        assertThat(clone).isNotNull();
    }

    public static interface SampleBeanClassicCloneable
            extends SampleBeanClassic, CloneableBean<SampleBeanClassicCloneable> {
    }

    @Test
    public void testSampleBeanClassic() throws Exception {
        SampleBeanClassic expected = new SampleBeanClassicImpl().fillWithTestValues();
        SampleBeanClassicCloneable bean = this.factory.create(SampleBeanClassicCloneable.class);
        expected.copyTo(bean);
        SampleBeanClassic clone = bean.clone();
        BeanTestUtil.assertEqualsBean(SampleBeanClassic.class, BeanStyle.CLASSIC, expected, clone);
        clone.setString("slkdfjfff");
        assertThat(clone.getString()).isEqualTo("slkdfjfff");
    }

    public static interface PrimitivesBeanClassicCloneable
            extends PrimitivesBeanClassic, CloneableBean<PrimitivesBeanClassicCloneable> {
    }

    @Test
    public void testPrimitivesBeanClassic() throws Exception {
        PrimitivesBeanClassic expected = new PrimitivesBeanClassicImpl().fillWithTestValues();
        PrimitivesBeanClassicCloneable bean =
                this.factory.create(PrimitivesBeanClassicCloneable.class);
        expected.copyTo(bean);
        PrimitivesBeanClassic clone = bean.clone();
        BeanTestUtil.assertEqualsBean(PrimitivesBeanClassic.class, BeanStyle.CLASSIC, expected,
                clone);
        clone.setIntPrimitive(-77);
        assertThat(clone.getIntPrimitive()).isEqualTo(-77);
    }

    public static interface NestedBean extends CloneableBean<NestedBean> {
        SampleBeanClassicCloneable getSample();

        void setSample(SampleBeanClassicCloneable s);

        List<PrimitivesBeanClassicCloneable> getList();

        void setList(List<PrimitivesBeanClassicCloneable> l);
    }

    @Test
    public void testDeepClone() throws Exception {
        NestedBean nestedOrig = this.factory.create(NestedBean.class);
        PrimitivesBeanClassicCloneable prim1Orig =
                this.factory.create(PrimitivesBeanClassicCloneable.class);
        new PrimitivesBeanClassicImpl().fillWithTestValues().copyTo(prim1Orig);
        PrimitivesBeanClassicCloneable prim2Orig =
                this.factory.create(PrimitivesBeanClassicCloneable.class);
        new PrimitivesBeanClassicImpl().fillWithNullValues().copyTo(prim2Orig);
        SampleBeanClassicCloneable smplOrig = this.factory.create(SampleBeanClassicCloneable.class);
        new SampleBeanClassicImpl().fillWithTestValues().copyTo(smplOrig);
        nestedOrig.setSample(smplOrig);
        nestedOrig.setList(Lists.newArrayList(prim1Orig, null, prim2Orig));

        NestedBean nestedCopy = nestedOrig.deepClone();

        assertThat(nestedCopy).isNotNull();
        assertThat(nestedCopy).isNotSameAs(nestedOrig);
        assertThat(nestedCopy.getSample()).isNotSameAs(nestedOrig.getSample());
        assertThat(nestedCopy.getSample()).isEqualTo(nestedOrig.getSample());
        assertThat(nestedCopy.getList()).isNotSameAs(nestedOrig.getList());
        assertThat(nestedCopy.getList()).isEqualTo(nestedOrig.getList());
        for (int i = 0; i < nestedOrig.getList().size(); i++) {
            if (nestedOrig.getList().get(i) != null) {
                assertThat(nestedCopy.getList().get(i)).isNotSameAs(nestedOrig.getList().get(i));
                assertThat(nestedCopy.getList().get(i)).isEqualTo(nestedOrig.getList().get(i));
            } else {
                assertThat(nestedCopy.getList().get(i)).isNull();
            }
        }
    }

    @Test
    public void testDeepCloneWithImmutableList() throws Exception {
        NestedBean nestedOrig = this.factory.create(NestedBean.class);
        PrimitivesBeanClassicCloneable prim1Orig =
                this.factory.create(PrimitivesBeanClassicCloneable.class);
        nestedOrig.setList(ImmutableList.of(prim1Orig));

        NestedBean nestedCopy = nestedOrig.deepClone();

        assertThat(nestedCopy).isNotNull();
        assertThat(nestedCopy).isNotSameAs(nestedOrig);
        assertThat(nestedCopy.getList()).isSameAs(nestedOrig.getList());
    }

    public static interface TreeNode extends CloneableBean<TreeNode> {
        String getName();

        void setName(String n);

        TreeNode getChild();

        void setChild(TreeNode c);

        List<TreeNode> getNodes();

        void setNodes(List<TreeNode> n);
    }

    private TreeNode node(String name) {
        TreeNode node = this.factory.create(TreeNode.class);
        node.setName(name);
        return node;
    }

    @Test
    public void testDeepCloneClonesNestedBeansDeeply() {
        TreeNode parent = node("parent");
        TreeNode child = node("child");
        TreeNode grandChild = node("grandChild");
        parent.setChild(child);
        child.setNodes(Lists.newArrayList(grandChild));

        TreeNode copy = parent.deepClone();

        // a shallow clone of the child would share the child's list
        assertThat(copy.getChild()).isNotSameAs(child);
        assertThat(copy.getChild().getName()).isEqualTo("child");
        assertThat(copy.getChild().getNodes()).isNotSameAs(child.getNodes());
        assertThat(copy.getChild().getNodes().get(0)).isNotSameAs(grandChild);
        assertThat(copy.getChild().getNodes().get(0).getName()).isEqualTo("grandChild");
    }

    @Test
    public void testDeepCloneWithSelfReference() {
        TreeNode node = node("self");
        node.setChild(node);

        TreeNode copy = node.deepClone();

        assertThat(copy).isNotSameAs(node);
        assertThat(copy.getChild()).isSameAs(copy);
    }

    @Test
    public void testDeepCloneWithTwoBeanCycle() {
        TreeNode a = node("a");
        TreeNode b = node("b");
        a.setChild(b);
        b.setChild(a);

        TreeNode copyA = a.deepClone();
        TreeNode copyB = copyA.getChild();

        assertThat(copyB).isNotSameAs(b);
        assertThat(copyB.getName()).isEqualTo("b");
        assertThat(copyB.getChild()).isSameAs(copyA);
    }

    @Test
    public void testDeepCloneWithCycleThroughCollection() {
        TreeNode parent = node("parent");
        TreeNode child = node("child");
        parent.setNodes(Lists.newArrayList(child));
        child.setChild(parent);

        TreeNode copy = parent.deepClone();

        TreeNode copiedChild = copy.getNodes().get(0);
        assertThat(copiedChild).isNotSameAs(child);
        assertThat(copiedChild.getChild()).isSameAs(copy);
    }

    @Test
    public void testDeepClonePreservesSharedReferences() {
        TreeNode parent = node("parent");
        TreeNode shared = node("shared");
        parent.setChild(shared);
        parent.setNodes(Lists.newArrayList(shared, shared));

        TreeNode copy = parent.deepClone();

        assertThat(copy.getChild()).isNotSameAs(shared);
        assertThat(copy.getNodes().get(0)).isSameAs(copy.getChild());
        assertThat(copy.getNodes().get(1)).isSameAs(copy.getChild());
    }

    @Test
    public void testRepeatedDeepCloneCreatesNewCopies() {
        TreeNode parent = node("parent");
        parent.setChild(node("child"));

        TreeNode copy1 = parent.deepClone();
        TreeNode copy2 = parent.deepClone();

        // clones of a previous deepClone() call must not be reused
        assertThat(copy2).isNotSameAs(copy1);
        assertThat(copy2.getChild()).isNotSameAs(copy1.getChild());
    }

    public static interface ModificationAwareCloneable
            extends CloneableBean<ModificationAwareCloneable>, ModificationAware {
        String getName();

        void setName(String n);
    }

    @Test
    public void testCloneHasInitialModificationState() {
        ModificationAwareCloneable bean = this.factory.create(ModificationAwareCloneable.class);
        bean.setName("orig");
        assertThat(bean.isModified()).isTrue();

        for (ModificationAwareCloneable clone : Arrays.asList(bean.clone(), bean.deepClone())) {
            assertThat(clone.getName()).isEqualTo("orig");
            assertThat(clone.isModified()).isFalse();
        }
    }

    @Test
    public void testCloneDoesNotShareModificationStateWithOrigin() {
        ModificationAwareCloneable bean = this.factory.create(ModificationAwareCloneable.class);
        bean.setName("orig");
        bean.resetModified();

        ModificationAwareCloneable clone = bean.clone();
        clone.setName("changed");
        ModificationAwareCloneable deepClone = bean.deepClone();
        deepClone.setName("changed");

        assertThat(clone.isModified()).isTrue();
        assertThat(deepClone.isModified()).isTrue();
        assertThat(bean.isModified()).isFalse();
        assertThat(bean.getName()).isEqualTo("orig");
    }

    public static interface FreezableCloneable
            extends CloneableBean<FreezableCloneable>, Freezable<FreezableCloneable> {
        String getName();

        void setName(String n);
    }

    @Test
    public void testCloneOfFrozenBeanIsNotFrozen() {
        FreezableCloneable bean = this.factory.create(FreezableCloneable.class);
        bean.setName("orig");
        bean.freeze();

        for (FreezableCloneable clone : Arrays.asList(bean.clone(), bean.deepClone())) {
            assertThat(clone.isFrozen()).isFalse();
            assertThat(clone.getName()).isEqualTo("orig");
            clone.setName("changed");
            assertThat(clone.getName()).isEqualTo("changed");
        }
        assertThat(bean.isFrozen()).isTrue();
        assertThat(bean.getName()).isEqualTo("orig");
    }
}
