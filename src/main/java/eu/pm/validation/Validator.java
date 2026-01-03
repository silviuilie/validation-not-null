package eu.pm.validation;

import java.util.List;

/**
 * TODO: document
 **/
public interface Validator {

    public List<String> validate(Object object, String name);

}
