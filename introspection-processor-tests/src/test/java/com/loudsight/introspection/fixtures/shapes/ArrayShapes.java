package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = ArrayShapes.class)
public class ArrayShapes {
    private int[] numbers;
    private String[][] grid;

    public ArrayShapes() {
        // used by the generated Meta when no other constructor matches
    }

    public ArrayShapes(int[] numbers) {
        this.numbers = numbers;
    }

    public int[] getNumbers() {
        return numbers;
    }

    public void setNumbers(int[] numbers) {
        this.numbers = numbers;
    }

    public String[][] getGrid() {
        return grid;
    }

    public void setGrid(String[][] grid) {
        this.grid = grid;
    }

    public void accept(byte[] bytes, String... names) {
        // only its array parameters matter
    }
}
