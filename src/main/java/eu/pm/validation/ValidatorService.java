package eu.pm.validation;

import java.util.List;
import java.util.ServiceLoader;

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
