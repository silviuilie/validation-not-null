package eu.pm.validation;

/**
 *
 * @author silviu ilie
 * @since on notnull
 **/
public interface ValidatorServiceRegistry {
    <T> ValidatorService<T> getValidatorService(T type);
}
