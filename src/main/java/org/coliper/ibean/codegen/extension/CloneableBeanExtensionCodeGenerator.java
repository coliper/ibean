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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;
import org.coliper.ibean.codegen.BeanCodeElements;
import org.coliper.ibean.codegen.CommonCodeSnippets;
import org.coliper.ibean.codegen.ExtensionCodeGenerator;
import org.coliper.ibean.codegen.JavaPoetUtil;
import org.coliper.ibean.extension.CloneableBean;
import org.coliper.ibean.util.CycleGuard;
import org.coliper.ibean.util.DeepCloner;
import org.coliper.ibean.util.ReflectionUtil;

import com.palantir.javapoet.MethodSpec;

/**
 * {@link ExtensionCodeGenerator} for the bean extension interface
 * {@link CloneableBean}.
 * 
 * @author alex@coliper.org
 */
public class CloneableBeanExtensionCodeGenerator implements ExtensionCodeGenerator {

    private final static Method CLONE_METHOD =
            ReflectionUtil.lookupInterfaceMethod(CloneableBean.class, s -> s.clone());
    private final static Method DEEP_CLONE_METHOD =
            ReflectionUtil.lookupInterfaceMethod(CloneableBean.class, s -> s.deepClone());

    @Override
    public List<MethodSpec> createInterfaceMethodImplementations(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        List<MethodSpec> ret = new ArrayList<>();
        ret.add(this.createCloneMethod(beanMeta, beanCodeElements));
        ret.add(this.createDeepCloneMethod(beanMeta, beanCodeElements));
        return ret;
    }

    /*
     * Clones are created with "new" instead of super.clone(): super.clone()
     * would also copy the state of extension interfaces (like the frozen flag or
     * the modification flags, the latter even as an array shared between clone
     * and origin). A new instance has the initial extension state, as it is set
     * up by field initializers. Bean properties are copied directly into the
     * fields of the clone, so no setter logic of any extension is triggered.
     */
    private MethodSpec createCloneMethod(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        MethodSpec.Builder builder = JavaPoetUtil.methodSpecBuilderFromOverride(CLONE_METHOD);
        builder.returns(beanMeta.beanType());
        addNewInstanceCode(builder, beanCodeElements);
        for (IBeanFieldMetaInfo fieldMeta : beanMeta.fieldMetaInfos()) {
            final String fieldName =
                    beanCodeElements.fieldNameFromPropertyName(fieldMeta.fieldName());
            builder.addStatement("clone.$L = this.$L", fieldName, fieldName);
        }
        builder.addStatement("return clone");
        return builder.build();
    }

    private MethodSpec createDeepCloneMethod(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        final MethodSpec.Builder builder =
                JavaPoetUtil.methodSpecBuilderFromOverride(DEEP_CLONE_METHOD);
        builder.returns(beanMeta.beanType());
        // See DeepCloner for the pattern used for cycle detection.
        //@formatter:off
        builder.addStatement("$T.enter()", DeepCloner.class)
                .beginControlFlow("try")
                .addStatement("final Object existing = $T.existingClone(this)", DeepCloner.class)
                .beginControlFlow("if (existing != null)")
                .addStatement("return ($T)existing", beanMeta.beanType())
                .endControlFlow();
        //@formatter:on
        addNewInstanceCode(builder, beanCodeElements);
        builder.addStatement("$T.registerClone(this, clone)", DeepCloner.class);
        for (IBeanFieldMetaInfo fieldMeta : beanMeta.fieldMetaInfos()) {
            final String fieldName =
                    beanCodeElements.fieldNameFromPropertyName(fieldMeta.fieldName());
            addDeepCloneCodeForField(builder, fieldName, fieldMeta.fieldType());
        }
        //@formatter:off
        builder.addStatement("return clone")
                .nextControlFlow("finally")
                .addStatement("$T.exit()", DeepCloner.class)
                .endControlFlow();
        //@formatter:on
        return builder.build();
    }

    private static void addNewInstanceCode(MethodSpec.Builder builder,
            BeanCodeElements beanCodeElements) {
        builder.addStatement("final $L clone = new $L()", beanCodeElements.beanClassName(),
                beanCodeElements.beanClassName());
        builder.addStatement("clone.$L = this.$L", CommonCodeSnippets.FACTORY_FIELD_NAME,
                CommonCodeSnippets.FACTORY_FIELD_NAME);
        if (beanCodeElements.hasCustomExtensions()) {
            // new handler instances for the clone, like for a bean created by
            // the factory
            builder.addStatement("this.$L.initializeClone(clone)",
                    CommonCodeSnippets.CUSTOM_EXTENSIONS_FIELD_NAME);
        }
    }

    private static void addDeepCloneCodeForField(final MethodSpec.Builder builder,
            final String fieldName, Class<?> fieldType) {
        // Values of immutable types (primitives, String, enums, java.time
        // etc.) can be shared. Arrays of primitives are acyclic but mutable, so
        // they still get cloned.
        if (CycleGuard.isAcyclicType(fieldType) && !fieldType.isArray()) {
            builder.addStatement("clone.$L = this.$L", fieldName, fieldName);
            return;
        }
        builder.addStatement("clone.$L = ($T)$T.deepClone(this.$L)", fieldName, fieldType,
                DeepCloner.class, fieldName);
    }

}
