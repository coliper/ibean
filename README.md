# Coliper IBean

*IBean* lets you declare Java beans, [DTOs][_DTO] and [value objects][_ValueObject] as plain
Java **interfaces**. *IBean* provides the implementation: fields, getters and setters, plus
`equals`, `hashCode` and `toString`.

*IBean* is mainly meant as a **replacement for [Lombok][_LombokFramework]**, and as an option
**where Java records fall short**. It needs no annotation processor, no IDE plugin and no build
step: the code you write is ordinary Java that every tool understands.


## At a Glance

Declare the bean as an interface:

```Java
public interface Person {
    String getName();
    void setName(String name);

    LocalDate getDateOfBirth();
    void setDateOfBirth(LocalDate dateOfBirth);
}
```

Create and use instances:

```Java
Person person = IBean.newOf(Person.class);
person.setName("John");
person.setDateOfBirth(LocalDate.of(1977, 1, 1));

person.getName();   // "John"
person.toString();  // "Person[dateOfBirth=1977-01-01,name=John]"
```

Two beans with equal field values are `equal` and have the same `hashCode`. *IBean* creates
the implementation class at runtime, when a bean type is used for the first time.


## Why *IBean*?

### Instead of Lombok

* **No compiler magic.** Lombok hooks into the Java compiler to add code that is not in your
  source files. *IBean* beans are plain interfaces: what you see is what you get, in every IDE,
  build tool and code analysis tool, without plugins or annotation processing.
* **No annotations needed.** There is nothing to configure and no list of bean types to
  maintain. Declare an interface and use it.
* **Multiple inheritance.** Interfaces can extend several other interfaces, so you can build
  bean types from smaller, reusable parts (like `Named`, `Identifiable`, `Timestamped`).
* **Add behavior by extending an interface.** Built-in *extension interfaces* add features to a
  bean just by being extended, for example immutability after `freeze()`, tracking of modified
  fields, completeness checks or deep cloning.

### Where Java Records Fall Short

Records are great for small immutable values, and you should use them there. They become hard
to work with in other situations:

| You need... | Records | *IBean* |
|---|---|---|
| Mutable beans (forms, entities, frameworks that call setters) | not possible | yes |
| Setting values by name, step by step, or only some of them | only via a constructor with *all* values in fixed order | yes, also with fluent setters and builders |
| Optional fields | no special support | `Optional` getters, completeness checks |
| Inheritance between data types | records cannot extend other types | interfaces extend interfaces |
| A modified copy of a value | call the constructor again with all values | `clone()` plus setters |
| Immutability after initialization, change tracking, null checks | write it yourself | built-in extension interfaces |


## Getting Started

*IBean* requires **Java 17** or newer.

**Gradle** (`build.gradle`):

```groovy
    implementation 'org.coliper:ibean:0.9.0'
```

**Maven** (`pom.xml`):

```xml
    <dependency>
      <groupId>org.coliper</groupId>
      <artifactId>ibean</artifactId>
      <version>0.9.0</version>
    </dependency>
```

The libraries *IBean* needs are added automatically by Maven or Gradle. [Gson][_GsonFramework]
and [Jackson][_JacksonFramework] are optional: add them to your build only if you want to use
*IBean*'s [JSON support][_UG_Json]. Then declare an interface and create instances with
`IBean.newOf(...)`, as shown above.


## Feature Overview

* **[Bean interfaces][_UG_BeanInterfaces]:** getters and setters, any depth of interface
  inheritance, default methods for derived values, read-only views.
* **[Object methods][_UG_ObjectMethods]:** `equals`, `hashCode` and `toString` out of the box,
  customizable, safe for cyclic references.
* **[Bean styles][_UG_BeanStyles]:** the classic JavaBean style (`getName`/`setName`) or a
  fluent style (`name()`/`name(String)`) with chained setters and `Optional` getters.
* **[Extension interfaces][_UG_Extensions]:** `NullSafe`, `Freezable`, `TempFreezable`,
  `ModificationAware`, `Completable`, `LazyInit`, `CloneableBean` and more.
* **[JSON support][_UG_Json]:** integration with [Jackson][_JacksonFramework] 3 and 2 and
  [Gson][_GsonFramework].


## Documentation

* **[User Guide][_UserGuide]:** everything about *IBean*, with many examples. Start here.
* **[API documentation][_PkgIbeanAPI]:** Javadoc of all public classes.
* **Samples:** [user guide examples][_UserGuideSample] (all examples of the user guide as
  executable tests) and a [sample with fluent bean style and immutable beans][_BeanStyleSample].


## Alternative Frameworks

Other good frameworks that generate value object code are [Lombok][_LombokFramework],
[Immutables][_ImmutablesFramework], [AutoValue][_AutoValueFramework] and
[Joda-Beans][_JodaBeanFramework]. Unlike *IBean* they generate code at build time (annotation
processors or compiler plugins) and mostly use annotated classes. *IBean* needs neither: you
declare interfaces, and the implementation is created at runtime. See the
[user guide][_UG_Similar] for a more detailed comparison.


## License

*IBean* is licensed under the [Apache License, Version 2.0][_License].


[_DTO]: https://en.wikipedia.org/wiki/Data_transfer_object
[_ValueObject]: https://martinfowler.com/bliki/ValueObject.html
[_GsonFramework]: https://github.com/google/gson
[_JacksonFramework]: https://github.com/FasterXML/jackson
[_AutoValueFramework]: https://github.com/google/auto/tree/main/value
[_JodaBeanFramework]: https://www.joda.org/joda-beans/
[_ImmutablesFramework]: https://immutables.github.io
[_LombokFramework]: https://projectlombok.org
[_License]: http://www.apache.org/licenses/LICENSE-2.0.txt
[_PkgIbeanAPI]: https://static.javadoc.io/org.coliper/ibean/0.9.0/org/coliper/ibean/package-summary.html
[_UserGuide]: https://coliper.github.io/ibean/userguide.html
[_UG_BeanInterfaces]: https://coliper.github.io/ibean/userguide.html#defining-bean-interfaces
[_UG_ObjectMethods]: https://coliper.github.io/ibean/userguide.html#behaviour-of-object-methods
[_UG_BeanStyles]: https://coliper.github.io/ibean/userguide.html#bean-styles
[_UG_Extensions]: https://coliper.github.io/ibean/userguide.html#extension-interfaces
[_UG_Json]: https://coliper.github.io/ibean/userguide.html#json-support
[_UG_Similar]: https://coliper.github.io/ibean/userguide.html#similar-projects
[_BeanStyleSample]: https://github.com/coliper/ibean/blob/v0.9.0/src/test/java/org/coliper/ibean/samples/FluentBeanStyleSample.java
[_UserGuideSample]: https://github.com/coliper/ibean/blob/v0.9.0/src/test/java/org/coliper/ibean/samples/UserGuideExamples.java
