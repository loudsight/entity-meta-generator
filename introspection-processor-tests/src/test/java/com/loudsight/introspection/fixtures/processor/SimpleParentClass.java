package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = SimpleParentClass.class)
public class SimpleParentClass extends SimpleClass {
    private int y;


    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }
}
