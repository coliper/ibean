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

package org.coliper.ibean.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.coliper.ibean.extension.CloneableBean;
import org.junit.Test;

public class DeepClonerTest {

    // Minimal CloneableBean whose deepClone() and clone() are distinguishable.
    static class Bean implements CloneableBean<Bean> {
        boolean deepCloned;

        @Override
        public Bean clone() {
            return new Bean();
        }

        @Override
        public Bean deepClone() {
            Bean b = new Bean();
            b.deepCloned = true;
            return b;
        }
    }

    @Test
    public void testNullAndImmutableValues() {
        assertThat(DeepCloner.deepClone(null)).isNull();
        String s = "abc";
        assertThat(DeepCloner.deepClone(s)).isSameAs(s);
    }

    @Test
    public void testCloneableBeanIsDeepCloned() {
        Bean orig = new Bean();
        Object clone = DeepCloner.deepClone(orig);
        assertThat(clone).isNotSameAs(orig).isInstanceOf(Bean.class);
        // deepClone(), not the shallow clone(), must have been used
        assertThat(((Bean) clone).deepCloned).isTrue();
    }

    @Test
    public void testCloneableIsCloned() {
        Date date = new Date();
        assertThat(DeepCloner.deepClone(date)).isNotSameAs(date).isEqualTo(date);
        int[] array = { 1, 2, 3 };
        assertThat((int[]) DeepCloner.deepClone(array)).isNotSameAs(array).containsExactly(1, 2, 3);
    }

    @Test
    public void testModifiableCollectionElementsAreDeepCloned() {
        Bean bean = new Bean();
        List<Bean> orig = new ArrayList<>();
        orig.add(bean);
        orig.add(null);

        @SuppressWarnings("unchecked")
        List<Bean> clone = (List<Bean>) DeepCloner.deepClone(orig);

        assertThat(clone).isNotSameAs(orig).hasSize(2);
        assertThat(clone.get(0)).isNotSameAs(bean);
        assertThat(clone.get(0).deepCloned).isTrue();
        assertThat(clone.get(1)).isNull();
        assertThat(orig.get(0)).isSameAs(bean); // original untouched
    }

    @Test
    public void testCollectionContainingItself() {
        List<Object> orig = new ArrayList<>();
        orig.add(orig);

        @SuppressWarnings("unchecked")
        List<Object> clone = (List<Object>) DeepCloner.deepClone(orig);

        assertThat(clone).isNotSameAs(orig);
        assertThat(clone.get(0)).isSameAs(clone);
    }

    @Test
    public void testSharedReferencesAreClonedOnce() {
        Date date = new Date();
        List<Date> orig = new ArrayList<>();
        orig.add(date);
        orig.add(date);

        @SuppressWarnings("unchecked")
        List<Date> clone = (List<Date>) DeepCloner.deepClone(orig);

        assertThat(clone.get(0)).isNotSameAs(date);
        assertThat(clone.get(1)).isSameAs(clone.get(0));
    }

    @Test
    public void testSeparateRunsDoNotShareClones() {
        Date date = new Date();
        assertThat(DeepCloner.deepClone(date)).isNotSameAs(DeepCloner.deepClone(date));
        assertThat(DeepCloner.existingClone(date)).isNull();
    }

    @Test
    public void testExitWithoutEnterFails() {
        assertThatThrownBy(DeepCloner::exit).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> DeepCloner.registerClone("a", "b"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    public void testNonCloneableCollectionIsReturnedAsIs() {
        List<String> unmodifiable = Collections.unmodifiableList(new ArrayList<>());
        assertThat(DeepCloner.deepClone(unmodifiable)).isSameAs(unmodifiable);
    }
}
