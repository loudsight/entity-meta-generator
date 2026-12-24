package com.loudsight.introspection.processor.model.descriptors;

import javax.lang.model.element.*;
import javax.lang.model.util.ElementKindVisitor8;

public final class TypeMapper extends ElementKindVisitor8<TypeMapper, Void> {

    private final ClassDescriptor classDescriptor;

    public TypeMapper() {
        this.classDescriptor = new ClassDescriptor();
    }

    @Override
    public TypeMapper visitTypeAsClass(TypeElement e, Void unused) {
        this.classDescriptor.setClassName(e.getSimpleName().toString());
        String qualifiedName = e.getQualifiedName().toString();
        this.classDescriptor.setPackageName(qualifiedName.substring(0, qualifiedName.lastIndexOf('.')));
        for (Element element : e.getEnclosedElements()) {
            analyzeElement(element);
        }
        return this;
    }

    @Override
    public TypeMapper visitTypeAsEnum(TypeElement e, Void unused) {
        return visitTypeAsClass(e, null);
    }


    @Override
    public TypeMapper visitTypeAsRecord(TypeElement e, Void unused) {
        return visitTypeAsClass(e, null);
    }

    // A switch on ElementKind: the arrow form avoids StatementSwitchToExpressionSwitch, and the
    // default arm delegates to a named no-op so PMD sees no empty block. Every other element kind
    // is ignored, exactly as `default: break;` was.
    private void analyzeElement(Element e) {
        switch (e.getKind()) {
            case CONSTRUCTOR -> analyzeConstructor(e);
            case FIELD -> analyzeField(e);
            case METHOD -> analyzeMethod(e);
            default -> ignoreElement();
        }
    }

    private void ignoreElement() {
        // other element kinds carry no descriptor data
    }

    private void analyzeConstructor(Element e) {
        ConstructorDescriptor constructorDescriptor = new ConstructorDescriptor(
                this.classDescriptor.getClassName());
        for (Modifier m : e.getModifiers()) {
            constructorDescriptor.addModifier(m.name());
        }
        ExecutableElement constructorElement = (ExecutableElement) e;
        for (VariableElement parameter : constructorElement.getParameters()) {
            constructorDescriptor.addArgument(parameter.getSimpleName().toString(),
                    parameter.asType().toString());
        }
        this.classDescriptor.addConstructor(constructorDescriptor);
    }

    private void analyzeField(Element e) {
        String modifier = e.getModifiers().toString();
        String name = e.getSimpleName().toString();
        String type = e.asType().toString();
        this.classDescriptor.addAttribute(new AttributeDescriptor(name, type, modifier));
    }

    private void analyzeMethod(Element e) {
        String methodName = e.getSimpleName().toString();
        String methodReturnType = ((ExecutableElement) e).getReturnType().toString();
        MethodDescriptor methodDescriptor = new MethodDescriptor(methodName, methodReturnType);
        for (Modifier m : e.getModifiers()) {
            methodDescriptor.addModifier(m.name());
        }
        for (Element enclosed : e.getEnclosedElements()) {
            methodDescriptor.addArgument(enclosed.getSimpleName().toString(),
                    enclosed.getKind().name());
        }
        this.classDescriptor.addMethod(methodDescriptor);
    }

    public ClassDescriptor getClassDescriptor() {
        return classDescriptor;
    }
}
