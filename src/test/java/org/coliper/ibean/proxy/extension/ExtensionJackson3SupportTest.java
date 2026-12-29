package org.coliper.ibean.proxy.extension;

import org.coliper.ibean.BeanStyle;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.factory.extension.AbstractExtensionJackson3SupportTest;
import org.coliper.ibean.proxy.ProxyFactoryUtil;

public class ExtensionJackson3SupportTest extends AbstractExtensionJackson3SupportTest {
    @Override
    protected IBeanFactory createBeanFactory(BeanStyle style) {
        return ProxyFactoryUtil.factoryWithStyle(style);
    }
}
