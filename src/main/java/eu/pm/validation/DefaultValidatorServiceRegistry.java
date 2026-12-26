package eu.pm.validation;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.function.Consumer;

// common: same in notBlank and notnull except the KNOWN_VALIDATORS entry and the no-op
// fallback in getValidatorService (notnull T-007; not yet in notBlank, its T-006).
// TODO: extract? into a shared commons lib (eu.pm.validation:validation-commons), see TASKS.md T-020 (notBlank) / T-016 (notnull).
/**
 * TODO : cleanup
 *
 * @author silviu ilie
 * @since on notnull
 **/
public class DefaultValidatorServiceRegistry implements ValidatorServiceRegistry {

    public static final Set<Class<? extends Validator>> KNOWN_VALIDATORS = new LinkedHashSet<>() {{
        add(notNullValidator.class);
    }};

    private static LinkedHashMap<Object, Object> validators = new LinkedHashMap<>();

    /**
     * Returns the generated validator for {@code type}, or, when there is none
     * (the type has no {@code @notNull} parameters), a validator that reports
     * no errors. Never returns {@code null}.
     */
    @Override
    public <T> ValidatorService<T> getValidatorService(Class<T> type) {
        ServiceLoader<ValidatorService> loader = ServiceLoader.load(ValidatorService.class);
        loader.forEach(new Consumer<ValidatorService>() {
            @Override
            public void accept(ValidatorService validatorService) {
                if(isSupported(validatorService, type)) {
                    register(validatorService, type);
                }
            }

            private boolean isSupported(ValidatorService validatorService, Class<T> type) {
                boolean supported = false;
                for (Type t : validatorService.getClass().getGenericInterfaces()) {
                    supported = t.getTypeName().contains("<" + type.getName() + ">");
                    if (supported) {
                        break;
                    }
                }
                return supported;
            }
        });

        @SuppressWarnings("unchecked")
        ValidatorService<T> validatorService = (ValidatorService<T>) validators.get(type);

        // no generated validator for this type: nothing to check
        return validatorService != null ? validatorService : object -> List.of();
    }



    @Override
    public <T> void register(ValidatorService<T> validatorService, Class<T> type) {
        validators.put(type, validatorService);
    }

    public void registerAll() {

        KNOWN_VALIDATORS.forEach(validatorService -> {
            ServiceLoader serviceLoader =  ServiceLoader.load(validatorService.getClass());
//            register(serviceLoader.findFirst().get(), validatorService.getClass());
        });

    }

}
