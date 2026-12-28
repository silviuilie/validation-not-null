package eu.pm.validation.notnull;

import eu.pm.validation.processor.ConstraintProcessor;

import javax.lang.model.element.VariableElement;

/**
 * Generates a {@link NotNullValidatorService} (e.g. {@code PersonNotNullValidator})
 * for every type with {@link notNull @notNull} record components or constructor
 * parameters, and lists them in
 * {@code META-INF/services/eu.pm.validation.notnull.NotNullValidatorService}.
 * Everything but the primitive rule is in {@link ConstraintProcessor}.
 *
 * @author silviu ilie
 **/
public class notNullProcessor extends ConstraintProcessor {

    public notNullProcessor() {
        super(notNull.class.getName(), "NotNull", NotNullValidatorService.class.getName(), notNullValidator.class.getName());
    }

    /** A primitive is never null: warn, and generate no check for it. */
    @Override
    protected Problem check(VariableElement parameter) {
        if (parameter.asType().getKind().isPrimitive()) {
            return Problem.warning("@notNull on " + parameter.asType() + " has no effect: a primitive is never null");
        }
        return null;
    }
}
