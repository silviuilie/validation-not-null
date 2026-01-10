package eu.pm.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import eu.pm.validation.*;

/**
 * @author eu.pm.validation:notnull generator
 **/
public class {className}ValidatorService implements ValidatorService<{className}> \{

    private final notNullValidator notNull = new notNullValidator();

    public SampleOneClassValidatorService() \{
        register({className}.class);
    \}


    @Override
    public List<String> validate({className} object) \{
        List<String> errors = new ArrayList<>();

        {constructorArguments:{argument| errors.addAll(notNull.validate(object.{argument}, "{argument}"));
        }}

        return errors;
    \}

\}
