package eu.pm.validation;

import org.stringtemplate.v4.ST;
import org.stringtemplate.v4.STRawGroupDir;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Name;
import javax.lang.model.element.TypeElement;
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
     * The {@code @notNull} parameter names per class, keyed by package and class
     * name (see {@link validatorClass#equals}), so that classes with the same
     * simple name in different packages keep separate field lists.
     */
    final Map<validatorClass, Set<String>> arguments = new HashMap<>();

    public boolean internalProcess(Set<? extends TypeElement> annotations, RoundEnvironment env) {

        ST validatorTemplate = group.getInstanceOf("notNullValidator");

        Set<? extends Element> elements = env.getElementsAnnotatedWith(notNull.class);

        for (Element element : elements) {

            if (element.getKind() == ElementKind.PARAMETER) {
                //TODO; other way to get the class name
                String className = getClassName(element).toString();
                String packageName = processingEnv.getElementUtils().getPackageOf(element).getQualifiedName().toString();

                arguments
                        .computeIfAbsent(new validatorClass(className, packageName, isRecord(element)), k -> new HashSet<>())
                        .add(element.getSimpleName().toString());
            }
        }


        if (env.processingOver()) {
            try {
                arguments.forEach((newValidator, fields) -> {
                    if (!newValidator.className.isEmpty()) {
                        writeClass(newValidator, validatorTemplate, fields);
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
            Set<String> fields) {

        validatorTemplate.remove("className");
        validatorTemplate.remove("constructorArguments");
        validatorTemplate.remove("package");
        validatorTemplate.remove("isRecord");

        validatorTemplate.add("constructorArguments", fields.stream().toList());
        validatorTemplate.add("isRecord", newValidator.isRecord);
        validatorTemplate.add("className", newValidator.className);
        validatorTemplate.add("package", newValidator.packageName);

        String validatorServiceName = newValidator.packageName
                + "."
                + newValidator.className
                + "ValidatorService";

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
                        .forEach(validatorServices::add);
            }
        } catch (IOException ignored) {
            // no previous spi ?
        }

    }

    private static Name isConstructor(Element element) {
        return element.getEnclosingElement().getSimpleName();
    }

    private static boolean isRecord(Element element) {
        return element.getEnclosingElement().getEnclosingElement().getKind() == ElementKind.RECORD;
    }

    private static Name getClassName(Element element) {
        return element.getEnclosingElement().getEnclosingElement().getSimpleName();
    }
}
