package eu.pm.validation;

/**
 *
 * @author silviu ilie
 * @since on notnull
 **/
public interface ValidatorServiceRegistry {

    <T> ValidatorService<T> getValidatorService(Class<T> type);

    <T> void register(ValidatorService<T> validatorService, Class<T> type);

}
