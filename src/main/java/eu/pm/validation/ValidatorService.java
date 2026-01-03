package eu.pm.validation;

import java.util.List;

/**
 **/
public interface ValidatorService<T> {
    List<String> validate(T object);
}
