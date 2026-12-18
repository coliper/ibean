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

package org.coliper.ibean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;

import org.junit.Test;

/**
 * Gson and Jackson are optional dependencies: IBean must work without them as
 * long as the JSON extension interfaces are not used.
 */
public class OptionalJsonDependenciesTest {

    private static URL toUrl(String path) {
        try {
            return new File(path).toURI().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException(path, e);
        }
    }

    @Test
    public void testBeansWorkWithoutGsonAndJackson() throws Exception {
        final URL[] classpathWithoutJson = Arrays
                .stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .filter(p -> !p.contains("gson") && !p.contains("jackson"))
                .map(OptionalJsonDependenciesTest::toUrl)
                .toArray(URL[]::new);

        try (URLClassLoader loader =
                new URLClassLoader(classpathWithoutJson, ClassLoader.getPlatformClassLoader())) {
            assertThatThrownBy(() -> loader.loadClass("com.google.gson.Gson"))
                    .isInstanceOf(ClassNotFoundException.class);
            assertThatThrownBy(
                    () -> loader.loadClass("com.fasterxml.jackson.databind.ObjectMapper"))
                    .isInstanceOf(ClassNotFoundException.class);

            final Class<?> scenarioClass = loader.loadClass(NoJsonLibrariesScenario.class.getName());
            assertThat(scenarioClass).isNotSameAs(NoJsonLibrariesScenario.class);
            final Runnable scenario =
                    (Runnable) scenarioClass.getDeclaredConstructor().newInstance();
            scenario.run();
        }
    }
}
