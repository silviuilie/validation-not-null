package eu.pm.validation;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static com.google.testing.compile.Compiler.javac;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs {@link notNullProcessor} on in-memory sources (compile-testing) and checks
 * the generated validator services, the generated SPI file and, by loading the
 * compiled classes, what the validators report at runtime.
 */
class NotNullProcessorTest {

    private static final String SPI_FILE = notNullProcessor.SPI_FILE;

    private static final JavaFileObject PERSON = JavaFileObjects.forSourceString("demo.Person", """
            package demo;

            import eu.pm.validation.notNull;

            public record Person(@notNull String firstName, String lastName, @notNull String address) {}
            """);

    @Test
    void recordGeneratesValidatorAndServiceFile() throws IOException {
        Compilation compilation = compile(PERSON);

        assertThat(compilation).succeeded();
        assertThat(compilation).generatedSourceFile("demo.PersonValidatorService");
        assertEquals(List.of("demo.PersonValidatorService"), serviceFileLines(compilation));
    }

    @Test
    void validateReportsOnlyNullAnnotatedFields() throws Exception {
        Compilation compilation = compile(PERSON);
        assertThat(compilation).succeeded();
        ClassLoader classes = classLoader(compilation);

        ValidatorService<Object> validator = validator(classes, "demo.PersonValidatorService");

        assertEquals(
                Set.of("firstName must not be null", "address must not be null"),
                new HashSet<>(validator.validate(newRecord(classes, "demo.Person", null, null, null))),
                "both @notNull fields are null; lastName is not annotated");
        assertEquals(
                List.of("firstName must not be null"),
                validator.validate(newRecord(classes, "demo.Person", null, null, "street")));
        assertEquals(
                List.of(),
                validator.validate(newRecord(classes, "demo.Person", "Ada", null, "street")));
    }

    /** T-005: two classes with the same simple name must not share their field lists. */
    @Test
    void sameSimpleNameInTwoPackages() throws Exception {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("a.Person", """
                        package a;
                        import eu.pm.validation.notNull;
                        public record Person(@notNull String name) {}
                        """),
                JavaFileObjects.forSourceString("b.Person", """
                        package b;
                        import eu.pm.validation.notNull;
                        public record Person(@notNull String email) {}
                        """));

        assertThat(compilation).succeeded();
        assertEquals(Set.of("a.PersonValidatorService", "b.PersonValidatorService"),
                new HashSet<>(serviceFileLines(compilation)));

        String a = generatedSource(compilation, "a.PersonValidatorService");
        String b = generatedSource(compilation, "b.PersonValidatorService");
        assertTrue(a.contains("object.name()") && !a.contains("email"), a);
        assertTrue(b.contains("object.email()") && !b.contains("name()"), b);

        ClassLoader classes = classLoader(compilation);
        assertEquals(List.of("name must not be null"),
                validator(classes, "a.PersonValidatorService").validate(newRecord(classes, "a.Person", (Object) null)));
        assertEquals(List.of("email must not be null"),
                validator(classes, "b.PersonValidatorService").validate(newRecord(classes, "b.Person", (Object) null)));
    }

    /** T-003: a write failure in the last round is a compile error, not a processor crash. */
    @Test
    void writeFailureIsReportedAsCompileError() {
        Compilation compilation = compile(
                PERSON,
                // the name the processor wants to generate is already taken
                JavaFileObjects.forSourceString("demo.PersonValidatorService", """
                        package demo;
                        public class PersonValidatorService {}
                        """));

        assertThat(compilation).failed();
        assertThat(compilation).hadErrorContaining("notNull: FilerException");
    }

    /** T-007: a type without @notNull gets a validator that reports nothing, not null. */
    @Test
    void typeWithoutAnnotationsGetsNoOpValidator() {
        ValidatorService<String> validator = new DefaultValidatorServiceRegistry().getValidatorService(String.class);

        assertEquals(List.of(), validator.validate("anything"));
    }

    @Test
    void noAnnotationsNoServiceFile() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Plain", """
                package demo;
                public record Plain(String name) {}
                """));

        assertThat(compilation).succeeded();
        assertFalse(compilation.generatedFile(StandardLocation.CLASS_OUTPUT, SPI_FILE).isPresent());
    }

    /** T-006: a nested record gets Outer_InnerValidatorService, referring to Outer.Inner. */
    @Test
    void nestedRecord() throws Exception {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Outer", """
                package demo;
                import eu.pm.validation.notNull;
                public class Outer {
                    public record Inner(@notNull String name) {}
                }
                """));

        assertThat(compilation).succeeded();
        assertEquals(List.of("demo.Outer_InnerValidatorService"), serviceFileLines(compilation));

        ClassLoader classes = classLoader(compilation);
        assertEquals(List.of("name must not be null"),
                validator(classes, "demo.Outer_InnerValidatorService")
                        .validate(newRecord(classes, "demo.Outer$Inner", (Object) null)));
    }

    /** T-006: a private (or local) type can't be seen by the generated validator: compile error, not broken code. */
    @Test
    void privateNestedTypeIsCompileError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Outer", """
                package demo;
                import eu.pm.validation.notNull;
                public class Outer {
                    private record Hidden(@notNull String name) {}
                }
                """));

        assertThat(compilation).failed();
        assertThat(compilation).hadErrorContaining("private type demo.Outer.Hidden");
    }

    /**
     * T-006: a plain class is read through a getter, a name() method or a
     * non-private field; a private field without either is a compile error.
     */
    @Test
    void plainClassWithPrivateFields() throws Exception {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Account", """
                package demo;
                import eu.pm.validation.notNull;
                public class Account {
                    private final String owner;     // read with getOwner()
                    private final String iban;      // read with iban()
                    final String currency;          // package-private: read directly
                    public Account(@notNull String owner, @notNull String iban, @notNull String currency) {
                        this.owner = owner;
                        this.iban = iban;
                        this.currency = currency;
                    }
                    public String getOwner() { return owner; }
                    public String iban() { return iban; }
                }
                """));

        assertThat(compilation).succeeded();
        String source = generatedSource(compilation, "demo.AccountValidatorService");
        assertTrue(source.contains("object.getOwner()") && source.contains("object.iban()")
                && source.contains("object.currency,"), source);

        ClassLoader classes = classLoader(compilation);
        Object account = classes.loadClass("demo.Account")
                .getDeclaredConstructor(String.class, String.class, String.class)
                .newInstance(null, "NL00", null);
        assertEquals(List.of("owner must not be null", "currency must not be null"),
                validator(classes, "demo.AccountValidatorService").validate(account));

        Compilation unreadable = compile(JavaFileObjects.forSourceString("demo.Secret", """
                package demo;
                import eu.pm.validation.notNull;
                public class Secret {
                    private final String value;
                    public Secret(@notNull String value) { this.value = value; }
                }
                """));
        assertThat(unreadable).failed();
        assertThat(unreadable).hadErrorContaining("add a non-private getter getValue() or value()");
    }

    /** T-006: a method parameter isn't a field of the object; reject it instead of generating broken code. */
    @Test
    void methodParameterIsCompileError() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Service", """
                package demo;
                import eu.pm.validation.notNull;
                public class Service {
                    public void greet(@notNull String name) {}
                }
                """));

        assertThat(compilation).failed();
        assertThat(compilation).hadErrorContaining("not on method parameters");
    }

    /** T-006: a record in the default package gets a validator without a package line. */
    @Test
    void defaultPackage() throws Exception {
        Compilation compilation = compile(JavaFileObjects.forSourceString("Point", """
                import eu.pm.validation.notNull;
                public record Point(@notNull String label) {}
                """));

        assertThat(compilation).succeeded();
        assertEquals(List.of("PointValidatorService"), serviceFileLines(compilation));
        assertFalse(generatedSource(compilation, "PointValidatorService").contains("package"));

        ClassLoader classes = classLoader(compilation);
        assertEquals(List.of("label must not be null"),
                validator(classes, "PointValidatorService").validate(newRecord(classes, "Point", (Object) null)));
    }

    /** T-010: message() is used, also when it needs escaping in the generated source. */
    @Test
    void customMessage() throws Exception {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Order", """
                package demo;
                import eu.pm.validation.notNull;
                public record Order(@notNull(message = "is required for \\"shipping\\"") String address,
                                    @notNull String id) {}
                """));

        assertThat(compilation).succeeded();
        ClassLoader classes = classLoader(compilation);
        assertEquals(List.of("address is required for \"shipping\"", "id must not be null"),
                validator(classes, "demo.OrderValidatorService").validate(newRecord(classes, "demo.Order", null, null)));
    }

    /** T-011: errors come in declaration order. */
    @Test
    void errorsInDeclarationOrder() throws Exception {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Letters", """
                package demo;
                import eu.pm.validation.notNull;
                public record Letters(@notNull String zulu, @notNull String alpha, @notNull String mike,
                                      @notNull String bravo, @notNull String yankee) {}
                """));

        assertThat(compilation).succeeded();
        ClassLoader classes = classLoader(compilation);
        List<String> errors = validator(classes, "demo.LettersValidatorService")
                .validate(newRecord(classes, "demo.Letters", null, null, null, null, null));
        assertEquals(List.of("zulu", "alpha", "mike", "bravo", "yankee"),
                errors.stream().map(e -> e.substring(0, e.indexOf(' '))).toList());
    }

    /** T-021: @notNull on a primitive is a warning and generates no check; only primitives means no validator. */
    @Test
    void primitiveParameter() throws IOException {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("demo.Item", """
                        package demo;
                        import eu.pm.validation.notNull;
                        public record Item(@notNull int count, @notNull String name) {}
                        """),
                JavaFileObjects.forSourceString("demo.Counter", """
                        package demo;
                        import eu.pm.validation.notNull;
                        public record Counter(@notNull long value) {}
                        """));

        assertThat(compilation).succeeded();
        assertThat(compilation).hadWarningContaining("@notNull on int has no effect");
        assertThat(compilation).hadWarningContaining("@notNull on long has no effect");
        String item = generatedSource(compilation, "demo.ItemValidatorService");
        assertTrue(item.contains("object.name()") && !item.contains("count"), item);
        assertFalse(compilation.generatedSourceFile("demo.CounterValidatorService").isPresent());
        assertEquals(List.of("demo.ItemValidatorService"), serviceFileLines(compilation));
    }

    /**
     * T-012: an incremental build merges the services file from the previous
     * build, but drops lines whose validator or validated class is gone.
     * Uses javac with a real output directory, as a build tool would.
     */
    @Test
    void staleServiceEntry(@TempDir Path dir) throws IOException {
        Path classes = Files.createDirectories(dir.resolve("classes"));
        Path person = source(dir, "demo/Person.java", """
                package demo;
                import eu.pm.validation.notNull;
                public record Person(@notNull String name) {}
                """);
        Path other = source(dir, "demo/Other.java", """
                package demo;
                import eu.pm.validation.notNull;
                public record Other(@notNull String name) {}
                """);
        Path serviceFile = classes.resolve(SPI_FILE);

        javacInto(classes, person, other);
        assertEquals(Set.of("demo.PersonValidatorService", "demo.OtherValidatorService"), lines(serviceFile));

        // only Person recompiled: Other's validator is still valid and stays listed
        javacInto(classes, person);
        assertEquals(Set.of("demo.PersonValidatorService", "demo.OtherValidatorService"), lines(serviceFile));

        // Other was deleted (its class is gone, its generated validator class is left behind)
        Files.delete(classes.resolve("demo/Other.class"));
        javacInto(classes, person);
        assertEquals(Set.of("demo.PersonValidatorService"), lines(serviceFile));

        // and the validator class itself gone as well
        javacInto(classes, person, other);
        Files.delete(classes.resolve("demo/Other.class"));
        Files.delete(classes.resolve("demo/OtherValidatorService.class"));
        javacInto(classes, person);
        assertEquals(Set.of("demo.PersonValidatorService"), lines(serviceFile));
    }

    // --- helpers ---

    private static Compilation compile(JavaFileObject... sources) {
        return javac().withProcessors(new notNullProcessor()).compile(sources);
    }

    private static Path source(Path dir, String relative, String code) throws IOException {
        Path file = dir.resolve("src").resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, code);
    }

    /** Compiles {@code sources} with the processor into {@code classes}, which is also on the class path. */
    private static void javacInto(Path classes, Path... sources) throws IOException {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager files = javac.getStandardFileManager(diagnostics, null, null)) {
            Path generated = Files.createDirectories(classes.resolveSibling("generated"));
            JavaCompiler.CompilationTask task = javac.getTask(null, files, diagnostics,
                    List.of("-d", classes.toString(), "-s", generated.toString(),
                            "-classpath", classes + File.pathSeparator + System.getProperty("java.class.path")),
                    null, files.getJavaFileObjects(sources));
            task.setProcessors(List.of(new notNullProcessor()));
            assertTrue(task.call(), diagnostics.getDiagnostics().toString());
        }
    }

    private static Set<String> lines(Path file) throws IOException {
        return Files.readAllLines(file).stream().map(String::trim).filter(l -> !l.isEmpty())
                .collect(java.util.stream.Collectors.toSet());
    }

    private static List<String> serviceFileLines(Compilation compilation) throws IOException {
        JavaFileObject file = compilation.generatedFile(StandardLocation.CLASS_OUTPUT, SPI_FILE).orElseThrow();
        return file.getCharContent(true).toString().lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
    }

    private static String generatedSource(Compilation compilation, String qualifiedName) throws IOException {
        return compilation.generatedSourceFile(qualifiedName).orElseThrow().getCharContent(true).toString();
    }

    @SuppressWarnings("unchecked")
    private static ValidatorService<Object> validator(ClassLoader classes, String name) throws Exception {
        return (ValidatorService<Object>) classes.loadClass(name).getDeclaredConstructor().newInstance();
    }

    private static Object newRecord(ClassLoader classes, String name, Object... components) throws Exception {
        Class<?> type = classes.loadClass(name);
        Class<?>[] componentTypes = java.util.Arrays.stream(type.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getType)
                .toArray(Class<?>[]::new);
        return type.getDeclaredConstructor(componentTypes).newInstance(components);
    }

    /** Loads the classes the compilation produced; everything else comes from the test class path. */
    private static ClassLoader classLoader(Compilation compilation) {
        Map<String, byte[]> classes = new HashMap<>();
        for (JavaFileObject file : compilation.generatedFiles()) {
            if (file.getKind() != JavaFileObject.Kind.CLASS) {
                continue;
            }
            String path = file.toUri().getPath();
            String binaryName = path
                    .substring(path.indexOf("CLASS_OUTPUT/") + "CLASS_OUTPUT/".length(), path.length() - ".class".length())
                    .replace('/', '.');
            try (InputStream in = file.openInputStream()) {
                classes.put(binaryName, in.readAllBytes());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return new ClassLoader(NotNullProcessorTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] bytes = classes.get(name);
                if (bytes == null) {
                    throw new ClassNotFoundException(name);
                }
                return defineClass(name, bytes, 0, bytes.length);
            }
        };
    }
}
