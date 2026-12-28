package eu.pm.validation.notnull;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.JavaFileObjects;
import eu.pm.validation.DefaultValidatorServiceRegistry;
import eu.pm.validation.ValidatorProvider;
import eu.pm.validation.ValidatorService;
import eu.pm.validation.ValidatorServiceRegistry;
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
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

import static com.google.testing.compile.CompilationSubject.assertThat;
import static com.google.testing.compile.Compiler.javac;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * notnull-specific behaviour of {@link notNullProcessor}: the null check, its
 * message, primitives, and loading the generated validators through
 * {@link NotNullProvider} and the registry. The generic processor behaviour
 * (nested types, visibility, accessors, incremental builds, ...) is tested in
 * validation-commons' ConstraintProcessorTest.
 */
class NotNullProcessorTest {

    private static final String SERVICES_FILE = "META-INF/services/" + NotNullValidatorService.class.getName();

    private static final JavaFileObject PERSON = JavaFileObjects.forSourceString("demo.Person", """
            package demo;

            import eu.pm.validation.notnull.notNull;

            public record Person(@notNull String firstName, String lastName, @notNull String address) {}
            """);

    @Test
    void recordGeneratesValidatorAndServiceFile() throws Exception {
        Compilation compilation = compile(PERSON);

        assertThat(compilation).succeeded();
        assertThat(compilation).generatedSourceFile("demo.PersonNotNullValidator");
        assertEquals(List.of("demo.PersonNotNullValidator"), serviceFileLines(compilation));

        ClassLoader classes = classLoader(compilation);
        ValidatorService<Object> validator = validator(classes, "demo.PersonNotNullValidator");
        assertInstanceOf(NotNullValidatorService.class, validator);
        assertEquals(classes.loadClass("demo.Person"), validator.type());
    }

    @Test
    void validateReportsOnlyNullAnnotatedFields() throws Exception {
        Compilation compilation = compile(PERSON);
        assertThat(compilation).succeeded();
        ClassLoader classes = classLoader(compilation);

        ValidatorService<Object> validator = validator(classes, "demo.PersonNotNullValidator");

        assertEquals(
                List.of("firstName must not be null", "address must not be null"),
                validator.validate(newRecord(classes, "demo.Person", null, null, null)),
                "both @notNull fields are null; lastName is not annotated");
        assertEquals(
                List.of("firstName must not be null"),
                validator.validate(newRecord(classes, "demo.Person", null, null, "street")));
        assertEquals(
                List.of(),
                validator.validate(newRecord(classes, "demo.Person", "Ada", null, "street")));
    }

    /** T-010: message() is used, also when it needs escaping in the generated source. */
    @Test
    void customMessage() throws Exception {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Order", """
                package demo;
                import eu.pm.validation.notnull.notNull;
                public record Order(@notNull(message = "is required for \\"shipping\\"") String address,
                                    @notNull String id) {}
                """));

        assertThat(compilation).succeeded();
        ClassLoader classes = classLoader(compilation);
        assertEquals(List.of("address is required for \"shipping\"", "id must not be null"),
                validator(classes, "demo.OrderNotNullValidator").validate(newRecord(classes, "demo.Order", null, null)));
    }

    /** T-021: @notNull on a primitive is a warning and generates no check; only primitives means no validator. */
    @Test
    void primitiveParameter() throws IOException {
        Compilation compilation = compile(
                JavaFileObjects.forSourceString("demo.Item", """
                        package demo;
                        import eu.pm.validation.notnull.notNull;
                        public record Item(@notNull int count, @notNull String name) {}
                        """),
                JavaFileObjects.forSourceString("demo.Counter", """
                        package demo;
                        import eu.pm.validation.notnull.notNull;
                        public record Counter(@notNull long value) {}
                        """));

        assertThat(compilation).succeeded();
        assertThat(compilation).hadWarningContaining("@notNull on int has no effect");
        assertThat(compilation).hadWarningContaining("@notNull on long has no effect");
        String item = generatedSource(compilation, "demo.ItemNotNullValidator");
        assertTrue(item.contains("object.name()") && !item.contains("count"), item);
        assertFalse(compilation.generatedSourceFile("demo.CounterNotNullValidator").isPresent());
        assertEquals(List.of("demo.ItemNotNullValidator"), serviceFileLines(compilation));
    }

    @Test
    void noAnnotationsNoServiceFile() {
        Compilation compilation = compile(JavaFileObjects.forSourceString("demo.Plain", """
                package demo;
                public record Plain(String name) {}
                """));

        assertThat(compilation).succeeded();
        assertFalse(compilation.generatedFile(StandardLocation.CLASS_OUTPUT, SERVICES_FILE).isPresent());
    }

    /**
     * What a user does: compile with the processor into a classes directory, then
     * ask the registry. NotNullProvider is found through
     * META-INF/services/eu.pm.validation.ValidatorProvider and loads the
     * generated validators from the user's services file.
     */
    @Test
    void registryFindsGeneratedValidatorsThroughProvider(@TempDir Path dir) throws Exception {
        Path classes = Files.createDirectories(dir.resolve("classes"));
        Path person = dir.resolve("src/demo/Person.java");
        Files.createDirectories(person.getParent());
        Files.writeString(person, """
                package demo;
                import eu.pm.validation.notnull.notNull;
                public record Person(@notNull String firstName, String lastName) {}
                """);
        javacInto(classes, person);

        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try (URLClassLoader user = new URLClassLoader(new URL[]{classes.toUri().toURL()}, getClass().getClassLoader())) {
            thread.setContextClassLoader(user);   // what ServiceLoader.load(Class) uses

            List<ValidatorProvider> providers = ServiceLoader.load(ValidatorProvider.class).stream()
                    .map(ServiceLoader.Provider::get).toList();
            assertTrue(providers.stream().anyMatch(p -> p instanceof NotNullProvider), providers.toString());

            ValidatorServiceRegistry registry = new DefaultValidatorServiceRegistry(providers);
            Class<?> type = user.loadClass("demo.Person");
            @SuppressWarnings("unchecked")
            ValidatorService<Object> service = (ValidatorService<Object>) registry.getValidatorService(type);

            assertEquals(List.of("firstName must not be null"), service.validate(newRecord(user, "demo.Person", null, null)));
            assertEquals(List.of(), registry.getValidatorService(String.class).validate("not validated"));
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    // --- helpers ---

    private static Compilation compile(JavaFileObject... sources) {
        return javac().withProcessors(new notNullProcessor()).compile(sources);
    }

    /** Compiles {@code sources} with the processor into {@code classes}, as a build tool would. */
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

    private static List<String> serviceFileLines(Compilation compilation) throws IOException {
        JavaFileObject file = compilation.generatedFile(StandardLocation.CLASS_OUTPUT, SERVICES_FILE).orElseThrow();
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
