package eu.pm.validation;

import org.stringtemplate.v4.ST;
import org.stringtemplate.v4.STRawGroupDir;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Name;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.util.*;

/**
 * TODO :
 *  - cleanup
 *  - add module file and exports
 *  - move service name and arguments in validatorClass
 *  - more cleanup
 *
 * @author silviu ilie
 * @since on notnull
 **/
@SupportedAnnotationTypes({"eu.pm.validation.notNull"})
@SupportedSourceVersion(SourceVersion.RELEASE_25)
public class notNullProcessor extends AbstractProcessor {

    public static final String SPI_FILE = "META-INF/services/eu.pm.validation.ValidatorService";

    private Filer filer;
    private Messager messager;


    private final STRawGroupDir group = new STRawGroupDir(
            "templates", '{', '}'
    );

    @Override
    public synchronized void init(ProcessingEnvironment processingEnvironment) {
        super.init(processingEnvironment);
        filer = processingEnvironment.getFiler();
        messager = processingEnvironment.getMessager();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment env) {
        return internalProcess(annotations, env);
    }

    final Set<String> validatorServices = new LinkedHashSet<>();
    /**
     * The checked fields per class, in declaration order, keyed by package and
     * class name (see {@link validatorClass#equals}), so that classes with the
     * same simple name in different packages keep separate field lists. For a
     * nested type {@code className} is its name inside the package, e.g.
     * {@code Outer.Inner}.
     * <p>
     * Each field is a map with {@code name} (the parameter name, used in the
     * error message), {@code accessor} (the Java expression that reads it from
     * {@code object}) and {@code message} (the annotation's message as a Java
     * string literal); maps because StringTemplate reads them by key.
     */
    final Map<validatorClass, Map<String, Map<String, String>>> arguments = new LinkedHashMap<>();

    public boolean internalProcess(Set<? extends TypeElement> annotations, RoundEnvironment env) {

        ST validatorTemplate = group.getInstanceOf("notNullValidator");

        for (Element element : env.getElementsAnnotatedWith(notNull.class)) {
            if (element.getKind() == ElementKind.PARAMETER) {
                collect((VariableElement) element);
            }
        }


        if (env.processingOver()) {
            try {
                arguments.forEach((newValidator, fields) -> {
                    if (!newValidator.className.isEmpty()) {
                        writeClass(newValidator, validatorTemplate, fields.values());
                    }
                });

                getPreviousServices();

                writeSPI();
            } catch (IOException e) {

                error(e);
            }
        }

        return true;
    }

    private void writeSPI() throws IOException {
        if (validatorServices.isEmpty()) {
            return;
        }

        try (Writer writer = filer.createResource(
                StandardLocation.CLASS_OUTPUT,
                "",
                SPI_FILE
        ).openWriter()) {
            writer.write(String.join("\n", validatorServices));
        }
    }

    /**
     * Records one {@code @notNull} parameter, or reports on it why it can't be
     * checked: the generated validator reads the value back from the
     * constructed object, so the parameter must belong to a constructor of a
     * type the validator (a top-level class in the same package) can see, and
     * the object must expose it.
     */
    private void collect(VariableElement parameter) {
        Element executable = parameter.getEnclosingElement();
        if (executable.getKind() != ElementKind.CONSTRUCTOR) {
            error(parameter, "@notNull is supported only on record components and constructor parameters, not on "
                    + executable.getKind().toString().toLowerCase(Locale.ROOT).replace('_', ' ') + " parameters");
            return;
        }

        if (parameter.asType().getKind().isPrimitive()) {
            messager.printMessage(Diagnostic.Kind.WARNING,
                    "@notNull on " + parameter.asType() + " has no effect: a primitive is never null", parameter);
            return;
        }

        TypeElement type = (TypeElement) executable.getEnclosingElement();
        String notVisible = notVisibleReason(type);
        if (notVisible != null) {
            error(parameter, "@notNull can't be checked on " + notVisible
                    + ": the generated validator can't access it");
            return;
        }

        String name = parameter.getSimpleName().toString();
        String accessor = accessor(type, name);
        if (accessor == null) {
            error(parameter, "@notNull can't read '" + name + "' back from " + type.getSimpleName()
                    + ": add a non-private getter get" + capitalize(name) + "() or " + name
                    + "(), or make the field '" + name + "' non-private");
            return;
        }

        Elements elements = processingEnv.getElementUtils();
        String packageName = elements.getPackageOf(type).getQualifiedName().toString();
        String qualifiedName = type.getQualifiedName().toString();
        String className = packageName.isEmpty() ? qualifiedName : qualifiedName.substring(packageName.length() + 1);

        arguments
                .computeIfAbsent(new validatorClass(className, packageName, type.getKind() == ElementKind.RECORD),
                        k -> new LinkedHashMap<>())
                .put(name, Map.of(
                        "name", name,
                        "accessor", accessor,
                        "message", elements.getConstantExpression(parameter.getAnnotation(notNull.class).message())));
    }

    /**
     * Why the generated validator, a public top-level class in the same package,
     * can't refer to {@code type}, or {@code null} if it can.
     */
    private static String notVisibleReason(TypeElement type) {
        for (Element e = type; e.getKind() != ElementKind.PACKAGE; e = e.getEnclosingElement()) {
            if (!(e instanceof TypeElement)) {
                return "local class " + type.getSimpleName();
            }
            if (e.getModifiers().contains(Modifier.PRIVATE)) {
                return "private type " + ((TypeElement) e).getQualifiedName();
            }
        }
        return null;
    }

    /**
     * The expression that reads constructor parameter {@code name} back from an
     * instance of {@code type}, or {@code null} if there is none the generated
     * validator may use: the record component accessor, else a getter
     * ({@code getName()} or {@code name()}), else a field called {@code name}.
     */
    private String accessor(TypeElement type, String name) {
        if (type.getKind() == ElementKind.RECORD
                && type.getRecordComponents().stream().anyMatch(c -> c.getSimpleName().contentEquals(name))) {
            return name + "()";
        }

        List<? extends Element> members = processingEnv.getElementUtils().getAllMembers(type);
        for (String getter : List.of("get" + capitalize(name), name)) {
            for (ExecutableElement method : ElementFilter.methodsIn(members)) {
                if (method.getSimpleName().contentEquals(getter)
                        && method.getParameters().isEmpty()
                        && method.getReturnType().getKind() != TypeKind.VOID
                        && !method.getModifiers().contains(Modifier.STATIC)
                        && accessible(method, type)) {
                    return getter + "()";
                }
            }
        }
        for (VariableElement field : ElementFilter.fieldsIn(members)) {
            if (field.getSimpleName().contentEquals(name)
                    && !field.getModifiers().contains(Modifier.STATIC)
                    && accessible(field, type)) {
                return name;
            }
        }
        return null;
    }

    /** Whether a class in {@code type}'s package may use {@code member} on an instance of {@code type}. */
    private boolean accessible(Element member, TypeElement type) {
        if (member.getModifiers().contains(Modifier.PUBLIC)) {
            return true;
        }
        Elements elements = processingEnv.getElementUtils();
        return !member.getModifiers().contains(Modifier.PRIVATE)
                && elements.getPackageOf(member).equals(elements.getPackageOf(type));
    }

    private static String capitalize(String name) {
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private void error(Element element, String message) {
        messager.printMessage(Diagnostic.Kind.ERROR, message, element);
    }

    /**
     * Reports a failure while writing generated files. These are written in the
     * last round, where {@link RoundEnvironment#getRootElements()} is empty, so
     * the error is not attached to an element.
     */
    private void error(IOException e) {
        messager.printMessage(
                Diagnostic.Kind.ERROR,
                "notNull: " + e.getClass().getSimpleName() + ": " + e.getMessage()
        );
    }

    private void writeClass(
            validatorClass newValidator,
            ST validatorTemplate,
            Collection<Map<String, String>> fields) {

        // Outer.Inner -> Outer_InnerValidatorService, a top-level class next to Outer
        String serviceName = newValidator.className.replace('.', '_') + "ValidatorService";

        validatorTemplate.remove("className");
        validatorTemplate.remove("serviceName");
        validatorTemplate.remove("fields");
        validatorTemplate.remove("package");

        validatorTemplate.add("fields", List.copyOf(fields));
        validatorTemplate.add("className", newValidator.className);
        validatorTemplate.add("serviceName", serviceName);
        if (!newValidator.packageName.isEmpty()) {   // the default package has no package line
            validatorTemplate.add("package", newValidator.packageName);
        }

        String validatorServiceName = newValidator.packageName.isEmpty()
                ? serviceName
                : newValidator.packageName + "." + serviceName;

        validatorServices.add(validatorServiceName);

        try {

            JavaFileObject javaFileObject = filer.createSourceFile(validatorServiceName);
            try (Writer writer = javaFileObject.openWriter()) {
                writer.write(validatorTemplate.render());
            }

        } catch (IOException e) {
            error(e);
        }
    }

    private void getPreviousServices() {

        try {
            FileObject fileObject = filer.getResource(
                    StandardLocation.CLASS_OUTPUT,
                    "",
                    SPI_FILE);
            try (BufferedReader r =
                         new BufferedReader(fileObject.openReader(true))) {

                r.lines()
                        .map(String::trim)
                        .filter(s -> !s.isEmpty() && !s.startsWith("#"))
                        .filter(this::stillValid)
                        .forEach(validatorServices::add);
            }
        } catch (IOException ignored) {
            // no previous spi ?
        }

    }

    /**
     * Whether a validator service listed in a services file from an earlier build
     * should stay listed: its class and the type it validates must both still
     * exist. Otherwise ServiceLoader fails at runtime on the stale line (a class
     * that was deleted or renamed without a clean build).
     */
    private boolean stillValid(String serviceName) {
        Elements elements = processingEnv.getElementUtils();
        TypeElement service = elements.getTypeElement(serviceName);
        if (service == null) {
            return false;
        }
        for (TypeMirror implemented : service.getInterfaces()) {
            if (implemented instanceof DeclaredType declared
                    && ((TypeElement) declared.asElement()).getQualifiedName().contentEquals(ValidatorService.class.getName())
                    && declared.getTypeArguments().size() == 1
                    && declared.getTypeArguments().getFirst() instanceof DeclaredType validated
                    && validated.getKind() == TypeKind.DECLARED) {
                Name validatedName = ((TypeElement) validated.asElement()).getQualifiedName();
                return elements.getTypeElement(validatedName) != null;
            }
        }
        return false;
    }
}
