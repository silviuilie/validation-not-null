package eu.pm.validation.notnull;

import eu.pm.validation.ValidatorService;

/**
 * Implemented by the validators {@link notNullProcessor} generates (e.g.
 * {@code PersonNotNullValidator}) and listed in the user's
 * {@code META-INF/services/eu.pm.validation.notnull.NotNullValidatorService}.
 * Only notnull's own services are loaded through this interface, so they
 * never mix with other validator libraries' services file.
 *
 * @param <T> the validated type
 * @author silviu ilie
 **/
public interface NotNullValidatorService<T> extends ValidatorService<T> {
}
