package eu.pm.validation.notnull;

import eu.pm.validation.ValidatorProvider;
import eu.pm.validation.ValidatorService;

import java.util.List;
import java.util.ServiceLoader;

/**
 * Hands notnull's generated validators to the registry
 * ({@code ValidatorServiceRegistry.get()}), which combines them with those of
 * other validator libraries. Listed in
 * {@code META-INF/services/eu.pm.validation.ValidatorProvider}.
 *
 * @author silviu ilie
 **/
public class NotNullProvider implements ValidatorProvider {

    /** The validators listed in {@code META-INF/services/eu.pm.validation.notnull.NotNullValidatorService}, found with the context class loader. */
    @Override
    public List<ValidatorService<?>> services() {
        return ServiceLoader.load(NotNullValidatorService.class).stream()
                .<ValidatorService<?>>map(ServiceLoader.Provider::get)
                .toList();
    }
}
