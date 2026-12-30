[![Latest Release](https://gitlab.com/mt4321138/validation/notnull/-/badges/release.svg)](https://gitlab.com/mt4321138/validation/notnull/-/releases)



# notNull



annotation [Processor](https://docs.oracle.com/en/java/javase/25/docs/api/java.compiler/javax/annotation/processing/Processor.html) to be used at compile time to add [@NotNull](https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1.html#builtinconstraints-notnull) like support by generating validator services.

## How To Use 

add the dependency (it brings `validation-api`, the runtime part shared by all
`eu.pm.validation` validators, see [validation commons](https://gitlab.com/mt4321138/validation/commons)):

```xml

<dependency>
    <groupId>eu.pm.validation</groupId>
    <artifactId>notNull</artifactId>
    <version>0.1.1-SNAPSHOT</version>
</dependency>

```

and the repository it is published in:

```xml

<repositories>
    <repository>
        <id>gitlab-validation</id>
        <url>https://gitlab.com/api/v4/groups/121471238/-/packages/maven</url>
    </repository>
</repositories>

```

enable the annotation processor (since JDK 23 javac no longer runs processors it finds on the class path):

```xml

<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <annotationProcessorPaths>
            <path>
                <groupId>eu.pm.validation</groupId>
                <artifactId>notNull</artifactId>
                <version>0.1.1-SNAPSHOT</version> <!-- same version as the dependency -->
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>

```

The shared processor base is bundled inside the notNull jar, so this one entry is
enough.
(without Maven: `javac --processor-path notNull.jar:validation-api.jar ...`)

mark your record components (or constructor parameters) with `@notNull`
```java

import eu.pm.validation.notnull.notNull;

public record Person(
        @notNull String firstName,
        String lastName,
        @notNull(message = "is required") String address
) {}

```

The processor generates `PersonNotNullValidator` next to `Person`. Ask the
registry for a type's validation; it combines the checks of every
`eu.pm.validation` validator on the class path:

```java

import eu.pm.validation.ValidatorServiceRegistry;

        List<String> errors = ValidatorServiceRegistry.get()
                .getValidatorService(Person.class)
                .validate(new Person(null, null, null));

        System.out.println(errors);   // [firstName must not be null, address is required]
        
```

### Upgrading from 0.1.0

The artifact is now `notNull`; up to 0.1.0 it was `notnull`. Change the
`artifactId` in both places. The package `eu.pm.validation.notnull` stays.

The list returned by `validate` is now read-only; copy it if you need to change it.

### Upgrading from 0.0.x

0.1.0 moves to [validation commons](https://gitlab.com/mt4321138/validation/commons):

- `@notNull` is now `eu.pm.validation.notnull.notNull`;
- generated classes are called `PersonNotNullValidator` (was `PersonValidatorService`);
- get the registry with `ValidatorServiceRegistry.get()`;
- drop the `org.antlr:ST4` entry from `annotationProcessorPaths`.

## Contributing

Building, commit messages and releases: see [CONTRIBUTING.md](CONTRIBUTING.md).
