package eu.pm.validation.notnull;


import eu.pm.validation.Validator;

import java.util.List;

/**
 * The {@code @notNull} check, called by the generated validators once per
 * annotated field.
 *
 * @author silviu ilie
 * @since on notnull
 **/
public class notNullValidator implements Validator {

    @Override
    public List<String> validate(Object object, String name) {
        return validate(object, name, "must not be null");
    }

    /**
     * @param message the {@code @notNull(message = ...)} text, reported as
     *                {@code "<name> <message>"}
     */
    public List<String> validate(Object object, String name, String message) {
        if (object == null) {
            return List.of(name + " " + message);
        }
        return List.of();
    }

}
