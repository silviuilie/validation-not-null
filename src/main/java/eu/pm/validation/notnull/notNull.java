package eu.pm.validation.notnull;


import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The value must not be {@code null}. Put it on record components or
 * constructor parameters; {@link notNullProcessor} generates the check at
 * compile time (e.g. {@code PersonNotNullValidator}), and
 * {@code ValidatorServiceRegistry.get().getValidatorService(Person.class)}
 * runs it. On a primitive it has no effect (a warning).
 *
 * @author silviu ilie
 **/
@Target(ElementType.PARAMETER)
@Retention(value = RetentionPolicy.SOURCE)
public @interface notNull {

    /** Reported as {@code "<field name> <message>"}. */
    String message() default "must not be null";

}
