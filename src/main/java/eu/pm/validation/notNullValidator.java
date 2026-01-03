package eu.pm.validation;


import java.util.List;

/**
 *
 * @author silviu ilie
 * @since on notnull
 **/
public class notNullValidator implements Validator {

    @Override
    public List<String> validate(Object object, String name) {
        if (object == null) {
            return List.of(name + " must not be null");
        }
        return List.of();
    }

}
