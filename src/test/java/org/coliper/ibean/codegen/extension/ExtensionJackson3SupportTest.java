package org.coliper.ibean.codegen.extension;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.codegen.CodegenFactoryUtil;
import org.coliper.ibean.factory.extension.AbstractExtensionJackson3SupportTest;

public class ExtensionJackson3SupportTest extends AbstractExtensionJackson3SupportTest {
    @Override
    protected IBeanFactory createBeanFactory(BeanStyle style) {
        return CodegenFactoryUtil.factoryWithStyle(style);
    }
}
