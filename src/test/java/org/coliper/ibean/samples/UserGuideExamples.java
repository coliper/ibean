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

package org.coliper.ibean.samples;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.builder.ToStringStyle;
import org.coliper.ibean.IBean;
import org.coliper.ibean.IBeanFactory;
import org.coliper.ibean.IBeanFieldMetaInfo;
import org.coliper.ibean.InvalidIBeanTypeException;
import org.coliper.ibean.codegen.CodegenIBeanFactory;
import org.coliper.ibean.extension.BeanFrozenException;
import org.coliper.ibean.extension.BeanIncompleteException;
import org.coliper.ibean.extension.CloneableBean;
import org.coliper.ibean.extension.Completable;
import org.coliper.ibean.extension.Freezable;
import org.coliper.ibean.extension.GsonSerializerDeserializerForIBeans;
import org.coliper.ibean.extension.GsonSupport;
import org.coliper.ibean.extension.Jackson2ModuleForIBeans;
import org.coliper.ibean.extension.Jackson2Support;
import org.coliper.ibean.extension.Jackson3ModuleForIBeans;
import org.coliper.ibean.extension.Jackson3Support;
import org.coliper.ibean.extension.LazyInit;
import org.coliper.ibean.extension.ModificationAwareExt;
import org.coliper.ibean.extension.NullSafe;
import org.coliper.ibean.extension.NullSafetyException;
import org.coliper.ibean.extension.TempFreezable;
import org.coliper.ibean.extension.custom.ExtensionSupport;
import org.coliper.ibean.extension.custom.IBeanContext;
import org.coliper.ibean.proxy.ProxyIBeanFactory;
import org.coliper.ibean.extension.custom.StatefulExtensionHandler;
import org.coliper.ibean.extension.custom.StatelessExtensionHandler;
import org.junit.After;
import org.junit.Test;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import tools.jackson.databind.json.JsonMapper;

/**
 * Executable versions of the examples in the user guide (doc-src/userguide.md).
 * Keeping them as tests guarantees that the documented code and outputs are
 * correct. All examples use the default factory of {@link IBean} unless a
 * custom factory is part of the example.
 */
public class UserGuideExamples {

    @After
    public void resetFactory() {
        IBean.resetToDefaultFactory();
    }

    // ---- Hello World -------------------------------------------------------

    public static interface Person {
        String getName();

        void setName(String name);

        LocalDate getDateOfBirth();

        void setDateOfBirth(LocalDate dateOfBirth);
    }

    @Test
    public void helloWorld() {
        Person person = IBean.newOf(Person.class);
        person.setName("John");
        person.setDateOfBirth(LocalDate.of(1977, 1, 1));

        assertThat(person.getName()).isEqualTo("John");
        assertThat(person.toString())
                .isEqualTo("UserGuideExamples.Person[dateOfBirth=1977-01-01,name=John]");

        Person other = IBean.newOf(Person.class);
        other.setName("John");
        other.setDateOfBirth(LocalDate.of(1977, 1, 1));
        assertThat(person).isEqualTo(other);
        assertThat(person.hashCode()).isEqualTo(other.hashCode());
    }

    // ---- Bean interfaces ---------------------------------------------------

    public static interface Named {
        String getName();

        void setName(String name);
    }

    public static interface Employee extends Named {
        int getEmployeeNo();

        void setEmployeeNo(int no);

        boolean isActive();

        void setActive(boolean active);

        List<String> getSkills();

        void setSkills(List<String> skills);

        // default methods are allowed and can use the getters
        default String displayName() {
            return getName() + " (#" + getEmployeeNo() + ")";
        }
    }

    @Test
    public void beanInterfaces() {
        Employee employee = IBean.newOf(Employee.class);
        assertThat(employee.getName()).isNull();
        assertThat(employee.getEmployeeNo()).isZero();
        assertThat(employee.isActive()).isFalse();

        employee.setName("Ann");
        employee.setEmployeeNo(17);
        assertThat(employee.displayName()).isEqualTo("Ann (#17)");
    }

    public static interface Incomplete {
        String getName(); // getter without setter
    }

    public static interface Mismatch {
        long getCount();

        void setCount(int c); // type does not match the getter
    }

    @Test
    public void invalidBeanInterfaces() {
        assertThatThrownBy(() -> IBean.newOf(Incomplete.class))
                .isInstanceOf(InvalidIBeanTypeException.class);
        assertThatThrownBy(() -> IBean.newOf(Mismatch.class))
                .isInstanceOf(InvalidIBeanTypeException.class);
    }

    // read-only view with setters in a nested Builder interface
    public static interface Address {
        String getStreet();

        String getCity();

        public static interface Builder extends Address {
            void setStreet(String s);

            void setCity(String c);
        }
    }

    @Test
    public void readOnlyView() {
        Address.Builder builder = IBean.newOf(Address.Builder.class);
        builder.setStreet("Main Street 1");
        builder.setCity("Springfield");
        Address address = builder; // hand out the read-only view

        assertThat(address.getCity()).isEqualTo("Springfield");
        assertThatThrownBy(() -> IBean.newOf(Address.class))
                .isInstanceOf(InvalidIBeanTypeException.class);
    }

    // ---- equals / hashCode / toString --------------------------------------

    public static interface Customer {
        Long getId();

        void setId(Long id);

        String getName();

        void setName(String name);

        default boolean _equals(Customer other) {
            return Objects.equals(getId(), other.getId());
        }

        default int _hashCode() {
            return Objects.hashCode(getId());
        }
    }

    @Test
    public void customEquals() {
        Customer c1 = IBean.newOf(Customer.class);
        c1.setId(1L);
        c1.setName("ACME");
        Customer c2 = IBean.newOf(Customer.class);
        c2.setId(1L);
        c2.setName("ACME Corporation");

        assertThat(c1).isEqualTo(c2); // same id
        assertThat(c1.hashCode()).isEqualTo(c2.hashCode());
        assertThat(c1.equals(null)).isFalse();
    }

    public static interface Node {
        String getName();

        void setName(String n);

        Node getNext();

        void setNext(Node n);
    }

    @Test
    public void cycles() {
        Node a = IBean.newOf(Node.class);
        a.setName("a");
        Node b = IBean.newOf(Node.class);
        b.setName("b");
        a.setNext(b);
        b.setNext(a); // cycle

        // no StackOverflowError
        a.hashCode();
        assertThat(a.equals(a)).isTrue();
        assertThat(a.toString()).startsWith("UserGuideExamples.Node[name=a,next=");
    }

    @Test
    public void toStringStyles() {
        IBeanFactory factory = CodegenIBeanFactory.builder()
                .withDefaultInterfaceSupport()
                .withToStringStyle(ToStringStyle.JSON_STYLE)
                .build();
        Person person = factory.create(Person.class);
        person.setName("John");
        assertThat(person.toString()).isEqualTo("{\"dateOfBirth\":null,\"name\":\"John\"}");
    }

    // ---- Bean styles -------------------------------------------------------

    public static interface FluentPerson {
        String name();

        FluentPerson name(String n);

        Optional<LocalDate> dateOfBirth();

        FluentPerson dateOfBirth(LocalDate d);
    }

    @Test
    public void fluentBeanStyle() {
        IBean.setFactory(CodegenIBeanFactory.builder()
                .withBeanStyleFluent()
                .withDefaultInterfaceSupport()
                .build());

        FluentPerson person = IBean.newOf(FluentPerson.class).name("John");
        assertThat(person.name()).isEqualTo("John");
        assertThat(person.dateOfBirth()).isEmpty();

        person.dateOfBirth(LocalDate.of(1977, 1, 1));
        assertThat(person.dateOfBirth()).contains(LocalDate.of(1977, 1, 1));
    }

    public static interface ClassicOptionalPerson {
        String getName();

        void setName(String n);

        Optional<LocalDate> getDateOfBirth();

        void setDateOfBirth(LocalDate d);
    }

    @Test
    public void classicBeanStyleWithOptional() {
        IBean.setFactory(CodegenIBeanFactory.builder()
                .withBeanStyleClassicWithOptional()
                .withDefaultInterfaceSupport()
                .build());

        ClassicOptionalPerson person = IBean.newOf(ClassicOptionalPerson.class);
        assertThat(person.getDateOfBirth()).isEmpty();
        person.setDateOfBirth(LocalDate.of(1977, 1, 1));
        assertThat(person.getDateOfBirth()).contains(LocalDate.of(1977, 1, 1));
    }

    @Test
    public void optionalGetterNeedsOptionalStyle() {
        // The default (classic) style does not accept Optional getters
        assertThatThrownBy(() -> IBean.newOf(ClassicOptionalPerson.class))
                .isInstanceOf(InvalidIBeanTypeException.class);
    }

    // ---- Extension interfaces ----------------------------------------------

    public static interface SafePerson extends NullSafe {
        String getName();

        void setName(String n);
    }

    @Test
    public void nullSafe() {
        SafePerson person = IBean.newOf(SafePerson.class);
        assertThatThrownBy(person::getName).isInstanceOf(NullSafetyException.class);
        person.setName("John");
        assertThat(person.getName()).isEqualTo("John");
    }

    public static interface FrozenPerson extends Freezable<FrozenPerson> {
        String getName();

        void setName(String n);
    }

    @Test
    public void freezable() {
        FrozenPerson person = IBean.newOf(FrozenPerson.class);
        person.setName("John");
        person.freeze();

        assertThat(person.isFrozen()).isTrue();
        assertThatThrownBy(() -> person.setName("Paul"))
                .isInstanceOf(BeanFrozenException.class);
        assertThat(person.getName()).isEqualTo("John");
    }

    public static interface Settings extends TempFreezable<Settings> {
        int getTimeout();

        void setTimeout(int t);
    }

    @Test
    public void tempFreezable() {
        Settings settings = IBean.newOf(Settings.class);
        settings.freeze();
        assertThatThrownBy(() -> settings.setTimeout(10))
                .isInstanceOf(BeanFrozenException.class);
        settings.unfreeze();
        settings.setTimeout(10);
        assertThat(settings.getTimeout()).isEqualTo(10);
    }

    public static interface TrackedPerson extends ModificationAwareExt {
        String getName();

        void setName(String n);

        int getAge();

        void setAge(int a);
    }

    @Test
    public void modificationAware() {
        TrackedPerson person = IBean.newOf(TrackedPerson.class);
        assertThat(person.isModified()).isFalse();

        person.setName("John");
        assertThat(person.isModified()).isTrue();
        assertThat(person.getModifiedFieldNames()).containsExactly("name");
        assertThat(person.allFieldsModified()).isFalse();

        person.setAge(42);
        assertThat(person.allFieldsModified()).isTrue();

        person.resetModified();
        assertThat(person.isModified()).isFalse();
        assertThat(person.getModifiedFieldNames()).isEmpty();
    }

    public static interface CompletePerson extends Completable<CompletePerson> {
        String getFirstName();

        void setFirstName(String n);

        String getLastName();

        void setLastName(String n);

        Optional<LocalDate> getDateOfBirth();

        void setDateOfBirth(LocalDate d);
    }

    @Test
    public void completable() {
        IBean.setFactory(CodegenIBeanFactory.builder()
                .withBeanStyleClassicWithOptional()
                .withDefaultInterfaceSupport()
                .build());

        CompletePerson person = IBean.newOf(CompletePerson.class);
        person.setFirstName("John");
        assertThat(person.isComplete()).isFalse();
        assertThatThrownBy(person::assertComplete)
                .isInstanceOf(BeanIncompleteException.class);

        person.setLastName("Doe"); // dateOfBirth is optional
        assertThat(person.isComplete()).isTrue();
        assertThat(person.assertComplete()).isSameAs(person);
    }

    public static interface LazyAddress extends LazyInit {
        String getCity();

        void setCity(String c);
    }

    public static interface LazyCustomer extends LazyInit {
        String getName();

        void setName(String n);

        LazyAddress getAddress();

        void setAddress(LazyAddress a);
    }

    @Test
    public void lazyInit() {
        LazyCustomer customer = IBean.newOf(LazyCustomer.class);
        // no NullPointerException: the address is created on first access
        customer.getAddress().setCity("Springfield");
        assertThat(customer.getAddress().getCity()).isEqualTo("Springfield");
    }

    public static interface Order extends CloneableBean<Order> {
        String getId();

        void setId(String id);

        List<String> getItems();

        void setItems(List<String> items);
    }

    @Test
    public void cloning() {
        Order order = IBean.newOf(Order.class);
        order.setId("4711");
        order.setItems(new java.util.ArrayList<>(List.of("apple")));

        Order shallow = order.clone();
        assertThat(shallow).isEqualTo(order).isNotSameAs(order);
        assertThat(shallow.getItems()).isSameAs(order.getItems());

        Order deep = order.deepClone();
        assertThat(deep).isEqualTo(order);
        assertThat(deep.getItems()).isNotSameAs(order.getItems());
    }

    // ---- Withers -----------------------------------------------------------

    public static interface PersonWithWithers {
        String getName();

        void setName(String name);

        PersonWithWithers withName(String name);

        LocalDate getDateOfBirth();

        void setDateOfBirth(LocalDate dateOfBirth);

        PersonWithWithers withDateOfBirth(LocalDate dateOfBirth);
    }

    @Test
    public void withers() {
        PersonWithWithers john = IBean.newOf(PersonWithWithers.class);
        john.setName("John");
        john.setDateOfBirth(LocalDate.of(1977, 1, 1));

        PersonWithWithers paul = john.withName("Paul");
        assertThat(paul.getName()).isEqualTo("Paul");
        assertThat(paul.getDateOfBirth()).isEqualTo(LocalDate.of(1977, 1, 1));
        assertThat(john.getName()).isEqualTo("John");

        PersonWithWithers other =
                john.withName("Paul").withDateOfBirth(LocalDate.of(1942, 6, 18));
        assertThat(other.getName()).isEqualTo("Paul");
        assertThat(other.getDateOfBirth()).isEqualTo(LocalDate.of(1942, 6, 18));
    }

    public static interface FluentPersonWithWither {
        String name();

        FluentPersonWithWither name(String name);

        FluentPersonWithWither withName(String name);
    }

    @Test
    public void withersFluentBeanStyle() {
        IBean.setFactory(CodegenIBeanFactory.builder().withBeanStyleFluent().build());
        FluentPersonWithWither john = IBean.newOf(FluentPersonWithWither.class).name("John");
        FluentPersonWithWither paul = john.withName("Paul");
        assertThat(paul.name()).isEqualTo("Paul");
        assertThat(john.name()).isEqualTo("John");
        assertThat(john.name("Ringo")).isSameAs(john);
    }

    public static interface Tagged<T> {
        String getTag();

        T withTag(String tag);
    }

    public static interface Document extends Tagged<Document> {
    }

    @Test
    public void genericWither() {
        Document document = IBean.newOf(Document.class).withTag("draft");
        assertThat(document.getTag()).isEqualTo("draft");
    }

    public static interface ImmutableAddress {
        String getStreet();

        ImmutableAddress withStreet(String street);

        String getCity();

        ImmutableAddress withCity(String city);

        public static interface Builder extends ImmutableAddress {
            void setStreet(String s);

            void setCity(String c);
        }
    }

    @Test
    public void withersInsteadOfSetters() {
        ImmutableAddress address = IBean.newOf(ImmutableAddress.class)
                .withStreet("Main Street 1").withCity("Springfield");
        ImmutableAddress moved = address.withCity("Shelbyville");
        assertThat(address.getCity()).isEqualTo("Springfield");
        assertThat(moved.getCity()).isEqualTo("Shelbyville");
        assertThat(moved.getStreet()).isEqualTo("Main Street 1");
    }

    @Test
    public void withersAndBuilder() {
        ImmutableAddress.Builder builder = IBean.newOf(ImmutableAddress.Builder.class);
        builder.setStreet("Main Street 1");
        builder.setCity("Springfield");
        ImmutableAddress moved = builder.withCity("Shelbyville");
        assertThat(moved).isInstanceOf(ImmutableAddress.Builder.class);
        assertThat(moved.getStreet()).isEqualTo("Main Street 1");
        assertThat(builder.getCity()).isEqualTo("Springfield");
    }

    public static interface Period extends CloneableBean<Period> {
        LocalDate getStart();

        void setStart(LocalDate start);

        LocalDate getEnd();

        void setEnd(LocalDate end);

        default Period withRange(LocalDate start, LocalDate end) {
            Period copy = clone();
            copy.setStart(start);
            copy.setEnd(end);
            return copy;
        }
    }

    @Test
    public void changingDependentProperties() {
        Period period = IBean.newOf(Period.class);
        Period may = period.withRange(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));
        assertThat(may.getStart()).isEqualTo(LocalDate.of(2026, 5, 1));
        assertThat(may.getEnd()).isEqualTo(LocalDate.of(2026, 5, 31));
        assertThat(period.getStart()).isNull();
    }

    // ---- Configuration -----------------------------------------------------

    @Test
    public void selectedExtensionsOnly() {
        IBeanFactory factory = CodegenIBeanFactory.builder()
                .withBuiltInInterfaceSupport(Freezable.class)
                .build();
        FrozenPerson person = factory.create(FrozenPerson.class);
        assertThat(person.freeze().isFrozen()).isTrue();

        // NullSafe is not enabled in this factory: as a marker interface
        // without methods it is silently ignored
        SafePerson safePerson = factory.create(SafePerson.class);
        assertThat(safePerson.getName()).isNull();

        // an extension interface with methods that is not enabled makes the
        // bean type invalid
        IBeanFactory nullSafeOnly = CodegenIBeanFactory.builder()
                .withBuiltInInterfaceSupport(NullSafe.class)
                .build();
        assertThatThrownBy(() -> nullSafeOnly.create(FrozenPerson.class))
                .isInstanceOf(InvalidIBeanTypeException.class);
    }

    // ---- Custom extension ---------------------------------------------------

    /** Custom extension interface: trims all String values passed to setters. */
    public static interface Trimmed {
    }

    public static class TrimmedHandler extends StatelessExtensionHandler {
        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            return newValue instanceof String ? ((String) newValue).trim() : newValue;
        }
    }

    public static interface Comment extends Trimmed {
        String getText();

        void setText(String t);
    }

    @Test
    public void customExtension() {
        IBeanFactory factory = CodegenIBeanFactory.builder()
                .withDefaultInterfaceSupport()
                .withInterfaceSupport(new ExtensionSupport(Trimmed.class,
                        TrimmedHandler.class))
                .build();
        IBean.setFactory(factory);
        Comment comment = IBean.newOf(Comment.class);
        comment.setText("  Hello  ");
        assertThat(comment.getText()).isEqualTo("Hello");
    }

    @Test
    public void customExtensionWithProxyFactory() {
        IBeanFactory factory = ProxyIBeanFactory.builder()
                .withDefaultInterfaceSupport()
                .withInterfaceSupport(new ExtensionSupport(Trimmed.class,
                        TrimmedHandler.class))
                .build();
        Comment comment = factory.create(Comment.class);
        comment.setText("  Hello  ");
        assertThat(comment.getText()).isEqualTo("Hello");
    }

    /** Custom extension interface with a stateful handler. */
    public static interface Versioned {
        int version();
    }

    public static class VersionedHandler extends StatefulExtensionHandler implements Versioned {
        private int version = 0;

        @Override
        public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
                Object newValue, Object beanInstance) {
            this.version++;
            return newValue;
        }

        @Override
        public int version() {
            return this.version;
        }

        @Override
        public Map<String, Object> fieldValuesForToString() {
            return Map.of("version", this.version);
        }
    }

    public static interface Note extends Versioned {
        String getText();

        void setText(String text);
    }

    @Test
    public void customExtensionWithStatefulHandler() {
        IBeanFactory factory = CodegenIBeanFactory.builder()
                .withDefaultInterfaceSupport()
                .withInterfaceSupport(new ExtensionSupport(Versioned.class,
                        VersionedHandler.class))
                .build();
        Note note = factory.create(Note.class);
        note.setText("Hello");
        assertThat(note.version()).isEqualTo(1);
        assertThat(note.toString()).endsWith("Note[text=Hello,version=1]");

        // the version is not part of equals()
        Note other = factory.create(Note.class);
        other.setText("Hi");
        other.setText("Hello");
        assertThat(other.version()).isEqualTo(2);
        assertThat(other).isEqualTo(note);
    }

    // ---- JSON --------------------------------------------------------------

    public static interface JsonPerson extends Jackson3Support, Jackson2Support, GsonSupport {
        String getName();

        void setName(String n);

        int getAge();

        void setAge(int a);
    }

    @Test
    public void gson() {
        Gson gson = new GsonBuilder()
                .registerTypeHierarchyAdapter(GsonSupport.class,
                        new GsonSerializerDeserializerForIBeans())
                .create();
        JsonPerson person = IBean.newOf(JsonPerson.class);
        person.setName("John");
        person.setAge(42);

        String json = gson.toJson(person);
        assertThat(json).isEqualTo("{\"age\":42,\"name\":\"John\"}");
        JsonPerson copy = gson.fromJson(json, JsonPerson.class);
        assertThat(copy).isEqualTo(person);
    }

    @Test
    public void jackson2() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new Jackson2ModuleForIBeans());
        JsonPerson person = IBean.newOf(JsonPerson.class);
        person.setName("John");
        person.setAge(42);

        String json = mapper.writeValueAsString(person);
        assertThat(json).isEqualTo("{\"age\":42,\"name\":\"John\"}");
        JsonPerson copy = mapper.readValue(json, JsonPerson.class);
        assertThat(copy).isEqualTo(person);
    }

    @Test
    public void jackson3() {
        JsonMapper mapper = JsonMapper.builder()
                .addModule(new Jackson3ModuleForIBeans())
                .build();
        JsonPerson person = IBean.newOf(JsonPerson.class);
        person.setName("John");
        person.setAge(42);

        String json = mapper.writeValueAsString(person);
        assertThat(json).isEqualTo("{\"age\":42,\"name\":\"John\"}");
        JsonPerson copy = mapper.readValue(json, JsonPerson.class);
        assertThat(copy).isEqualTo(person);
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY,
            property = "@type")
    @JsonSubTypes({ @JsonSubTypes.Type(value = Cat.class, name = "cat"),
            @JsonSubTypes.Type(value = Dog.class, name = "dog") })
    public static interface Animal extends Jackson3Support {
    }

    public static interface Cat extends Animal {
        String getName();

        void setName(String name);
    }

    public static interface Dog extends Animal {
        String getName();

        void setName(String name);
    }

    @Test
    public void jackson3Polymorphic() {
        JsonMapper mapper = JsonMapper.builder()
                .addModule(new Jackson3ModuleForIBeans())
                .build();
        Cat cat = IBean.newOf(Cat.class);
        cat.setName("Tom");

        String json = mapper.writerFor(Animal.class).writeValueAsString(cat);
        assertThat(json).isEqualTo("{\"@type\":\"cat\",\"name\":\"Tom\"}");
        Animal animal = mapper.readValue(json, Animal.class);
        assertThat(animal).isInstanceOf(Cat.class).isEqualTo(cat);
    }
}