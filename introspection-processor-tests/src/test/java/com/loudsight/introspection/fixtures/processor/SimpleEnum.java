package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = SimpleEnum.class)
public enum SimpleEnum {
    ONE,
    TWO
}
