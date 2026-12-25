package eu.pm.validation;

// common: identical in notBlank and notnull.
// TODO: extract? into a shared commons lib (eu.pm.validation:validation-commons), see TASKS.md T-020 (notBlank) / T-016 (notnull).
/**
 *
 * @author silviu ilie
 * @since on notnull
 **/
public interface ValidatorServiceRegistry {

    <T> ValidatorService<T> getValidatorService(Class<T> type);

    <T> void register(ValidatorService<T> validatorService, Class<T> type);

}
