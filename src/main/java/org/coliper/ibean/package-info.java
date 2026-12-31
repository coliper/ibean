//@formatter:off
/**
 * Core package of the <em>IBean</em> framework with the entry point
 * {@link org.coliper.ibean.IBean}.
 *
 * <p><em>IBean</em> lets you declare Java beans, DTOs and value objects as interfaces.
 * You only declare getters and setters, the framework creates the implementation
 * including {@link java.lang.Object#equals(Object) equals()},
 * {@link java.lang.Object#hashCode() hashCode()} and
 * {@link java.lang.Object#toString() toString()}:</p>
 *
 * <pre><code>
 * public interface Person {
 *     String getName();
 *     void setName(String name);
 *
 *     LocalDate getDateOfBirth();
 *     void setDateOfBirth(LocalDate dateOfBirth);
 * }
 *
 * Person person = IBean.newOf(Person.class);
 * person.setName("John");
 * person.toString();    // "Person[dateOfBirth=&lt;null&gt;,name=John]"
 * </code></pre>
 *
 * <p>This API documentation describes the individual types. A complete introduction with
 * examples is the <a href="https://coliper.github.io/ibean/userguide.html">IBean user
 * guide</a>.</p>
 *
 * <h2 id="overview">Overview</h2>
 *
 * <dl>
 * <dt>Creating beans</dt>
 * <dd>{@link org.coliper.ibean.IBean#newOf(Class)} creates beans with a preset default
 *     factory. Factories implement {@link org.coliper.ibean.IBeanFactory}, which also
 *     describes the rules a valid bean interface has to follow. Invalid interfaces are
 *     rejected with an {@link org.coliper.ibean.InvalidIBeanTypeException}.</dd>
 *
 * <dt>Configuring a factory</dt>
 * <dd>The default factory is a {@link org.coliper.ibean.codegen.CodegenIBeanFactory}, which
 *     compiles a plain Java class for each bean interface at runtime. Its builder sets the
 *     bean style, the {@code toString()} format and the supported extension interfaces.
 *     Where runtime compilation is not possible, for example in a GraalVM native image,
 *     {@link org.coliper.ibean.proxy.ProxyIBeanFactory} is used instead, which is based on
 *     Java dynamic proxies. A configured factory is made the global one with
 *     {@link org.coliper.ibean.IBean#setFactory(IBeanFactory)}.</dd>
 *
 * <dt>Naming of getters and setters</dt>
 * <dd>A {@link org.coliper.ibean.BeanStyle} defines how getters and setters are named and
 *     which signatures they have. Besides the classic JavaBeans style there are styles with
 *     {@code Optional} getters and with fluent, chainable setters
 *     (package {@link org.coliper.ibean.beanstyle}).</dd>
 *
 * <dt>Withers</dt>
 * <dd>Methods like {@code Person withName(String name)} return a copy of the bean with one
 *     changed property. They work with all bean styles, in addition to setters or instead of
 *     them. See {@link org.coliper.ibean.IBeanFactory} for the rules.</dd>
 *
 * <dt>Additional behavior</dt>
 * <dd>Extension interfaces add features like immutability, change tracking, completeness
 *     checks, cloning or JSON support to a bean. They are enabled by extending them in the
 *     bean interface. The built-in ones are found in package
 *     {@link org.coliper.ibean.extension}.</dd>
 *
 * <dt>Custom {@code equals()} and {@code hashCode()}</dt>
 * <dd>A bean interface may replace the default implementations by default methods named
 *     {@code _equals} and {@code _hashCode}. For example to compare beans by their id
 *     only:
 * <pre><code>
 * public interface Customer {
 *     Long getId();
 *     void setId(Long id);
 *     // ... further getters and setters
 *
 *     default boolean _equals(Customer other) {
 *         return Objects.equals(getId(), other.getId());
 *     }
 *
 *     default int _hashCode() {
 *         return Objects.hashCode(getId());
 *     }
 * }
 * </code></pre>
 *     The parameter of {@code _equals} may be of type {@code Object} or of any more specific
 *     type. {@code equals()} returns {@code false} for {@code null} and for arguments of
 *     another type without calling {@code _equals}. Equal beans must have equal hash codes,
 *     so usually both methods are provided.</dd>
 *
 * <dt>Meta information</dt>
 * <dd>{@link org.coliper.ibean.IBeanMetaInfoParser} analyzes a bean interface and provides
 *     its properties as {@link org.coliper.ibean.IBeanTypeMetaInfo} and
 *     {@link org.coliper.ibean.IBeanFieldMetaInfo}. These classes are mainly of interest
 *     for implementing bean styles and extension handlers.</dd>
 * </dl>
 */
package org.coliper.ibean;
//@formatter:on
