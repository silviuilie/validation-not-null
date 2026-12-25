package eu.pm.validation;

import java.util.Objects;

// common: identical in notBlank and notnull.
// TODO: extract? into a shared commons lib (eu.pm.validation:validation-commons), see TASKS.md T-020 (notBlank) / T-016 (notnull).
/**
 * TODO : comment !
 *
 * @author silviu ilie
 * @since on notnull
 **/
public class validatorClass {
    public String className;
    public String packageName;
    public boolean isRecord;

    public validatorClass(String className, String packageName, boolean isRecord) {
        this.className = className;
        this.packageName = packageName;
        this.isRecord = isRecord;
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof validatorClass that)) return false;

        return Objects.equals(className, that.className) && Objects.equals(packageName, that.packageName);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(className);
        result = 31 * result + Objects.hashCode(packageName);
        return result;
    }

}
