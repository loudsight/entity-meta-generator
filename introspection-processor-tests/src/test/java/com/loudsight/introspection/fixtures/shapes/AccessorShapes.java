package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;

/** Fields without a {@code getX()} method. */
@Introspect(clazz = AccessorShapes.class)
public class AccessorShapes {
    private boolean active;
    private Boolean visible;
    private String hidden = "secret";
    public String open;

    public int hiddenLength() {
        return hidden.length();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Boolean getVisible() {
        return visible;
    }

    public void setVisible(Boolean visible) {
        this.visible = visible;
    }
}
