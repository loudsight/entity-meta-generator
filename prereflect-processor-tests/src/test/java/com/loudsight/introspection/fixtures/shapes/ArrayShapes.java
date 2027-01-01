package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

@Introspect(clazz = ArrayShapes.class)
public class ArrayShapes {
    private int @Nullable [] numbers;
    private String @Nullable [][] grid;

    public ArrayShapes() {
        // used by the generated Meta when no other constructor matches
    }

    public ArrayShapes(int @Nullable [] numbers) {
        this.numbers = numbers;
    }

    public int @Nullable [] getNumbers() {
        return numbers;
    }

    public void setNumbers(int @Nullable [] numbers) {
        this.numbers = numbers;
    }

    public String @Nullable [][] getGrid() {
        return grid;
    }

    public void setGrid(String @Nullable [][] grid) {
        this.grid = grid;
    }

    public void accept(byte[] bytes, String... names) {
        // only its array parameters matter
    }
}
