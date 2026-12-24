package com.loudsight.introspection.processor;

import java.util.Set;

import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.MirroredTypeException;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import com.loudsight.useful.helper.logging.LoggingHelper;
import com.loudsight.introspection.annotation.Introspect;
import com.loudsight.introspection.processor.generation.MetaGeneratorService;

public class IntrospectedMetaProcessor {

    private static final LoggingHelper logger = LoggingHelper.wrap(IntrospectedMetaProcessor.class);

//    private final Types types;
    private final MetaGeneratorService metaGeneratorService;

    public IntrospectedMetaProcessor(Types types, Elements elementUtils) {
//        this.types = types;
        this.metaGeneratorService = new MetaGeneratorService(types, elementUtils);
    }

    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        logger.logInfo("processing " + annotations);
        Set<? extends Element> annotatedElements = roundEnv.getElementsAnnotatedWith(Introspect.class);

        for (Element element : annotatedElements) {
            transformElementToModel(element, element.getAnnotation(Introspect.class));
        }
        return false;
    }

    public MetaInfo transformElementToModel(Element element, Introspect annotation) {
        logger.logInfo("processing " + element);

        return metaGeneratorService.getMetaInfo(targetOf(element, annotation));
    }

    /** The type {@code clazz} names, which is the annotated element when it is left out. */
    public static TypeElement targetOf(Element element, Introspect annotation) {
        try {
            annotation.clazz();
        } catch (MirroredTypeException mte) {
            return mte.getTypeMirror() instanceof DeclaredType declared
                    ? (TypeElement) declared.asElement()
                    : (TypeElement) element;
        }
        throw new IllegalStateException("@Introspect(clazz=...) did not throw MirroredTypeException as expected");
    }

    public void finalizeElementProcessing(MetaInfo model) {
        // No finalization needed; overridable hook for subclasses.
    }
}
