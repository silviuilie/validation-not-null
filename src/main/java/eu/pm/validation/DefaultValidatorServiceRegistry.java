package eu.pm.validation;

import java.util.LinkedHashMap;

/**
 * TODO : comment !
 *
 * @author silviu ilie
 * @since on notnull
 **/
public class DefaultValidatorServiceRegistry implements ValidatorServiceRegistry {

    private static LinkedHashMap<Object, Object> validators = new LinkedHashMap<>();

    @Override
    public <T> ValidatorService<T> getValidatorService(T type) {
        return (ValidatorService<T>) validators.get(type);
    }

    @Override
    public <T> void register(ValidatorService<T> validatorService, Class<T> type) {
        validators.put(type, validatorService);
    }


    public static <T> void registerService(ValidatorService<T> validatorService, Class<T> type) {
        validators.put(type, validatorService);
    }

}
