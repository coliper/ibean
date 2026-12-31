# Coliper IBean User Guide

## Table of Content
1. [Introduction](#introduction)
1. [Hello World Example](#hello-world-example)
1. [Quickstart](#quickstart)
1. [Defining Bean Interfaces](#defining-bean-interfaces)
1. [Recommended Usage](#recommended-usage)
1. [Behaviour of Object Methods](#behaviour-of-object-methods)
1. [Bean Styles](#bean-styles)
1. [Wither Methods](#wither-methods)
1. [Extension Interfaces](#extension-interfaces)
1. [JSON Support](#json-support)
1. [Custom Extension Interfaces](#custom-extension-interfaces)
1. [Configuring IBean](#configuring-ibean)
1. [Thread Safety](#thread-safety)
1. [Performance](#performance)
1. [Similar Projects](#similar-projects)

All examples of this guide are also available as executable tests in
[UserGuideExamples.java][_UserGuideSample].


## Introduction

*IBean* is a Java library for declaring Java beans, data transfer objects (DTOs) and value
objects as **interfaces** instead of classes. You only declare getters and setters. *IBean*
creates the implementation, including `equals()`, `hashCode()` and `toString()`.

*IBean* is mainly meant as a replacement for [Lombok][_LombokFramework]. Like Lombok it
removes boilerplate code. Unlike Lombok it needs no annotation processor and no IDE plugin,
because a bean interface is ordinary Java code that every tool understands. The implementation
class is created at runtime, the first time a bean type is used.

*IBean* is also an option where Java records fall short. Records are a good choice for small
immutable values. *IBean* is the better choice when you need

* mutable beans, for example for forms, entities or frameworks that call setters,
* to set values one by one, by name, or only some of them, instead of passing all values in
  fixed order to a constructor,
* optional fields, builders or fluent setters,
* inheritance between data types: records cannot extend other types, interfaces can extend
  several interfaces,
* features like immutability after initialization (`freeze()`), tracking of modified fields,
  completeness checks or deep cloning, which *IBean* offers as
  [extension interfaces](#extension-interfaces).


## Hello World Example

A bean is declared as an interface with a getter and a setter for each property:

```Java
public interface Person {
    String getName();
    void setName(String name);

    LocalDate getDateOfBirth();
    void setDateOfBirth(LocalDate dateOfBirth);
}
```

Instead of `new Person()` you call `IBean.newOf(Person.class)`:

```Java
Person person = IBean.newOf(Person.class);
person.setName("John");
person.setDateOfBirth(LocalDate.of(1977, 1, 1));

person.getName();     // "John"
person.toString();    // "Person[dateOfBirth=1977-01-01,name=John]"

Person other = IBean.newOf(Person.class);
other.setName("John");
other.setDateOfBirth(LocalDate.of(1977, 1, 1));

person.equals(other);                     // true, all fields are equal
person.hashCode() == other.hashCode();    // true
```

That is all. There is no annotation, no configuration and no class to write.


## Quickstart

1. *IBean* requires **Java 17** or newer.
2. Add the dependency to your build. The libraries *IBean* needs are added automatically.
   Gson and Jackson are optional, they are only needed for the [JSON support](#json-support).

   Gradle:
   ```groovy
   implementation 'org.coliper:ibean:$version$'
   ```
   Maven:
   ```xml
   <dependency>
     <groupId>org.coliper</groupId>
     <artifactId>ibean</artifactId>
     <version>$version$</version>
   </dependency>
   ```
3. Declare your beans as interfaces (see [Defining Bean Interfaces](#defining-bean-interfaces)).
4. Create instances with `IBean.newOf(YourBean.class)`.

The default configuration uses the classic JavaBean style (`getXyz()`/`setXyz()`) and
supports all built-in extension interfaces. How to change this is described in
[Configuring IBean](#configuring-ibean).


## Defining Bean Interfaces

### Getters and Setters

Each property of a bean is defined by a **pair of a getter and a setter**. Both must use the
same type. In the default bean style a property `name` of type `String` looks like this:

```Java
String getName();
void setName(String name);
```

Getters of primitive `boolean` properties may also start with `is`:

```Java
boolean isActive();
void setActive(boolean active);
```

In addition to the setter, or instead of it, a property can have a *wither* like
`Person withName(String name)`, which returns a changed copy of the bean. See
[Wither Methods](#wither-methods).

Properties can have any type: primitives, wrapper types, `String`, dates, collections, other
beans and so on. A new bean has all properties set to their Java defaults: `null` for objects,
`0` for numbers and `false` for `boolean`.

### Rules for Bean Interfaces

A bean interface is valid if

* every abstract method is either a getter, a setter, a [wither](#wither-methods), or a method of
  an [extension interface](#extension-interfaces),
* every getter has a matching setter or wither, and every setter and wither has a matching getter,
* getter, setter and wither of a property use exactly the same type. For example a `long` getter does
  not match an `int` setter, and a `boolean` getter does not match a `Boolean` setter.

Invalid interfaces are rejected with an `InvalidIBeanTypeException` when you create a bean:

```Java
public interface Incomplete {
    String getName();              // no setter or wither: invalid
}

public interface Mismatch {
    long getCount();
    void setCount(int c);          // type does not match the getter: invalid
}

IBean.newOf(Incomplete.class);     // throws InvalidIBeanTypeException
```

### Inheritance

All methods of all super interfaces count, no matter on which level they are declared. This
allows you to build bean types from smaller parts:

```Java
public interface Named {
    String getName();
    void setName(String name);
}

public interface Employee extends Named {
    int getEmployeeNo();
    void setEmployeeNo(int no);

    boolean isActive();
    void setActive(boolean active);

    List<String> getSkills();
    void setSkills(List<String> skills);
}
```

An `Employee` bean has the four properties `name`, `employeeNo`, `active` and `skills`. As
interfaces can extend several interfaces, you can combine as many parts as you need.

### Default Methods

Default methods are not treated as getters or setters, so you can use them to add derived
values or small pieces of logic:

```Java
public interface Employee extends Named {
    // ... getters and setters as above ...

    default String displayName() {
        return getName() + " (#" + getEmployeeNo() + ")";
    }
}

Employee employee = IBean.newOf(Employee.class);
employee.setName("Ann");
employee.setEmployeeNo(17);
employee.displayName();    // "Ann (#17)"
```

Default methods must not implement getters or setters themselves. Two default methods with
special names, `_equals` and `_hashCode`, customize `equals()` and `hashCode()`, see
[Custom equals() and hashCode()](#custom-equals-and-hashcode).

### Read-Only Views

Getters and setters do not need to be declared in the same interface. Only the interface you
pass to `IBean.newOf()` must be complete, with a setter or wither for each getter. This allows
you to put the setters into a nested `Builder` interface and to pass only the read-only
interface to the rest of your code:

```Java
public interface Address {
    String getStreet();
    String getCity();

    public static interface Builder extends Address {
        void setStreet(String s);
        void setCity(String c);
    }
}

Address.Builder builder = IBean.newOf(Address.Builder.class);
builder.setStreet("Main Street 1");
builder.setCity("Springfield");
Address address = builder;     // hand out the read-only view

IBean.newOf(Address.class);    // throws InvalidIBeanTypeException: no setters
```

This pattern becomes even more useful with fluent setters, see [Bean Styles](#bean-styles).


## Recommended Usage

* **Use one bean style in your whole code base.** Choose it once when you configure *IBean*
  (see [Bean Styles](#bean-styles)).
* **Create a common super interface** for your beans that extends the extension interfaces you
  want everywhere. Your bean interfaces then only extend this one interface:

  ```Java
  public interface BaseBean<T> extends CloneableBean<T>, Completable<T>, ModificationAware {
  }

  public interface Customer extends BaseBean<Customer> {
      ...
  }
  ```
* **Prefer read-only views** for beans that should not change after creation. Put the setters
  into a nested `Builder` interface (see [Read-Only Views](#read-only-views)), or use
  [`Freezable`](#freezable-and-tempfreezable).
* **Put creation code into a static factory method** of the bean interface. This keeps the
  `Builder` interface out of the rest of your code and is a good place for completeness checks.
  The [fluent bean style sample][_BeanStyleSample] shows this pattern:

  ```Java
  static Person create(Function<Person.Builder, Person> init) {
      return init.apply(IBean.newOf(Person.Builder.class)).assertComplete();
  }

  Person person = Person.create(p -> p.firstName("John").lastName("Doe"));
  ```
* **Use default methods** for derived values instead of storing them in extra properties.


## Behaviour of Object Methods

Every bean implements `hashCode()`, `equals()` and `toString()` based on its property values.

### hashCode()

The hash code is calculated from the values of all properties. Two equal beans always have the
same hash code.

### equals()

Two beans are equal if

* they were created for the same bean interface, and
* all their property values are equal according to `equals()` of the values.

A bean is never equal to an object that is not a bean, even if that object has the same
values. Beans created by different factories are not guaranteed to be equal, so use one
factory for all your beans (usually the one behind `IBean.newOf()`).

### Custom equals() and hashCode()

You can replace the default implementations by default methods named `_equals` and
`_hashCode`. A typical use case are beans that are identified by an id, regardless of their
other values:

```Java
public interface Customer {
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
```

`_equals` takes one parameter. Its type can be `Object` or any more specific type, like the
bean type itself as in the example. `equals()` returns `false` for `null` and for arguments of
another type without calling `_equals`, so `_equals` never has to check for them.
If you provide `_equals`, make sure that equal beans also have equal hash codes, usually by
providing `_hashCode` as well.

Put both methods into a common super interface if many bean types should behave the same way.

### toString()

`toString()` returns the name of the bean interface followed by all properties in alphabetical
order:

```
Person[dateOfBirth=1977-01-01,name=John]
```

For nested interfaces the name contains the enclosing class, for example
`Outer.Person[...]`.

### Different toString() Styles

The output format is defined by a [`ToStringStyle`][_ToStringStyle] of Apache Commons Lang.
The default is `ToStringStyle.SHORT_PREFIX_STYLE`. You can choose another predefined style, or
your own implementation, when configuring the factory (see
[Configuring IBean](#configuring-ibean)):

```Java
IBeanFactory factory = CodegenIBeanFactory.builder()
        .withDefaultInterfaceSupport()
        .withToStringStyle(ToStringStyle.JSON_STYLE)
        .build();

Person person = factory.create(Person.class);
person.setName("John");
person.toString();    // {"dateOfBirth":null,"name":"John"}
```

### Cyclic References

Beans may reference each other in cycles, for example a parent that knows its child and a
child that knows its parent. `hashCode()`, `equals()` and `toString()` detect such cycles and
do not end in a `StackOverflowError`. When a cycle is detected, `hashCode()` uses a constant
value for the repeated bean, `equals()` treats the repeated comparison as not equal, and
`toString()` prints a short reference instead of the bean's content.


## Bean Styles

A *bean style* defines how getters and setters are named and which signatures they have.
*IBean* has three built-in bean styles. You choose one when configuring the factory (see
[Configuring IBean](#configuring-ibean)). The default is the classic JavaBean style.

### Classic Bean Style

The well-known style of the [JavaBeans specification][_JavaBeansSpec], used by default:

```Java
public interface Person {
    String getName();
    void setName(String name);

    boolean isActive();              // "is" is allowed for primitive boolean
    void setActive(boolean active);
}
```

* Getters start with `get` (or `is` for primitive `boolean`), have no parameters and return
  the property type.
* Setters start with `set`, have exactly one parameter of the property type and return `void`.

### Fluent Bean Style

Getters and setters are both named like the property. Setters return the bean, so calls can be
chained:

```Java
public interface Person {
    String name();
    Person name(String name);

    Optional<LocalDate> dateOfBirth();
    Person dateOfBirth(LocalDate dateOfBirth);
}

Person person = IBean.newOf(Person.class)
        .name("John")
        .dateOfBirth(LocalDate.of(1977, 1, 1));
```

* Getters have no parameters and return the property type, or `Optional` of it.
* Setters have exactly one parameter of the property type and return the bean interface (or a
  super or sub interface of it, see the builder example below). They always return the bean
  itself.
* As every abstract method without parameters counts as a getter, other abstract methods are
  not allowed. Use default methods for additional logic.

Together with a nested builder interface you get immutable beans with fluent initialization:

```Java
public interface Person {
    String firstName();
    String lastName();

    public static interface Builder extends Person {
        Builder firstName(String n);
        Builder lastName(String n);
    }
}

Person person = IBean.newOf(Person.Builder.class)
        .firstName("John")
        .lastName("Doe");
```

### Bean Styles Allowing Optional Return Types

Getters may return `Optional<T>` instead of `T` in the fluent bean style and in the
*classic bean style with Optional support*. The setter still takes the plain value `T`:

```Java
public interface Person {
    String getName();
    void setName(String name);

    Optional<LocalDate> getDateOfBirth();
    void setDateOfBirth(LocalDate dateOfBirth);
}

Person person = IBean.newOf(Person.class);
person.getDateOfBirth();                       // Optional.empty()
person.setDateOfBirth(LocalDate.of(1977, 1, 1));
person.getDateOfBirth();                       // Optional[1977-01-01]
```

If the value is `null`, the getter returns an empty `Optional`. A property with an `Optional`
getter is treated as *optional*, which matters for the extension interface
[`Completable`](#completable).

The plain classic style does not accept `Optional` getters. Using one there fails with an
`InvalidIBeanTypeException`, because the getter type does not match the setter type.

### Choosing a Bean Style

The bean style is a setting of the factory, so all beans created by one factory use the same
style. To use the fluent style for `IBean.newOf()`:

```Java
IBean.setFactory(CodegenIBeanFactory.builder()
        .withBeanStyleFluent()               // or withBeanStyleClassicWithOptional()
        .withDefaultInterfaceSupport()
        .build());
```

You can also define your own bean style by subclassing [`BeanStyle`][_BeanStyleApi] and passing
it, together with a matching code generator, to `withBeanStyleCustom(...)`. See the API
documentation of `BeanStyle` for details.


## Wither Methods

A *wither* is a method that returns a **copy of the bean with one property changed**. The bean
itself stays as it is. To get a wither, declare a method named `with` plus the property name.
*IBean* implements it automatically:

```Java
public interface Person {
    String getName();
    void setName(String name);
    Person withName(String name);

    LocalDate getDateOfBirth();
    void setDateOfBirth(LocalDate dateOfBirth);
    Person withDateOfBirth(LocalDate dateOfBirth);
}

Person john = IBean.newOf(Person.class);
john.setName("John");
john.setDateOfBirth(LocalDate.of(1977, 1, 1));

Person paul = john.withName("Paul");
paul.getName();           // "Paul"
paul.getDateOfBirth();    // 1977-01-01, copied from john
john.getName();           // still "John"
```

Withers are not a [bean style](#bean-styles) of their own. They work with every bean style and
every factory, and they need neither configuration nor an extension interface. You decide for
each property whether you want a wither.

### Why Withers?

Immutable objects are easy to reason about: they can be shared between different parts of the
code and between threads, and nobody can change them unexpectedly. But programs still need
slightly changed variants of existing values. Without withers you have to create a new object
and copy all other values by hand, which is tedious and easily goes wrong when a property is
added later.

Withers solve this and are an established pattern in Java:

* The date and time classes of the JDK use them, for example `date.withYear(2025)`. The
  [Java Tutorials][_JavaTimeNaming] describe `with` as the immutable equivalent of a setter.
* [Lombok][_LombokWith] (`@With`) and [Immutables][_ImmutablesCopy] generate them.
* For records, [JEP 468][_JEP468] proposes a `with` expression, because hand-written withers
  are boilerplate code. It is not part of any Java release yet. The OpenJDK design note
  [Beyond Records][_BeyondRecords] explains why it is on hold: the feature is meant to work
  for suitable classes as well, not only for records. A good overview with examples is
  [Withers in Java][_HappyCodersWithers] on HappyCoders.

With *IBean* you only declare the method, there is no code to write or to generate.

### Declaring Withers

A wither

* is named `with` plus the property name with its first letter in upper case, in all bean
  styles: `withName` for the property `name`,
* has exactly one parameter of the property type. If the getter returns `Optional<T>`, the
  wither takes the plain value `T`, just like the setter,
* returns the bean interface or one of its super interfaces.

If a super interface declares the wither, it can take the bean type as type parameter. Then the
wither returns the right type in every bean interface:

```Java
public interface Tagged<T> {
    String getTag();
    T withTag(String tag);
}

public interface Document extends Tagged<Document> {
}

Document document = IBean.newOf(Document.class).withTag("draft");
```

A property needs a getter and **a setter, a wither, or both**:

| Declared methods | Property can be changed |
|---|---|
| getter and setter | in the bean itself |
| getter and wither | only by creating a changed copy |
| getter, setter and wither | both ways |

A wither without a matching getter, or with a different type than the getter, is rejected with
an `InvalidIBeanTypeException`.

In the fluent bean style a wither looks like this:

```Java
public interface Person {
    String name();
    Person name(String name);        // setter: changes this bean and returns it
    Person withName(String name);    // wither: returns a changed copy
}
```

Note the difference: both methods return a `Person`, but only the wither leaves the original
untouched. If a fluent bean has a property that is itself called `withName`, that is, if there is
a getter `withName()`, then `withName(String)` is the setter of that property and not a wither.

Some other libraries use the prefix `with` for setters that change the object and return
`this`. In *IBean* a method recognized as a wither **never changes the bean** it is called on.

### Immutable Beans with Withers

If you declare withers *instead of* setters, the bean is immutable:

```Java
public interface Address {
    String getStreet();
    Address withStreet(String street);

    String getCity();
    Address withCity(String city);
}

Address address = IBean.newOf(Address.class)    // all properties are null
        .withStreet("Main Street 1")
        .withCity("Springfield");
Address moved = address.withCity("Shelbyville");    // address is still in Springfield
```

Withers also combine well with a nested `Builder` interface (see
[Read-Only Views](#read-only-views)). The setters of the builder are used once to create the bean,
the withers of the read-only interface create changed copies later:

```Java
public interface Address {
    String getStreet();
    Address withStreet(String street);

    String getCity();
    Address withCity(String city);

    public static interface Builder extends Address {
        void setStreet(String s);
        void setCity(String c);
    }
}
```

The copy always has the same type as the original. Here a copy of a bean created with
`IBean.newOf(Address.Builder.class)` is an `Address.Builder` as well, returned as `Address`.

### What Exactly Is Copied

Calling `bean.withName(value)` has the same effect as creating a shallow copy, like `clone()` of
[`CloneableBean`](#cloneablebean) does, and then calling the setter of `name` on the copy. The bean
does not need to extend `CloneableBean` or declare a setter for this. In detail:

* **The copy is flat.** All other property values are shared with the original, not copied. If a
  property holds a mutable object like an `ArrayList`, changes of the list are visible in
  both beans. Prefer immutable values (like `List.of()`) in beans that you use with withers.
* **There is always a new bean**, even if the new value equals the old one.
* **Extension interfaces start in their initial state**, as for any clone. So withers can be
  called on a [frozen](#freezable-and-tempfreezable) bean, and the copy is not frozen.
* **The new value is treated like in a setter call.** With
  [`ModificationAware`](#modificationaware-and-modificationawareext) the changed property, and
  only this one, is marked as modified in the copy. Handlers of
  [custom extension interfaces](#custom-extension-interfaces) can check or convert the value as
  they do for setters.

### Changing Several Properties

Wither calls can be chained. Each call creates a new bean:

```Java
Person other = john.withName("Paul").withDateOfBirth(LocalDate.of(1942, 6, 18));
```

This is fine in most cases, as beans are small objects. There are two situations where another way
is better:

* **Many changes at once:** use `clone()` of [`CloneableBean`](#cloneablebean) and call the setters
  on the copy. This creates only one new bean.
* **Properties that depend on each other**, like the start and the end of a period: after the
  first wither call the intermediate copy may be inconsistent. Add a default method that changes
  them together. Default methods are never treated as withers, even if their name starts with
  `with`:

  ```Java
  public interface Period extends CloneableBean<Period> {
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
  ```


## Extension Interfaces

Extension interfaces add features to a bean. You enable them simply by extending them in your
bean interface, much like aspect oriented programming but with interfaces instead of
annotations:

```Java
public interface Person extends ModificationAware, Freezable<Person>, NullSafe {
    String getName();
    void setName(String name);
}
```

An extension interface can add new methods to the bean (like `isModified()`), change how
getters and setters behave (like `NullSafe`), or both (like `Freezable`).

The default factory supports all built-in extension interfaces, which are found in package
[`org.coliper.ibean.extension`][_PkgExtensionAPI]:

| Extension interface | Purpose |
|---|---|
| [`NullSafe`](#nullsafe) | getters throw an exception instead of returning `null` |
| [`Freezable`, `TempFreezable`](#freezable-and-tempfreezable) | make a bean immutable (and mutable again) |
| [`ModificationAware`, `ModificationAwareExt`](#modificationaware-and-modificationawareext) | track whether and which properties were set |
| [`Completable`](#completable) | check that all mandatory properties are set |
| [`LazyInit`, `LazyInitParent`, `LazyInitChild`](#lazyinit) | create nested beans automatically on first access |
| [`CloneableBean`](#cloneablebean) | shallow and deep copies of beans |
| [`Jackson3Support`, `Jackson2Support`, `GsonSupport`](#json-support) | JSON conversion with Jackson 3, Jackson 2 or Gson |

Generic extension interfaces like `Freezable<T>` take the bean type as type parameter. It is
used as return type of methods like `freeze()`, so they can be chained with fluent setters.

### NullSafe

`NullSafe` makes every getter throw a `NullSafetyException` instead of returning `null`. This
detects missing values early, at the place where they are read:

```Java
public interface Person extends NullSafe {
    String getName();
    void setName(String name);
}

Person person = IBean.newOf(Person.class);
person.getName();          // throws NullSafetyException
person.setName("John");
person.getName();          // "John"
```

For properties that may legitimately be empty, a bean style with `Optional` getters together
with [`Completable`](#completable) is usually the better choice.

### Freezable and TempFreezable

`Freezable` makes a bean immutable: after `freeze()` every setter throws a
`BeanFrozenException`.

```Java
public interface Person extends Freezable<Person> {
    String getName();
    void setName(String name);
}

Person person = IBean.newOf(Person.class);
person.setName("John");
person.freeze();

person.isFrozen();         // true
person.setName("Paul");    // throws BeanFrozenException
person.getName();          // still "John"
```

`TempFreezable` adds `unfreeze()`, which makes the bean mutable again. Use it to protect a
bean only while it is passed through parts of your code that must not change it:

```Java
public interface Settings extends TempFreezable<Settings> {
    int getTimeout();
    void setTimeout(int timeout);
}

settings.freeze();
settings.setTimeout(10);   // throws BeanFrozenException
settings.unfreeze();
settings.setTimeout(10);   // fine
```

### ModificationAware and ModificationAwareExt

`ModificationAware` tells you whether a bean was modified since its creation or since the last
call of `resetModified()`. A bean counts as modified as soon as a setter is called, even if the
setter did not change the value. This is useful for example to decide whether a bean needs to
be saved.

`ModificationAwareExt` also tells you which properties were set:

```Java
public interface Person extends ModificationAwareExt {
    String getName();
    void setName(String name);

    int getAge();
    void setAge(int age);
}

Person person = IBean.newOf(Person.class);
person.isModified();               // false

person.setName("John");
person.isModified();               // true
person.getModifiedFieldNames();    // ["name"]
person.allFieldsModified();        // false, age was not set yet

person.setAge(42);
person.allFieldsModified();        // true

person.resetModified();
person.isModified();               // false
```

The order of the names returned by `getModifiedFieldNames()` is not defined.

### Completable

`Completable` checks that all *mandatory* properties of a bean have a value other than `null`.
Properties with an `Optional` getter are optional and are not checked (this needs a
[bean style with Optional support](#bean-styles-allowing-optional-return-types)). Primitive
properties always have a value and are not checked either.

```Java
public interface Person extends Completable<Person> {
    String getFirstName();
    void setFirstName(String n);

    String getLastName();
    void setLastName(String n);

    Optional<LocalDate> getDateOfBirth();     // optional
    void setDateOfBirth(LocalDate d);
}

Person person = IBean.newOf(Person.class);
person.setFirstName("John");
person.isComplete();       // false, lastName is missing
person.assertComplete();   // throws BeanIncompleteException

person.setLastName("Doe");
person.isComplete();       // true, dateOfBirth is optional
```

`assertComplete()` returns the bean itself, so it can be placed at the end of a chain of fluent
setters: `IBean.newOf(Person.Builder.class).firstName("John").lastName("Doe").assertComplete()`.

`Completable` checks values, not setter calls. To find out which setters were called, use
[`ModificationAwareExt`](#modificationaware-and-modificationawareext).

### LazyInit

The lazy initialization interfaces create nested beans automatically when they are first read.
This avoids `NullPointerException`s in chained getter calls:

```Java
public interface Address extends LazyInit {
    String getCity();
    void setCity(String city);
}

public interface Customer extends LazyInit {
    String getName();
    void setName(String name);

    Address getAddress();
    void setAddress(Address address);
}

Customer customer = IBean.newOf(Customer.class);
customer.getAddress().setCity("Springfield");    // the Address is created on first access
```

The feature consists of two parts:

* `LazyInitParent` for the bean whose getters create missing nested beans (here `Customer`),
* `LazyInitChild` for the bean types that may be created this way (here `Address`).

`LazyInit` combines both and is the simplest choice if you do not need to distinguish. Nested
beans are created by the same factory as the parent, so they use the same bean style.

### CloneableBean

`CloneableBean` adds two methods to copy a bean:

* `clone()` creates a new bean with the same property values. Referenced objects are shared,
  not copied.
* `deepClone()` also copies the property values: nested beans are deep cloned, collections
  that support cloning (like `ArrayList` or `HashSet`) are copied together with their elements,
  and other `Cloneable` values (like arrays or `Date`) are cloned. All other values are shared,
  which is fine for immutable values like `String` or `LocalDate`.

```Java
public interface Order extends CloneableBean<Order> {
    String getId();
    void setId(String id);

    List<String> getItems();
    void setItems(List<String> items);
}

Order copy = order.clone();
copy.getItems() == order.getItems();         // true, the list is shared

Order deepCopy = order.deepClone();
deepCopy.getItems() == order.getItems();     // false, the list was copied
deepCopy.equals(order);                      // true
```

`deepClone()` copies each object only once, even if it is referenced several times or as part
of a reference cycle. So the copy has the same structure as the original. Collections that do
not allow modification (like the ones from `List.of()`) are not copied but shared.

A clone always starts with the initial state of all other extension interfaces. For example
the clone of a frozen bean is not frozen, and a clone is not marked as modified.

Clones are handy for creating modified copies of beans that are otherwise used read-only. The
[fluent bean style sample][_BeanStyleSample] shows this for an immutable `Person` whose
`clone()` returns its `Builder`:

```Java
Person renamed = person.clone().firstName("John Winston");
```

To change just one property, a [wither](#wither-methods) is shorter and does not need
`CloneableBean`.


## JSON Support

*IBean* integrates with [Jackson][_JacksonFramework] (versions 2 and 3) and
[Gson][_GsonFramework]. All of them are **optional dependencies**: *IBean* does not add them to
your project, so the JSON library you want to use must be a dependency of your project itself.
Without them *IBean* works as usual, just without JSON support.

To make a bean convertible to and from JSON

1. add the JSON library to your build, if it is not already there:

   | Library | Dependency | Extension interface | Registration |
   |---|---|---|---|
   | Jackson 3 | `tools.jackson.core:jackson-databind` (3.x) | `Jackson3Support` | `Jackson3ModuleForIBeans` |
   | Jackson 2 | `com.fasterxml.jackson.core:jackson-databind` (2.10 or newer) | `Jackson2Support` | `Jackson2ModuleForIBeans` |
   | Gson | `com.google.code.gson:gson` | `GsonSupport` | `GsonSerializerDeserializerForIBeans` |

2. extend the related extension interface in your bean interface,
3. register the *IBean* module respectively type adapter in your JSON library.

A bean may extend several of these interfaces, for example during a migration from Jackson 2
to Jackson 3:

```Java
public interface Person extends Jackson3Support, Jackson2Support, GsonSupport {
    String getName();
    void setName(String name);

    int getAge();
    void setAge(int age);
}
```

All properties are written to JSON, also those with value `null`. When reading JSON, a
property that the bean does not have is rejected with an exception.

### Jackson 3

Jackson 3 mappers are immutable, so the module is added when building the mapper:

```Java
JsonMapper mapper = JsonMapper.builder()
        .addModule(new Jackson3ModuleForIBeans())
        .build();

String json = mapper.writeValueAsString(person);       // {"age":42,"name":"John"}
Person copy = mapper.readValue(json, Person.class);
```

Note that Jackson 3 changed some defaults compared to Jackson 2. For example dates
(`java.util.Date`) are written as ISO-8601 strings instead of numbers.

Bean interfaces can also be used as polymorphic types with Jackson's `@JsonTypeInfo` and
`@JsonSubTypes` annotations. The type id is derived from the bean interface:

```Java
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "@type")
@JsonSubTypes({ @JsonSubTypes.Type(value = Cat.class, name = "cat"),
                @JsonSubTypes.Type(value = Dog.class, name = "dog") })
public interface Animal extends Jackson3Support {
}

public interface Cat extends Animal {
    String getName();
    void setName(String name);
}

String json = mapper.writerFor(Animal.class).writeValueAsString(cat);  // {"@type":"cat","name":"Tom"}
Animal animal = mapper.readValue(json, Animal.class);                   // a Cat bean
```

### Jackson 2

```Java
ObjectMapper mapper = new ObjectMapper();
mapper.registerModule(new Jackson2ModuleForIBeans());

String json = mapper.writeValueAsString(person);       // {"age":42,"name":"John"}
Person copy = mapper.readValue(json, Person.class);
```

Polymorphic types with `@JsonTypeInfo` and `@JsonSubTypes` work the same way as shown for
Jackson 3 above, with `Jackson2Support` as super interface of the base type.

### Gson

```Java
Gson gson = new GsonBuilder()
        .registerTypeHierarchyAdapter(GsonSupport.class,
                new GsonSerializerDeserializerForIBeans())
        .create();

String json = gson.toJson(person);                      // {"age":42,"name":"John"}
Person copy = gson.fromJson(json, Person.class);
```

### Using Your Own Factory

When reading JSON, new beans are created by the factory behind `IBean.newOf()`. If you use a
factory of your own, pass it to the constructor: `new Jackson3ModuleForIBeans(factory)`,
`new Jackson2ModuleForIBeans(factory)` or `new GsonSerializerDeserializerForIBeans(factory)`.

### Spring

Spring Boot 4 uses Jackson 3 by default. Add the *IBean* module to the `JsonMapper` that Spring
Boot creates with a `JsonMapperBuilderCustomizer`:

```Java
@Bean
public JsonMapperBuilderCustomizer ibeanJacksonCustomizer() {
    return builder -> builder.addModule(new Jackson3ModuleForIBeans());
}
```

Spring Boot 2 and 3 use Jackson 2. There it is enough to declare the module as a bean, Spring
Boot then registers it in its `ObjectMapper`:

```Java
@Bean
public Module ibeanModule() {
    return new Jackson2ModuleForIBeans();
}
```

See the API documentation of [`Jackson3ModuleForIBeans`][_Jackson3ModuleForIBeans],
[`Jackson2ModuleForIBeans`][_Jackson2ModuleForIBeans] and
[`GsonSerializerDeserializerForIBeans`][_GsonSerializerDeserializerForIBeans] for details.

## Custom Extension Interfaces

Besides the built-in extension interfaces you can create your own, for example to validate
values in setters, to trim strings or to add your own methods to beans.

Custom extension interfaces are supported by both factories, the default compiling
`CodegenIBeanFactory` and the proxy based `ProxyIBeanFactory` (see
[Configuring IBean](#configuring-ibean)). As they need to be registered, they cannot be used
with the factory that `IBean.newOf()` uses by default; configure your own factory instead.
The classes needed to define a custom extension are found in package
[`org.coliper.ibean.extension.custom`][_PkgCustomExtensionAPI]. A custom extension consists of
three parts:

1. the **extension interface**, which may be empty (a marker interface) or declare methods,
2. an **[`ExtensionHandler`][_ExtensionHandlerAPI]** that implements the behavior, as subclass
   of either `StatelessExtensionHandler` or `StatefulExtensionHandler`. It can implement the
   methods of the extension interface and intercept getter and setter calls,
3. the **registration** of both in the factory with an [`ExtensionSupport`][_ExtensionSupportAPI].

The following example trims all strings that are passed to setters:

```Java
// 1. the extension interface, here a marker interface
public interface Trimmed {
}

// 2. the handler; stateless as it does not need to store anything per bean
public class TrimmedHandler extends StatelessExtensionHandler {
    @Override
    public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
            Object newValue, Object beanInstance) {
        return newValue instanceof String ? ((String) newValue).trim() : newValue;
    }
}

// 3. registration, here in the compiling factory
IBeanFactory factory = CodegenIBeanFactory.builder()
        .withDefaultInterfaceSupport()
        .withInterfaceSupport(new ExtensionSupport(Trimmed.class, TrimmedHandler.class))
        .build();
IBean.setFactory(factory); // optional, to make it the factory of IBean.newOf()

// usage
public interface Comment extends Trimmed {
    String getText();
    void setText(String text);
}

Comment comment = factory.create(Comment.class);
comment.setText("  Hello  ");
comment.getText();     // "Hello"
```

Handlers that need to store data per bean (like `ModificationAware` stores the modification
flags) extend `StatefulExtensionHandler` instead. Then every bean gets its own handler
instance. Handler classes must be public and have a public constructor without parameters.

By default the data of a stateful handler is not part of `equals()`, `hashCode()` and
`toString()` of the bean. To include it, the handler overrides `fieldValuesForEquals()`
(used for `equals()` and `hashCode()`) and `fieldValuesForToString()`. Both return an
immutable map from names to values. The following handler counts the setter calls of a bean
and shows the count in `toString()`, without affecting `equals()`:

```Java
public interface Versioned {
    int version();
}

public class VersionedHandler extends StatefulExtensionHandler implements Versioned {
    private int version = 0;

    @Override
    public Object interceptSetterCall(IBeanContext<?> context, IBeanFieldMetaInfo fieldMeta,
            Object newValue, Object beanInstance) {
        this.version++;
        return newValue;
    }

    @Override
    public int version() {  // called for Versioned.version() of the bean
        return this.version;
    }

    @Override
    public Map<String, Object> fieldValuesForToString() {
        return Map.of("version", this.version);
    }
}

public interface Note extends Versioned {
    String getText();
    void setText(String text);
}

Note note = factory.create(Note.class);  // factory with VersionedHandler registered
note.setText("Hello");
note.version();     // 1
note.toString();    // "Note[text=Hello,version=1]"
```

The values follow the bean fields in `toString()`. Beans with a custom `_equals()` and
`_hashCode()` (see [Custom equals() and hashCode()](#custom-equals-and-hashcode)) only use
these methods, without handler data.

The same handler works with both factories; `ProxyIBeanFactory.builder()` has the same
`withInterfaceSupport()` method. The handlers are called in the order of their registration.
In `CodegenIBeanFactory` the built-in extension interfaces always come first, in
`ProxyIBeanFactory` the registration order applies to them as well. In `CodegenIBeanFactory`
the generated bean classes call the handlers directly, so getters and setters of beans without
custom extension interfaces are not affected.

The handlers of the built-in extension interfaces in package
[`org.coliper.ibean.proxy.handler`][_PkgHandlerAPI] are good examples to start from.


## Configuring IBean

### The Default Factory

`IBean.newOf()` delegates to a factory (an [`IBeanFactory`][_IBeanFactoryAPI]). The default
factory

* uses the classic bean style,
* supports all built-in extension interfaces,
* uses `ToStringStyle.SHORT_PREFIX_STYLE` for `toString()`, and
* compiles a plain Java class for each bean type at runtime (`CodegenIBeanFactory`). No JDK is
  needed for this, a JRE is sufficient.

### Creating Your Own Factory

To change any of these settings, build a factory with `CodegenIBeanFactory.builder()` and make
it the global factory of `IBean`, typically once at application start:

```Java
IBean.setFactory(CodegenIBeanFactory.builder()
        .withBeanStyleFluent()
        .withToStringStyle(ToStringStyle.MULTI_LINE_STYLE)
        .withDefaultInterfaceSupport()
        .build());
```

`IBean.resetToDefaultFactory()` restores the default factory.

You can also use a factory directly, without `IBean`, for example to inject it with your
dependency injection framework:

```Java
IBeanFactory factory = CodegenIBeanFactory.builder().withDefaultInterfaceSupport().build();
Person person = factory.create(Person.class);
```

The builder offers these settings:

| Builder method | Effect |
|---|---|
| `withBeanStyleClassic()` | classic JavaBean style (default) |
| `withBeanStyleClassicWithOptional()` | classic style with `Optional` getters |
| `withBeanStyleFluent()` | fluent style with `Optional` getters |
| `withBeanStyleCustom(style, generator)` | your own bean style |
| `withToStringStyle(style)` | format of `toString()` (default `SHORT_PREFIX_STYLE`) |
| `withDefaultInterfaceSupport()` | enables all built-in extension interfaces (JSON support only if the JSON library is available) |
| `withBuiltInInterfaceSupport(type)` | enables a single built-in extension interface |
| `withPersistentSourceCode(dir, charset)` | writes the generated source code to a directory |
| `withInMemorySourceCode()` | keeps generated source code in memory only (default) |

A newly built factory supports **no** extension interface unless you enable them with
`withDefaultInterfaceSupport()` or `withBuiltInInterfaceSupport(...)`. If a bean extends an
extension interface with methods (like `Freezable`) that is not enabled, the bean type is
rejected with an `InvalidIBeanTypeException`. Marker interfaces without methods (like
`NullSafe`) that are not enabled are silently ignored.

Beans created by different factories are not guaranteed to be equal. So use one factory for
all beans of your application, unless you have a good reason not to.

### Inspecting Generated Code

With `withPersistentSourceCode(directory, charset)` the factory writes the Java source code it
generates into the given directory. This can help to understand the behavior of beans or to
analyze problems.

### Environments Without Runtime Compilation

In a few environments classes cannot be compiled and loaded at runtime, for example in a
GraalVM native image. There the default factory automatically falls back to
`ProxyIBeanFactory`, which implements beans with Java dynamic proxies. It supports the same
bean interfaces, bean styles and extension interfaces, built-in as well as custom ones.
`CodegenIBeanFactory.isRuntimeCompilationAvailable()` tells you which case applies.

You can also configure the proxy based factory explicitly:

```Java
IBean.setFactory(ProxyIBeanFactory.builder()
        .withBeanStyle(BeanStyle.FLUENT)
        .withDefaultInterfaceSupport()
        .build());
```


## Thread Safety

* **Factories**, including the default factory behind `IBean.newOf()`, are thread safe and can
  be used from any number of threads.
* **Beans** behave like ordinary Java objects with fields: they are not synchronized. If a bean
  is modified by one thread and read by another, synchronize the access as you would for any
  other mutable object. Beans that are no longer modified after they were safely handed over
  to other threads (for example read-only views or frozen beans) can be read concurrently.


## Performance

* The implementation class of a bean type is created and compiled once, the first time the type
  is used. The very first bean type takes noticeably longer (typically a few hundred
  milliseconds, mostly for warming up the compiler). Each further bean type takes typically
  some milliseconds.
* After that, beans are plain Java classes. Getters and setters are ordinary field accesses
  without reflection.
* Each factory compiles its own implementation classes. So reuse one factory instead of
  creating new ones.
* `deepClone()` and the cycle detection of `equals()`, `hashCode()` and `toString()` keep
  some bookkeeping only while they are running.


## Similar Projects

There are several good libraries with a similar goal, to free developers from writing
boilerplate code for value objects:

* [Lombok][_LombokFramework] generates getters, setters and more into annotated classes by
  hooking into the compiler.
* [Immutables][_ImmutablesFramework] generates immutable implementations and builders from
  annotated abstract types with an annotation processor. Probably the most powerful library in
  this list.
* [AutoValue][_AutoValueFramework] from Google generates immutable value classes from annotated
  abstract classes with an annotation processor.
* [Joda-Beans][_JodaBeanFramework] generates bean code into your source files with a code
  generator.
* Java **records** are part of the language and are the simplest option for small immutable
  values.

*IBean* differs from these libraries mainly in these points:

* **No build-time code generation.** There is no annotation processor, compiler plugin or
  source generator. Implementations are created at runtime.
* **Interfaces instead of classes.** Bean types are interfaces, which allows multiple
  inheritance and composing beans from smaller parts.
* **No annotations.** Bean interfaces are plain Java.
* **Behavior by extension.** Features like immutability, change tracking or completeness checks
  are added by extending [extension interfaces](#extension-interfaces).


[_LombokFramework]: https://projectlombok.org
[_ImmutablesFramework]: https://immutables.github.io
[_AutoValueFramework]: https://github.com/google/auto/tree/main/value
[_JodaBeanFramework]: https://www.joda.org/joda-beans/
[_JacksonFramework]: https://github.com/FasterXML/jackson
[_GsonFramework]: https://github.com/google/gson
[_JavaTimeNaming]: https://docs.oracle.com/javase/tutorial/datetime/overview/naming.html
[_LombokWith]: https://projectlombok.org/features/With
[_ImmutablesCopy]: https://immutables.github.io/immutable.html#copy-methods
[_JEP468]: https://openjdk.org/jeps/468
[_BeyondRecords]: https://openjdk.org/projects/amber/design-notes/beyond-records
[_HappyCodersWithers]: https://www.happycoders.eu/java/withers-derived-record-creation/
[_JavaBeansSpec]: https://www.oracle.com/java/technologies/javase/javabeans-spec.html
[_ToStringStyle]: https://commons.apache.org/proper/commons-lang/apidocs/org/apache/commons/lang3/builder/ToStringStyle.html
[_PkgExtensionAPI]: $javadoc.url$/org/coliper/ibean/extension/package-summary.html
[_PkgHandlerAPI]: $javadoc.url$/org/coliper/ibean/proxy/handler/package-summary.html
[_BeanStyleApi]: $javadoc.url$/org/coliper/ibean/BeanStyle.html
[_IBeanFactoryAPI]: $javadoc.url$/org/coliper/ibean/IBeanFactory.html
[_PkgCustomExtensionAPI]: $javadoc.url$/org/coliper/ibean/extension/custom/package-summary.html
[_ExtensionHandlerAPI]: $javadoc.url$/org/coliper/ibean/extension/custom/ExtensionHandler.html
[_ExtensionSupportAPI]: $javadoc.url$/org/coliper/ibean/extension/custom/ExtensionSupport.html
[_Jackson2ModuleForIBeans]: $javadoc.url$/org/coliper/ibean/extension/Jackson2ModuleForIBeans.html
[_Jackson3ModuleForIBeans]: $javadoc.url$/org/coliper/ibean/extension/Jackson3ModuleForIBeans.html
[_GsonSerializerDeserializerForIBeans]: $javadoc.url$/org/coliper/ibean/extension/GsonSerializerDeserializerForIBeans.html
[_BeanStyleSample]: $source.url$/src/test/java/org/coliper/ibean/samples/FluentBeanStyleSample.java
[_UserGuideSample]: $source.url$/src/test/java/org/coliper/ibean/samples/UserGuideExamples.java
