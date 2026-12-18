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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

public class CycleGuardTest {

    @Test
    public void testReentryOfSameInstanceAndOperationIsDetected() {
        Object bean = new Object();
        assertThat(CycleGuard.enter(bean, CycleGuard.HASH_CODE)).isTrue();
        try {
            assertThat(CycleGuard.enter(bean, CycleGuard.HASH_CODE)).isFalse();
        } finally {
            CycleGuard.exit();
        }
        // after exit the instance may be entered again
        assertThat(CycleGuard.enter(bean, CycleGuard.HASH_CODE)).isTrue();
        CycleGuard.exit();
    }

    @Test
    public void testDifferentOperationsAndInstancesAreIndependent() {
        Object bean1 = new Object();
        Object bean2 = new Object();
        assertThat(CycleGuard.enter(bean1, CycleGuard.TO_STRING)).isTrue();
        assertThat(CycleGuard.enter(bean1, CycleGuard.HASH_CODE)).isTrue();
        assertThat(CycleGuard.enter(bean2, CycleGuard.HASH_CODE)).isTrue();
        assertThat(CycleGuard.enter(bean1, CycleGuard.HASH_CODE)).isFalse();
        assertThat(CycleGuard.enter(bean1, CycleGuard.TO_STRING)).isFalse();
        CycleGuard.exit();
        CycleGuard.exit();
        CycleGuard.exit();
    }

    @Test
    public void testIdentityNotEqualityIsUsed() {
        // equal but not identical instances must not be mistaken for a cycle
        String s1 = new String("x");
        String s2 = new String("x");
        assertThat(CycleGuard.enter(s1, CycleGuard.EQUALS)).isTrue();
        assertThat(CycleGuard.enter(s2, CycleGuard.EQUALS)).isTrue();
        CycleGuard.exit();
        CycleGuard.exit();
    }

    @Test
    public void testDeepNestingGrowsAndShrinksStack() {
        List<Object> beans = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Object bean = new Object();
            beans.add(bean);
            assertThat(CycleGuard.enter(bean, CycleGuard.EQUALS)).isTrue();
        }
        assertThat(CycleGuard.enter(beans.get(0), CycleGuard.EQUALS)).isFalse();
        assertThat(CycleGuard.enter(beans.get(999), CycleGuard.EQUALS)).isFalse();
        for (int i = 0; i < 1000; i++) {
            CycleGuard.exit();
        }
        // stack is empty and usable again
        assertThat(CycleGuard.enter(beans.get(0), CycleGuard.EQUALS)).isTrue();
        CycleGuard.exit();
    }

    @Test
    public void testExitWithoutEnterFails() {
        assertThatThrownBy(CycleGuard::exit).isInstanceOf(IllegalStateException.class);
    }

    @Test
    public void testIsAcyclicType() {
        assertThat(CycleGuard.isAcyclicType(int.class)).isTrue();
        assertThat(CycleGuard.isAcyclicType(Integer.class)).isTrue();
        assertThat(CycleGuard.isAcyclicType(String.class)).isTrue();
        assertThat(CycleGuard.isAcyclicType(TimeUnit.class)).isTrue();
        assertThat(CycleGuard.isAcyclicType(BigDecimal.class)).isTrue();
        assertThat(CycleGuard.isAcyclicType(LocalDate.class)).isTrue();
        assertThat(CycleGuard.isAcyclicType(byte[].class)).isTrue();

        assertThat(CycleGuard.isAcyclicType(Object.class)).isFalse();
        assertThat(CycleGuard.isAcyclicType(List.class)).isFalse();
        assertThat(CycleGuard.isAcyclicType(Object[].class)).isFalse();
        assertThat(CycleGuard.isAcyclicType(Runnable.class)).isFalse();
    }
}
