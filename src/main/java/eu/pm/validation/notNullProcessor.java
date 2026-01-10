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
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TODO : comment !
 *
 * @author silviu ilie
 * @since on notnull
 **/
@SupportedAnnotationTypes({"eu.pm.validation.notNull"})
@SupportedSourceVersion(SourceVersion.RELEASE_25)
public class notNullProcessor extends AbstractProcessor {

    private Filer filer;
    private Messager messager;
    private Elements elementUtils;
    private Types typeUtils;


    private final STRawGroupDir group = new STRawGroupDir(
            "templates", '{', '}'
    );

    @Override
    public synchronized void init(ProcessingEnvironment processingEnvironment) {
        super.init(processingEnvironment);
        filer = processingEnvironment.getFiler();
        messager = processingEnvironment.getMessager();
        elementUtils = processingEnvironment.getElementUtils();
        typeUtils = processingEnvironment.getTypeUtils();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment env) {
        return internalProcess(annotations, env);
    }

    AtomicInteger pass = new AtomicInteger(0);

    public boolean internalProcess(Set<? extends TypeElement> annotations, RoundEnvironment env) {

        ST validatorTemplate = group.getInstanceOf("notNullValidator");

        Set<? extends Element> elements = env.getElementsAnnotatedWith(notNull.class);

        String className = "";
        String packageName = "";

        StringBuffer sb = new StringBuffer();
        Set<String> constructorArguments = new HashSet<>();

        for (Element element : elements) {

            if (element.getKind() == ElementKind.PARAMETER) {
                //TODO; other way to get the class name
                className = getClassName(element).toString();
                //TODO; other way to get the package name
                packageName = processingEnv.getElementUtils().getPackageOf(element).getQualifiedName().toString();

                constructorArguments.add(element.getSimpleName().toString());
                sb.append("#internalProcess add " + element.getSimpleName().toString());
                sb.append("\n");


            }

        }
        validatorTemplate.add("constructorArguments", constructorArguments.stream().toList());

        if (!className.isEmpty()) {
            validatorTemplate.add("className", className);


            String validatorServiceName = packageName
                    + "."
                    + className
                    + "ValidatorService";

            try {

                JavaFileObject javaFileObject = filer.createSourceFile(validatorServiceName);
                try (Writer writer = javaFileObject.openWriter()) {
                    writer.write(validatorTemplate.render());
                }

            } catch (IOException e) {
                messager.printMessage(
                        Diagnostic.Kind.NOTE,
                        e.getMessage(),
                        env.getRootElements().stream().findFirst().get()
                );
            }

            try {
                sb.append("#internalProcess start writing SPI for validator");
                sb.append("\n\n");
                FileObject file = filer.createResource(
                        StandardLocation.CLASS_OUTPUT,
                        "",
                        "META-INF/services/eu.pm.validation.ValidatorService"
                );
                sb.append("#internalProcess file created");
                sb.append("\n\n");

                Writer writer = file.openWriter();
                writer.append(validatorServiceName);
                sb.append("\n\n");
                writer.close();
                sb.append("#internalProcess  done writing SPI for validator");
                sb.append("\n\n");
            } catch (IOException e) {

                sb.append("#internalProcess error writing SPI for validator 1 " + e.getMessage());
                sb.append("\n\n");
                messager.printMessage(
                        Diagnostic.Kind.NOTE,
                        e.getMessage(),
                        env.getRootElements().stream().findFirst().get()
                );
                sb.append("#internalProcess error writing SPI for validator 2 " + e.getMessage());
                sb.append("\n\n");
            }
            sb.append("\n\n");
            try {
                FileUtils.write(new File("/Users/silviu/Projects/validation/notNull-tests/process" + pass.getAndAdd(1) + ".log"),
                        sb, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

        }

        return true;
    }

    private static Name isConstructor(Element element) {
        return element.getEnclosingElement().getSimpleName();
    }

    private static Name getClassName(Element element) {
        return element.getEnclosingElement().getEnclosingElement().getSimpleName();
    }
}
