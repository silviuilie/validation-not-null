package eu.pm.validation;

import java.util.List;
import java.util.ServiceLoader;

// common: identical in notBlank and notnull.
// TODO: extract? into a shared commons lib (eu.pm.validation:validation-commons), see TASKS.md T-020 (notBlank) / T-016 (notnull).
/**
 **/
public interface ValidatorService<T> {

    List<String> validate(T object);

    default void register(Class<T> type) {
        ServiceLoader<ValidatorServiceRegistry> serviceLoader =
                ServiceLoader.load(ValidatorServiceRegistry.class);

        serviceLoader
                .findFirst()
                .ifPresent(
                    (registry)
                            -> registry.register(ValidatorService.this, type)
                );
    }
}
