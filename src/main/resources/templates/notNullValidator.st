package eu.pm.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import eu.pm.validation.*;
import {package}.*;

/**
 * @author eu.pm.validation:notnull generator
 **/
public class {className}ValidatorService implements ValidatorService<{className}> \{

    private final notNullValidator notNull = new notNullValidator();

    public {className}ValidatorService() \{
        register({className}.class);
    \}


    @Override
    public List<String> validate({className} object) \{
        List<String> errors = new ArrayList<>();

        {constructorArguments:{argument| errors.addAll(notNull.validate(object.{argument}{if(isRecord)}(){endif}, "{argument}"));
        }}

        return errors;
    \}

\}
