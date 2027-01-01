package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;
import java.util.List;
import java.util.Objects;

@Introspect(clazz = SimpleClass.class)
public class SimpleClass {
    private int i;
    private double d;
    private @Nullable String s;
    private @Nullable List<String> strings;

    public int getI() {
        return i;
    }

    public void setI(int i) {
        this.i = i;
    }

    public double getD() {
        return d;
    }

    public void setD(double d) {
        this.d = d;
    }

    public @Nullable String getS() {
        return s;
    }

    public void setS(@Nullable String s) {
        this.s = s;
    }

    public @Nullable List<String> getStrings() {
        return strings;
    }

    public void setStrings(@Nullable List<String> strings) {
        this.strings = strings;
    }

    // getClass() is deliberate, not a slip: SimpleParentClass extends SimpleClass and adds a
    // field without overriding equals, so switching to instanceof would make a SimpleParentClass
    // equal to a SimpleClass with matching inherited fields and break symmetry.
    @SuppressWarnings("EqualsGetClass")
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SimpleClass that = (SimpleClass) o;
        return i == that.i && Double.compare(that.d, d) == 0 && Objects.equals(s, that.s) && Objects.equals(strings, that.strings);
    }

    @Override
    public int hashCode() {
        return Objects.hash(i, d, s, strings);
    }
}
