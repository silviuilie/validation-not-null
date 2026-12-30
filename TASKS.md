# Tasks

> tasks-md v0.1 — format: ~/.claude/skills/tasks/references/spec.md

## Active

## Waiting On

## Someday

## Done

- [x] ~~**T-029 Upgrade to the commons release without StringTemplate**~~ (2026-12-29) - build
  - verify: repo: ! grep -q 'org.antlr' pom.xml
  - verify: repo: ! grep -q 'and StringTemplate' README.md
  - notes: Moved to commons 0.2.0: no StringTemplate or antlr in the jar (470 KB to about 21 KB), and validate returns a read-only list.
  - added: 2026-12-29 by claude

- [x] ~~**T-022 Repository hygiene: ignore IDE/macOS files, decide on .attic**~~ (2026-12-29) - cleanup
  - verify: repo: grep -qx '.idea/' .gitignore
  - verify: repo: grep -qx '.DS_Store' .gitignore
  - verify: repo: ! git ls-files --error-unmatch .attic/notNullProcessor.java
  - area: cleanup
  - added: 2026-12-25 by claude
  - notes: .gitignore lists only .m2/repository/ and target/, so .idea/
    and several .DS_Store files show as untracked; add .idea/, *.iml,
    .DS_Store (as notBlank does). .attic/notNullProcessor.java (an old
    @SupportedAnnotationTypes("*") version that also uses the debug log) is
    staged but not committed: unstage and delete it, or add .attic/ to
    .gitignore; git history is the better archive.

- [x] ~~**T-020 Clean up the README and fix the documented version**~~ (2026-12-29) - docs
  - verify: repo: ! grep -q 'Getting started' README.md
  - verify: repo: ! grep -q 'makeareadme' README.md
  - verify: repo: ! grep -q '0.0.2-SNAPSHOT' README.md
  - area: docs
  - added: 2026-12-25 by claude
  - notes: README shows version 0.0.2-SNAPSHOT; pom is 0.0.6-SNAPSHOT and
    the latest tag is 0.0.5. Show the latest release (or a placeholder
    that the release job fills in). Remove the commented-out GitLab
    template (from line 62). Document the processor setup from T-002.

- [x] ~~**T-017 Make notnull and notBlank usable in the same project**~~ (2026-12-29) - design
  - verify: manual: a consumer module depending on both notnull and notBlank, with a record using @notNull and @notBlank, compiles and both validations run
  - blocked-by: T-016 - needs the shared commons lib and its aggregating registry
  - area: design
  - added: 2026-12-25 by claude
  - notes: Besides the shared classes and SPI file (T-016), both processors
    generate <package>.<Class>ValidatorService for a record using both
    annotations (duplicate class). Rename to <Class>NotNullValidatorService
    and move notNull, notNullProcessor, notNullValidator to
    eu.pm.validation.notnull so the commons package isn't split. Same as
    notBlank T-019.
  - confirmed: manual by user 2026-12-29

- [x] ~~**T-028 Give notnull a stable JPMS module name**~~ (2026-12-29) - build
  - verify: repo: grep -q 'Automatic-Module-Name.eu.pm.validation.notnull./Automatic-Module-Name' pom.xml
  - notes: Automatic-Module-Name eu.pm.validation.notnull in the jar manifest (maven-jar-plugin; kept by shade), so modular apps write requires eu.pm.validation.notnull instead of a name derived from the jar file. A real module-info later (needs commons 0.1.1+, where validation-api is module eu.pm.validation) must keep this name.
  - added: 2026-12-29 by claude

- [x] ~~**T-015 Modernise the compiler setup**~~ (2026-12-29) - build
  - verify: repo: grep -q 'maven.compiler.release.25./maven.compiler.release' pom.xml
  - verify: repo: ! grep -q 'maven.compiler.source' pom.xml
  - verify: repo: ! grep -q '.source.24./source.' pom.xml
  - area: build
  - added: 2026-12-25 by claude
  - notes: Use maven.compiler.release instead of source/target; remove the
    commented-out compiler plugin block with source/target 24 (pom.xml
    85-94). Same as notBlank T-014.

- [x] ~~**T-027 Resolve validation-commons from the GitLab package registry in CI**~~ (2026-12-29) - build
  - verify: repo: grep -q 'api/v4/groups/' pom.xml
  - notes: notnull 0.1.0 depends on eu.pm.validation:validation-api and validation-processor, published by ../commons into its own project's package registry (commons T-005/T-006). Builds pass locally only because mvn install in ../commons put them in ~/.m2; CI and users can't resolve them. Add a repositories entry for the group-level endpoint (https://gitlab.com/api/v4/groups/<mt4321138/validation id>/-/packages/maven), which serves every project in the group, so users of notnull resolve validation-api too; check .m2/settings.xml's credentials for it. Release order: commons 0.1.0 first, then notnull 0.1.0 with validation-commons.version set to 0.1.0.
  - added: 2026-12-27 by claude

- [x] ~~**T-019 Small code cleanups**~~ (2026-12-27) - cleanup
  - verify: repo: ! grep -q 'import java.util.ServiceLoader;' src/main/resources/templates/notNullValidator.st
  - verify: repo: ! grep -rq 'TODO: document' src/main/java
  - area: cleanup
  - added: 2026-12-25 by claude
  - notes: writeSPI writer not in try-with-resources; template imports
    ServiceLoader unused and its own package; placeholder javadocs
    ("TODO: document", "TODO : comment !"); notNull annotation and
    notNullValidator have no javadoc (notBlank's versions do; copy the
    style); validatorClass as a record. Same as notBlank T-016.

- [x] ~~**T-018 Remove dead code from DefaultValidatorServiceRegistry**~~ (2026-12-27) - cleanup
  - verify: repo: ! grep -q 'registerAll' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - verify: repo: ! grep -q 'KNOWN_VALIDATORS' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - blocked-by: T-016 - the registry moves to validation-api (commons T-002)
  - area: cleanup
  - added: 2026-12-25 by claude
  - notes: registerAll() is unused and wrong (getClass() on a Class gives
    Class.class); KNOWN_VALIDATORS is only used there. Likely disappears
    with T-016. Same as notBlank T-015.

- [x] ~~**T-009 Match a ValidatorService to its type with an explicit method, not a type-name string**~~ (2026-12-27) - runtime
  - verify: repo: ! grep -q 'getTypeName().contains' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - blocked-by: T-016 - fixed in validation-api (commons T-002); done when notnull uses it
  - area: runtime
  - added: 2026-12-25 by claude
  - notes: Add `Class<T> type()` to ValidatorService, emit it from the
    template. Moves to commons with T-016. Same as notBlank T-008.

- [x] ~~**T-008 Load validator services once, thread-safely, without self-registration**~~ (2026-12-27) - runtime
  - verify: repo: test ! -f src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - blocked-by: T-016 - fixed in validation-api (commons T-002); done when notnull uses it
  - area: runtime
  - added: 2026-12-25 by claude
  - notes: Every getValidatorService call reloads and instantiates every
    service; each constructor registers itself into a static,
    non-thread-safe LinkedHashMap via a fresh registry. Load once into a
    ConcurrentHashMap; drop register() from the template and
    ValidatorService. Moves to commons with T-016. Same as notBlank T-007.

- [x] ~~**T-013 Load the StringTemplate from the processor's own class loader**~~ (2026-12-27) - processor
  - verify: repo: ! grep -rq 'STRawGroupDir' src/main/java
  - blocked-by: T-026 - fixed in validation-processor (commons T-003)
  - area: processor
  - added: 2026-12-25 by claude
  - notes: Not confirmed. STRawGroupDir("templates") uses the context class
    loader, which inside javac may not be the processor's (notably with
    annotationProcessorPaths, T-002). Load via
    getClass().getResource("/templates/notNullValidator.st"). Same as
    notBlank T-012.

- [x] ~~**T-024 Bundle validation-processor and ST4 into the jar (shade + relocate)**~~ (2026-12-27) - build
  - verify: repo: grep -q 'maven-shade-plugin' pom.xml
  - verify: repo: grep -q 'relocation' pom.xml
  - blocked-by: T-026 - the processor must use validation-processor first
  - area: build
  - added: 2026-12-25 by claude
  - notes: T-014 made ST4 optional, so annotationProcessorPaths no longer
    pulls it in and consumers must list org.antlr:ST4 themselves (README,
    checked 2026-12-25). With commons: shade validation-processor + ST4 +
    antlr-runtime into the notnull jar, relocated to
    eu.pm.validation.notnull.shaded (config in ../commons README, commons
    T-004); validation-api stays a normal dependency. Then users need one
    annotationProcessorPaths entry: drop the ST4 entry from the README.

- [x] ~~**T-016 Move notnull onto validation-commons (first validator to move)**~~ (2026-12-27) - design
  - verify: repo: grep -q 'artifactId.validation-api./artifactId' pom.xml
  - verify: repo: test ! -f src/main/java/eu/pm/validation/ValidatorService.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/Validator.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/ValidatorServiceRegistry.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/validatorClass.java
  - verify: repo: test ! -f src/main/resources/META-INF/services/eu.pm.validation.ValidatorServiceRegistry
  - blocked-by: T-025 - classes first move to their own package
  - blocked-by: T-026 - processor rebuilt on the shared base
  - area: design
  - added: 2026-12-25 by claude
  - notes: Design (decided 2026-12-27): validators stay separate artifacts
    users add by hand; ../commons (eu.pm.validation:validation-commons)
    holds validation-api (runtime: ValidatorService with type(),
    ValidatorProvider SPI, the one aggregating registry) and
    validation-processor (shared processor base). See ../commons/TASKS.md
    T-002, T-003. notnull is the first validator moved; notBlank follows
    (its T-020). Steps here: depend on validation-api (normal compile
    scope, users get it transitively); delete the five "common" classes
    and the registry services file; then T-025, T-026, T-024. Build
    against commons 0.1.0-SNAPSHOT (mvn install in ../commons) until
    commons T-006 releases it. Breaking for users (package and generated
    class names change): release as a minor bump with a note, and update
    the README example (registry import, @notNull import).

- [x] ~~**T-026 Rebuild notNullProcessor on the shared ConstraintProcessor, with its own services file**~~ (2026-12-27) - processor
  - verify: repo: grep -rq 'extends ConstraintProcessor' src/main/java
  - verify: repo: test -f src/main/resources/META-INF/services/eu.pm.validation.ValidatorProvider
  - verify: repo: grep -rq 'PersonNotNullValidator' src/test/java
  - blocked-by: T-025 - uses the new package
  - area: processor
  - added: 2026-12-27 by claude
  - notes: Needs commons T-003. notNullProcessor shrinks to its
    configuration: annotation notNull, constraint name NotNull, template,
    service interface NotNullValidatorService (extends ValidatorService,
    in eu.pm.validation.notnull), primitive warning on. Add
    NotNullProvider implements ValidatorProvider (loads
    ServiceLoader.load(NotNullValidatorService)), listed in the static
    META-INF/services/eu.pm.validation.ValidatorProvider. The processor now
    writes META-INF/services/eu.pm.validation.notnull.NotNullValidatorService
    and generates PersonNotNullValidator. Keep NotNullProcessorTest as
    notnull-specific tests (null checks, message, primitives); the generic
    ones move to commons.

- [x] ~~**T-025 Move notnull's own classes to package eu.pm.validation.notnull**~~ (2026-12-27) - design
  - verify: repo: test -f src/main/java/eu/pm/validation/notnull/notNull.java
  - verify: repo: test -f src/main/java/eu/pm/validation/notnull/notNullValidator.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/notNull.java
  - area: design
  - added: 2026-12-27 by claude
  - notes: notNull, notNullValidator, notNullProcessor (and the test) to
    eu.pm.validation.notnull, so package eu.pm.validation belongs only to
    validation-api (no split package; needed for module-info later).
    Update @SupportedAnnotationTypes, the template imports and
    META-INF/services/javax.annotation.processing.Processor. Note that
    javax.annotation.processing.Processor is still untracked in git as of
    2de0f88: commit it first.

- [x] ~~**T-021 Warn when @notNull is put on a primitive**~~ (2026-12-26) - processor
  - verify: repo: grep -rq 'primitiveParameter' src/test/java
  - blocked-by: T-004 - verified by a processor test
  - area: processor
  - added: 2026-12-25 by claude
  - notes: notNullProcessor accepts any type. On an int/boolean/... the
    generated code autoboxes the value, which is never null, so the check
    silently does nothing. Emit a WARNING (or ERROR) on the element when
    element.asType().getKind().isPrimitive(). Test name: primitiveParameter.

- [x] ~~**T-012 Don't keep stale entries in the generated services file**~~ (2026-12-26) - processor
  - verify: repo: grep -rq 'staleServiceEntry' ../commons/validation-processor/src/test/java
  - blocked-by: T-004 - verified by a processor test
  - area: processor
  - added: 2026-12-25 by claude
  - notes: getPreviousServices() keeps lines for deleted/renamed classes
    after an incremental build, so ServiceLoader throws
    ServiceConfigurationError at runtime. Keep only entries whose class
    still exists. Same as notBlank T-011.

- [x] ~~**T-011 Keep field order deterministic (LinkedHashSet)**~~ (2026-12-26) - processor
  - verify: repo: ! grep -rq 'new HashSet..()' src/main/java
  - area: processor
  - added: 2026-12-25 by claude
  - notes: arguments values and newClasses are HashSets (lines 64, 87), so
    error order and generation order vary. Same as notBlank T-010.

- [x] ~~**T-010 Honour the annotation's message() attribute**~~ (2026-12-26) - processor
  - verify: repo: grep -rq 'customMessage' src/test/java
  - blocked-by: T-004 - verified by a processor test
  - area: processor
  - added: 2026-12-25 by claude
  - notes: notNull.message() is never read; the validator always says
    "<name> must not be null". Pass it per field through the template.
    Same as notBlank T-009.

- [x] ~~**T-006 Generate compilable code for nested types, plain classes and the default package**~~ (2026-12-26) - processor
  - verify: repo: grep -rq 'nestedRecord' ../commons/validation-processor/src/test/java
  - verify: repo: grep -rq 'plainClassWithPrivateFields' ../commons/validation-processor/src/test/java
  - verify: repo: grep -rq 'defaultPackage' ../commons/validation-processor/src/test/java
  - blocked-by: T-004 - verified by processor tests
  - area: processor
  - added: 2026-12-25 by claude
  - notes: Nested record: `Inner` not in scope in the generated class.
    Plain class: template reads `object.field`, private fields don't
    compile. Non-constructor method parameters are collected as fields
    (isConstructor() unused). Default package emits `package ;`. Same as
    notBlank T-005.

- [x] ~~**T-005 Key collected fields by qualified class name, not simple name**~~ (2026-12-26) - processor
  - verify: repo: grep -rq 'sameSimpleNameInTwoPackages' ../commons/validation-processor/src/test/java
  - blocked-by: T-004 - verified by a processor test
  - area: processor
  - added: 2026-12-25 by claude
  - notes: notNullProcessor.java:81-88 keys `arguments` by simple name, so
    a.Person and b.Person get merged field sets and generated code that
    doesn't compile. Key by TypeElement / qualified name. Same as notBlank
    T-004.

- [x] ~~**T-004 Add processor tests (compile-testing) and a test source tree**~~ (2026-12-26) - tests
  - verify: repo: test -d src/test/java
  - verify: repo: grep -q 'compile-testing' pom.xml
  - area: tests
  - added: 2026-12-25 by claude
  - notes: No tests. Add compile-testing (or a javax.tools.JavaCompiler
    harness): a record with @notNull fields generates the validator and the
    SPI file; validate() reports nulls and passes non-null values. Later
    tasks (T-005, T-006, T-010, T-012, T-021) are verified by named tests
    here. Replace junit-jupiter-engine + junit-jupiter-api 5.9.1 with a
    current junit-jupiter (or the junit-bom); pin maven-surefire-plugin.
    Same as notBlank T-003.

- [x] ~~**T-007 getValidatorService must not return null for types without @notNull**~~ (2026-12-26) - runtime
  - verify: repo: ! grep -q 'return (ValidatorService.T.) validators.get(type);' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - area: runtime
  - added: 2026-12-25 by claude
  - notes: The README example NPEs for a type without a generated
    validator. Return a no-op service or Optional. Moves to commons with
    T-016. Same as notBlank T-006.

- [x] ~~**T-003 Processor errors crash with NoSuchElementException instead of being reported**~~ (2026-12-25) - processor
  - verify: repo: ! grep -rq 'getRootElements().stream().findFirst().get()' src/main/java
  - area: processor
  - added: 2026-12-25 by claude
  - notes: notNullProcessor.java:120, :165, :209. Files are written only in
    the processingOver() round, where getRootElements() is empty, so
    .findFirst().get() throws and hides the real IOException. Use
    messager.printMessage(Kind.ERROR, msg) without an element. Same as
    notBlank T-002.

- [x] ~~**T-002 Register the annotation processor so consumers actually run it**~~ (2026-12-25) - build
  - verify: repo: test -f src/main/resources/META-INF/services/javax.annotation.processing.Processor
  - verify: repo: grep -qx 'eu.pm.validation.notnull.notNullProcessor' src/main/resources/META-INF/services/javax.annotation.processing.Processor
  - verify: repo: grep -q '.proc.none./proc.' pom.xml
  - verify: repo: grep -q 'annotationProcessorPaths' README.md
  - area: build
  - added: 2026-12-25 by claude
  - notes: No META-INF/services/javax.annotation.processing.Processor, so
    javac never discovers notNullProcessor from the dependency alone; and
    since JDK 23 javac no longer runs class-path processors by default.
    Add the services file; set <proc>none</proc> on this project's own
    compiler plugin (otherwise javac finds the services file in
    target/classes before the processor is compiled); document the consumer
    setup in README (compile-scope dependency plus
    maven-compiler-plugin <annotationProcessorPaths>, or -proc:full).
    Same as notBlank T-001.

- [x] ~~**T-001 Remove the hard-coded debug log from the processor**~~ (2026-12-25) - processor, blocker
  - verify: repo: ! grep -rq 'notNull-tests' src/main
  - verify: repo: ! grep -rq 'writerBuffer' src/main
  - verify: repo: ! grep -rq 'org.apache.commons.io' src/main
  - area: processor
  - added: 2026-12-25 by claude
  - notes: notNullProcessor.java:91-96 calls writerBuffer() for every
    @notNull parameter; :128-136 writes
    /Users/silviu/Projects/validation/notNull-tests/processN.log with
    commons-io FileUtils.write and turns any IOException into a
    RuntimeException. Works on this Mac only; on any other machine or CI
    runner the directory can't be created, so every compile that uses
    @notNull crashes. Present in the released tag 0.0.5 and in HEAD. If
    tracing is still wanted, use messager.printMessage(Kind.NOTE, ...) behind
    a processor option (-Anotnull.debug=true, declared with
    @SupportedOptions). Then publish a fixed release (T-023).

- [x] ~~**T-014 Stop leaking build-only dependencies to consumers**~~ (2026-12-25) - build
  - verify: repo: ! grep -q 'artifactId.commons-io./artifactId' pom.xml
  - verify: repo: ! grep -q 'artifactId.ST4./artifactId' pom.xml
  - blocked-by: T-001 - commons-io is only used by the debug log
  - area: build
  - added: 2026-12-25 by claude
  - notes: commons-io goes to every consumer's runtime classpath; it's
    only used by the debug log. ST4 is only needed at compile time: mark it
    optional or shade it. Same as notBlank T-013.

- [x] ~~**T-023 Publish a release without the debug log**~~ (2026-12-25) - release
  - verify: manual: a release newer than 0.0.5 exists in the GitLab package registry and its sources jar contains no 'notNull-tests'
  - blocked-by: T-001 - the fix has to be in first
  - area: release
  - added: 2026-12-25 by claude
  - notes: 0.0.5 crashes every consumer compile outside this Mac (T-001).
    Commit the fix as `fix:` so semantic-release computes a patch, run the
    manual mvn-release job on main, and consider deleting or marking 0.0.5
    as broken in the GitLab release notes.
  - confirmed: manual by user 2026-12-25

## Runners
