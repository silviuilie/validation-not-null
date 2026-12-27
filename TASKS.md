# Tasks

> tasks-md v0.1 — format: ~/.claude/skills/tasks/references/spec.md

## Active

- [ ] **T-008 Load validator services once, thread-safely, without self-registration** - runtime
  - verify: repo: grep -q 'ConcurrentHashMap' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - area: runtime
  - added: 2026-12-25 by claude
  - notes: Every getValidatorService call reloads and instantiates every
    service; each constructor registers itself into a static,
    non-thread-safe LinkedHashMap via a fresh registry. Load once into a
    ConcurrentHashMap; drop register() from the template and
    ValidatorService. Moves to commons with T-016. Same as notBlank T-007.

- [ ] **T-009 Match a ValidatorService to its type with an explicit method, not a type-name string** - runtime
  - verify: repo: ! grep -q 'getTypeName().contains' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - area: runtime
  - added: 2026-12-25 by claude
  - notes: Add `Class<T> type()` to ValidatorService, emit it from the
    template. Moves to commons with T-016. Same as notBlank T-008.

- [ ] **T-013 Load the StringTemplate from the processor's own class loader** - processor
  - verify: repo: ! grep -q 'new STRawGroupDir(' src/main/java/eu/pm/validation/notNullProcessor.java
  - area: processor
  - added: 2026-12-25 by claude
  - notes: Not confirmed. STRawGroupDir("templates") uses the context class
    loader, which inside javac may not be the processor's (notably with
    annotationProcessorPaths, T-002). Load via
    getClass().getResource("/templates/notNullValidator.st"). Same as
    notBlank T-012.

- [ ] **T-015 Modernise the compiler setup** - build
  - verify: repo: grep -q 'maven.compiler.release.25./maven.compiler.release' pom.xml
  - verify: repo: ! grep -q 'maven.compiler.source' pom.xml
  - verify: repo: ! grep -q '.source.24./source.' pom.xml
  - area: build
  - added: 2026-12-25 by claude
  - notes: Use maven.compiler.release instead of source/target; remove the
    commented-out compiler plugin block with source/target 24 (pom.xml
    85-94). Same as notBlank T-014.

- [ ] **T-016 Extract the common classes into a shared commons lib with one aggregating registry** - design
  - verify: repo: grep -q 'validation-commons' pom.xml
  - verify: repo: test ! -f src/main/java/eu/pm/validation/ValidatorService.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/Validator.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/ValidatorServiceRegistry.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - verify: repo: test ! -f src/main/java/eu/pm/validation/validatorClass.java
  - area: design
  - added: 2026-12-25 by claude
  - notes: Validator, ValidatorService, ValidatorServiceRegistry and
    validatorClass are byte-identical with notBlank;
    DefaultValidatorServiceRegistry differs only in KNOWN_VALIDATORS; the
    META-INF/services/eu.pm.validation.ValidatorServiceRegistry resource is
    identical. All are marked "// common: ... TODO: extract?". Design (full
    write-up in notBlank TASKS.md T-020): new artifact
    eu.pm.validation:validation-commons with Validator, ValidatorService
    (with type()), a ValidatorProvider SPI, and the single registry that
    loads every provider and returns one composite validator per type
    (notNull + notBlank + ...). This lib then ships a static
    META-INF/services/eu.pm.validation.ValidatorProvider naming
    eu.pm.validation.notnull.NotNullProvider, and its processor writes
    META-INF/services/eu.pm.validation.notnull.NotNullValidatorService
    instead of the shared eu.pm.validation.ValidatorService file, so it no
    longer clashes with notBlank's processor in one compilation.

- [ ] **T-017 Make notnull and notBlank usable in the same project** - design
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

- [ ] **T-018 Remove dead code from DefaultValidatorServiceRegistry** - cleanup
  - verify: repo: ! grep -q 'registerAll' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - verify: repo: ! grep -q 'KNOWN_VALIDATORS' src/main/java/eu/pm/validation/DefaultValidatorServiceRegistry.java
  - area: cleanup
  - added: 2026-12-25 by claude
  - notes: registerAll() is unused and wrong (getClass() on a Class gives
    Class.class); KNOWN_VALIDATORS is only used there. Likely disappears
    with T-016. Same as notBlank T-015.

- [ ] **T-019 Small code cleanups** - cleanup
  - verify: repo: ! grep -q 'import java.util.ServiceLoader;' src/main/resources/templates/notNullValidator.st
  - verify: repo: ! grep -rq 'TODO: document' src/main/java
  - area: cleanup
  - added: 2026-12-25 by claude
  - notes: writeSPI writer not in try-with-resources; template imports
    ServiceLoader unused and its own package; placeholder javadocs
    ("TODO: document", "TODO : comment !"); notNull annotation and
    notNullValidator have no javadoc (notBlank's versions do; copy the
    style); validatorClass as a record. Same as notBlank T-016.

- [ ] **T-020 Clean up the README and fix the documented version** - docs
  - verify: repo: ! grep -q 'Getting started' README.md
  - verify: repo: ! grep -q 'makeareadme' README.md
  - verify: repo: ! grep -q '0.0.2-SNAPSHOT' README.md
  - area: docs
  - added: 2026-12-25 by claude
  - notes: README shows version 0.0.2-SNAPSHOT; pom is 0.0.6-SNAPSHOT and
    the latest tag is 0.0.5. Show the latest release (or a placeholder
    that the release job fills in). Remove the commented-out GitLab
    template (from line 62). Document the processor setup from T-002.

- [ ] **T-022 Repository hygiene: ignore IDE/macOS files, decide on .attic** - cleanup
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

- [ ] **T-024 Bundle ST4 into the jar so consumers need a single processor path entry** - build
  - verify: repo: grep -q 'maven-shade-plugin' pom.xml
  - notes: T-014 made ST4 optional, so annotationProcessorPaths no longer pulls it in transitively and the processor fails with 'Provider eu.pm.validation.notNullProcessor could not be instantiated' unless the consumer also lists org.antlr:ST4 (now in the README, checked 2026-12-25 with a consumer build). Shade and relocate ST4 + antlr-runtime (e.g. to eu.pm.validation.shaded) so one path entry is enough, then drop the ST4 entry from the README. Same applies to notBlank T-013.
  - added: 2026-12-25 by claude

## Waiting On

## Someday

## Done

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
  - verify: repo: grep -rq 'staleServiceEntry' src/test/java
  - blocked-by: T-004 - verified by a processor test
  - area: processor
  - added: 2026-12-25 by claude
  - notes: getPreviousServices() keeps lines for deleted/renamed classes
    after an incremental build, so ServiceLoader throws
    ServiceConfigurationError at runtime. Keep only entries whose class
    still exists. Same as notBlank T-011.

- [x] ~~**T-011 Keep field order deterministic (LinkedHashSet)**~~ (2026-12-26) - processor
  - verify: repo: ! grep -q 'new HashSet..()' src/main/java/eu/pm/validation/notNullProcessor.java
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
  - verify: repo: grep -rq 'nestedRecord' src/test/java
  - verify: repo: grep -rq 'plainClassWithPrivateFields' src/test/java
  - verify: repo: grep -rq 'defaultPackage' src/test/java
  - blocked-by: T-004 - verified by processor tests
  - area: processor
  - added: 2026-12-25 by claude
  - notes: Nested record: `Inner` not in scope in the generated class.
    Plain class: template reads `object.field`, private fields don't
    compile. Non-constructor method parameters are collected as fields
    (isConstructor() unused). Default package emits `package ;`. Same as
    notBlank T-005.

- [x] ~~**T-005 Key collected fields by qualified class name, not simple name**~~ (2026-12-26) - processor
  - verify: repo: grep -rq 'sameSimpleNameInTwoPackages' src/test/java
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
  - verify: repo: ! grep -q 'getRootElements().stream().findFirst().get()' src/main/java/eu/pm/validation/notNullProcessor.java
  - area: processor
  - added: 2026-12-25 by claude
  - notes: notNullProcessor.java:120, :165, :209. Files are written only in
    the processingOver() round, where getRootElements() is empty, so
    .findFirst().get() throws and hides the real IOException. Use
    messager.printMessage(Kind.ERROR, msg) without an element. Same as
    notBlank T-002.

- [x] ~~**T-002 Register the annotation processor so consumers actually run it**~~ (2026-12-25) - build
  - verify: repo: test -f src/main/resources/META-INF/services/javax.annotation.processing.Processor
  - verify: repo: grep -qx 'eu.pm.validation.notNullProcessor' src/main/resources/META-INF/services/javax.annotation.processing.Processor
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
  - verify: repo: grep -A4 'artifactId.ST4./artifactId' pom.xml | grep -q 'optional.true./optional'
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
