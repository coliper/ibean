package org.coliper.ibean.codegen;

import java.util.Collections;
import java.util.List;

import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.IBeanTypeMetaInfo;

import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.FieldSpec;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeSpec;

/**
 * Generates the code that implements extension interfaces in beans of
 * {@link CodegenIBeanFactory}. The generators of the built-in extension
 * interfaces are found in package {@link org.coliper.ibean.codegen.extension}.
 * All custom extension interfaces of a bean are covered by one internal
 * generator, which creates code that calls their
 * {@link org.coliper.ibean.extension.custom.ExtensionHandler}s.
 * <p>
 * Code is created with <a href="https://github.com/palantir/javapoet">
 * JavaPoet</a>. All methods have default implementations that generate nothing,
 * so a generator only implements what its extension needs.
 * <p>
 * This interface is used internally only. Custom extension interfaces are
 * implemented with an {@link org.coliper.ibean.extension.custom.ExtensionHandler}
 * instead, which works with all factories.
 */
public interface ExtensionCodeGenerator {

    /**
     * An empty code block, returned by the default implementations.
     */
    public static final CodeBlock EMPTY_BLOCK = CodeBlock.of("");

    /**
     * Creates the implementations of the methods of the extension interface.
     *
     * @param beanMeta
     *            meta information of the bean type
     * @param beanCodeElements
     *            names used in the generated bean class
     * @return the methods to add to the bean class
     */
    default List<MethodSpec> createInterfaceMethodImplementations(IBeanTypeMetaInfo<?> beanMeta,
            BeanCodeElements beanCodeElements) {
        return Collections.emptyList();
    }

    /**
     * Creates code inserted into a getter. When it runs, the field value is
     * available in local variable
     * {@value CommonCodeSnippets#TEMP_VALUE_VARIABLE_NAME} of the field type.
     * The code may check or replace this value or throw an exception.
     *
     * @param fieldMeta
     *            the field the getter belongs to
     * @param beanCodeElements
     *            names used in the generated bean class
     * @return the code block, may be empty
     */
    default CodeBlock createGetterCodeBlock(IBeanFieldMetaInfo fieldMeta,
            BeanCodeElements beanCodeElements) {
        return EMPTY_BLOCK;
    }

    /**
     * Creates code inserted into a setter, before the field is set. When it
     * runs, the new value is available in local variable
     * {@value CommonCodeSnippets#TEMP_VALUE_VARIABLE_NAME} of the field type.
     * The code may check or replace this value or throw an exception. For
     * withers the same code is used, applied to the copy of the bean.
     *
     * @param fieldMeta
     *            the field the setter belongs to
     * @return the code block, may be empty
     */
    default CodeBlock createSetterCodeBlock(IBeanFieldMetaInfo fieldMeta) {
        return EMPTY_BLOCK;
    }

    /**
     * Creates additional fields of the bean class, for example to store the
     * state of the extension. Their names should start with
     * {@value CommonCodeSnippets#EXTENSION_SPECIFIC_FIELD_NAME_PREFIX} to avoid
     * clashes with bean fields.
     *
     * @param beanMeta
     *            meta information of the bean type
     * @return the fields to add to the bean class
     */
    default List<FieldSpec> createExtensionSpecificFields(IBeanTypeMetaInfo<?> beanMeta) {
        return Collections.emptyList();
    }

    /**
     * Provides additional interfaces the bean class implements besides the
     * bean interface. The generator needs to create the implementations of
     * their methods in
     * {@link #createInterfaceMethodImplementations(IBeanTypeMetaInfo, BeanCodeElements)}.
     *
     * @param beanMeta
     *            meta information of the bean type
     * @return the interfaces to add to the bean class
     */
    default List<Class<?>> createAdditionalInterfaces(IBeanTypeMetaInfo<?> beanMeta) {
        return Collections.emptyList();
    }

    /**
     * Creates nested types of the bean class.
     *
     * @param beanMeta
     *            meta information of the bean type
     * @return the types to add to the bean class
     */
    default List<TypeSpec> createNestedTypes(IBeanTypeMetaInfo<?> beanMeta) {
        return Collections.emptyList();
    }

}
