package com.loudsight.introspection.processor.model;

import javax.lang.model.type.TypeMirror;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Locale;

public class GenericIntrospectedTypeInfo extends IntrospectedTypeInfo {

    private final List<IntrospectedTypeInfo> genericArguments;
    private final String str;

    public GenericIntrospectedTypeInfo(String typeName, List<IntrospectedTypeInfo> genericArguments, TypeMirror type) {
        super(typeName, true, type);

        this.genericArguments = List.copyOf(genericArguments);
        var genericArgumentsStr =

                genericArguments.stream().map(IntrospectedTypeInfo::toString).collect(Collectors.joining(", "));
        str = String.format(Locale.ROOT, "%s<%s>", typeName, genericArgumentsStr);
    }


    public List<IntrospectedTypeInfo> getGenericArguments() {
        return genericArguments;
    }

    @Override
    public String toString() {
        return str;
    }
}
