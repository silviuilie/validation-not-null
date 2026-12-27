{if(package)}package {package};{endif}

import java.util.ArrayList;
import java.util.List;
import eu.pm.validation.*;

/**
 * @author eu.pm.validation:notnull generator
 **/
public class {serviceName} implements ValidatorService<{className}> \{

    private final notNullValidator notNull = new notNullValidator();

    public {serviceName}() \{
        register({className}.class);
    \}


    @Override
    public List<String> validate({className} object) \{
        List<String> errors = new ArrayList<>();

        {fields:{field| errors.addAll(notNull.validate(object.{field.accessor}, "{field.name}", {field.message}));
        }}

        return errors;
    \}

\}
