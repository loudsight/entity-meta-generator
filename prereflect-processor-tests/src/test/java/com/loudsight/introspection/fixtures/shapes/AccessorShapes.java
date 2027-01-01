package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

/** Fields without a {@code getX()} method. */
@Introspect(clazz = AccessorShapes.class)
public class AccessorShapes {
    private boolean active;
    private @Nullable Boolean visible;
    private String hidden = "secret";
    public @Nullable String open;

    public int hiddenLength() {
        return hidden.length();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public @Nullable Boolean getVisible() {
        return visible;
    }

    public void setVisible(@Nullable Boolean visible) {
        this.visible = visible;
    }
}
