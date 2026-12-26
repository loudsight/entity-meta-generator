package ${packageName};

import com.loudsight.introspection.IntrospectedInstantiator;
import com.loudsight.introspection.DefaultMeta;
import com.loudsight.introspection.model.IntrospectedAnnotation;
import com.loudsight.introspection.model.IntrospectedConstructor;
import com.loudsight.introspection.model.IntrospectedField;
import com.loudsight.introspection.model.IntrospectedMethod;
import com.loudsight.introspection.model.IntrospectedParameter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.stream.Collectors;


public class ${simpleTypeName}Meta extends DefaultMeta<${simpleTypeName}> {

    private static class LazyHolder {
        static final ${simpleTypeName}Meta INSTANCE = new ${simpleTypeName}Meta();
    }

    public static ${simpleTypeName}Meta getInstance() {
        return LazyHolder.INSTANCE;
    }

    ${fields}

    private static final List<IntrospectedField<${simpleTypeName}, ?>> _fields = List.of(
        // ${fieldList}
    );

    private static final List<IntrospectedConstructor> constructors = List.of(
        // ${constructorList}
    );

    private static final List<IntrospectedAnnotation> annotations = List.of(
        // ${annotationList}
    );

    private static final Map<String, IntrospectedField<${simpleTypeName}, ?>> mapOfFields = _fields.stream().collect(
                                                                                        Collectors.toMap(
                                                                                            it -> it.getName(),
                                                                                            it -> it
                                                                                        )
                                                                                );

    private ${simpleTypeName}Meta() {
        super(
        "${packageName}.${simpleTypeName}",
                    "${simpleTypeName}",
                    ${simpleTypeName}.class,
                    ${simpleTypeName}Meta._fields,
                    ${simpleTypeName}Meta.constructors,
                    ${simpleTypeName}Meta.annotations,
                    Collections.emptyList(),
                    Collections.emptyList()
        );
    }


    @Override
    public ${simpleTypeName} newInstance( Map<String, ?> fieldMap) {
        return IntrospectedInstantiator.getInstance().invoke(constructors, mapOfFields, fieldMap);
    }
}
