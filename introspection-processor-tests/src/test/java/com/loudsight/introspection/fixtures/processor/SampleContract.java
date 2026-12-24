package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.Introspect;
import com.loudsight.introspection.annotation.RequiresScope;

import java.util.List;
import java.util.Map;

@Introspect(clazz = SampleContract.class)
public interface SampleContract extends BaseContract<SimpleRecord> {

    @RequiresScope("items:read")
    List<String> search(String query, int limit);

    @RequiresScope("items:write")
    void store(Map<String, List<Integer>> values, String... tags);

    @RequiresScope("items:read")
    long count();

    @RequiresScope("items:read")
    long count(String prefix);

    byte[] unscoped(boolean flag);

    static String ignored() {
        return "static methods are not part of the contract";
    }
}
