package eu.pm.validation;

import org.apache.commons.io.FileUtils;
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
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TODO :
 *  - cleanup
 *  - add module file and exports
 *  - move service name and arguments in validatorClass
 *  - check jdk version (write module or SPI)
 *  - more cleanup
 *
 * @author silviu ilie
 * @since on notnull
 **/
@SupportedAnnotationTypes({"eu.pm.validation.notNull"})
@SupportedSourceVersion(SourceVersion.RELEASE_2)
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

    AtomicInteger pass = new AtomicInteger(0);
    AtomicBoolean spiDone = new AtomicBoolean(false);

    final Set<String> validatorServices = new LinkedHashSet<>();

    public boolean internalProcess(Set<? extends TypeElement> annotations, RoundEnvironment env) {


        ST validatorTemplate = group.getInstanceOf("notNullValidator");

        Set<? extends Element> elements = env.getElementsAnnotatedWith(notNull.class);

        Set<validatorClass> newClasses = new HashSet<>();
        String currentClass = "";
        String packageName = "";

        Map<String, Set<String>> arguments = new HashMap<>();

        for (Element element : elements) {

            if (element.getKind() == ElementKind.PARAMETER) {
                //TODO; other way to get the class name
                currentClass = getClassName(element).toString();

                if (arguments.containsKey(currentClass)) {
                    arguments.get(currentClass).add(element.getSimpleName().toString());
                } else {
                    arguments.put(currentClass, new HashSet<>());
                    arguments.get(currentClass).add(element.getSimpleName().toString());
                }
                packageName = processingEnv.getElementUtils().getPackageOf(element).getQualifiedName().toString();

                newClasses.add(new validatorClass(currentClass, packageName, isRecord(element)));
            }
        }

        newClasses.forEach(newValidator -> {
            if (!newValidator.className.isEmpty()) {
                writeClass(env, newValidator, validatorTemplate, arguments);
            }
        });

        getPreviousServices();

        if (env.processingOver()) {
            try {
                writeSPI(env);
            } catch (IOException e) {

                messager.printMessage(
                        Diagnostic.Kind.ERROR,
                        e.getMessage(),
                        env.getRootElements().stream().findFirst().get()
                );
            }
        }

        return true;
    }

    private void writeSPI(RoundEnvironment env) throws IOException {

        if (validatorServices.isEmpty()) {
            return;
        }

        Writer writer = filer.createResource(
                StandardLocation.CLASS_OUTPUT,
                "",
                SPI_FILE
        ).openWriter();

        AtomicInteger services = new AtomicInteger(0);
        validatorServices.forEach(validatorServiceName -> {
            try {

                writer.write(validatorServiceName);
                if (services.incrementAndGet() < validatorServices.size()) {
                    writer.write('\n');
                }

            } catch (IOException e) {

                messager.printMessage(
                        Diagnostic.Kind.ERROR,
                        e.getMessage(),
                        env.getRootElements().stream().findFirst().get()
                );
            }

        });

        writer.close();

    }

    private void writeClass(
            RoundEnvironment env,
            validatorClass newValidator,
            ST validatorTemplate, Map<String,
                    Set<String>> arguments) {

        validatorTemplate.remove("className");
        validatorTemplate.remove("constructorArguments");
        validatorTemplate.remove("package");

        validatorTemplate.add("constructorArguments", arguments.get(newValidator.className).stream().toList());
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
            messager.printMessage(
                    Diagnostic.Kind.ERROR,
                    e.getMessage(),
                    env.getRootElements().stream().findFirst().get()
            );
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
