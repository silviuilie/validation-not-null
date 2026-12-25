package eu.pm.validation;

import java.util.List;

// common: identical in notBlank and notnull.
// TODO: extract? into a shared commons lib (eu.pm.validation:validation-commons), see TASKS.md T-020 (notBlank) / T-016 (notnull).
/**
 * TODO: document
 **/
public interface Validator {

    public List<String> validate(Object object, String name);

}
