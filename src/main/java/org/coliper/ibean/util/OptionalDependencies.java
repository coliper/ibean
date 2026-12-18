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

/**
 * Detects which optional libraries are available at runtime. Gson, Jackson 2
 * and Jackson 3 are optional dependencies of <em>IBean</em>: the related
 * extension interfaces {@link org.coliper.ibean.extension.GsonSupport},
 * {@link org.coliper.ibean.extension.Jackson2Support} and
 * {@link org.coliper.ibean.extension.Jackson3Support} are only supported if the
 * respective library is on the classpath.
 * <p>
 * Used internally by the bean factories, not meant to be used otherwise.
 */
public final class OptionalDependencies {

    private static final boolean GSON_AVAILABLE = isClassAvailable("com.google.gson.Gson");

    private static final boolean JACKSON2_AVAILABLE =
            isClassAvailable("com.fasterxml.jackson.core.JsonParser")
                    && isClassAvailable("com.fasterxml.jackson.databind.ObjectMapper");

    private static final boolean JACKSON3_AVAILABLE =
            isClassAvailable("tools.jackson.core.JsonParser")
                    && isClassAvailable("tools.jackson.databind.ObjectMapper");

    private OptionalDependencies() {
    }

    /**
     * @return {@code true} if Jackson 3 (core and databind) is available, which
     *         is required for {@link org.coliper.ibean.extension.Jackson3Support}
     */
    public static boolean isJackson3Available() {
        return JACKSON3_AVAILABLE;
    }

    /**
     * @return {@code true} if Gson is available, which is required for
     *         {@link org.coliper.ibean.extension.GsonSupport}
     */
    public static boolean isGsonAvailable() {
        return GSON_AVAILABLE;
    }

    /**
     * @return {@code true} if Jackson 2 (core and databind) is available, which
     *         is required for {@link org.coliper.ibean.extension.Jackson2Support}
     */
    public static boolean isJackson2Available() {
        return JACKSON2_AVAILABLE;
    }

    /**
     * Checks if a built-in extension interface can not be supported because a
     * library it requires is missing. The check uses the interface name so that
     * it does not need to load the interface.
     *
     * @param extensionInterfaceName
     *            the full class name of a built-in extension interface
     * @return the name of the missing library or {@code null} if nothing is
     *         missing
     */
    public static String missingLibraryFor(String extensionInterfaceName) {
        if ("org.coliper.ibean.extension.GsonSupport".equals(extensionInterfaceName)
                && !GSON_AVAILABLE) {
            return "Gson (com.google.code.gson:gson)";
        }
        if ("org.coliper.ibean.extension.Jackson2Support".equals(extensionInterfaceName)
                && !JACKSON2_AVAILABLE) {
            return "Jackson 2 (com.fasterxml.jackson.core:jackson-databind)";
        }
        if ("org.coliper.ibean.extension.Jackson3Support".equals(extensionInterfaceName)
                && !JACKSON3_AVAILABLE) {
            return "Jackson 3 (tools.jackson.core:jackson-databind)";
        }
        return null;
    }

    private static boolean isClassAvailable(String className) {
        try {
            Class.forName(className, false, OptionalDependencies.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
