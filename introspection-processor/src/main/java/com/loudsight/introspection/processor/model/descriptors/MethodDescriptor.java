package com.loudsight.introspection.processor.model.descriptors;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MethodDescriptor {

    private final String name;
    private final List<String> modifiers;
    private final Map<String, String> arguments;
    private final String returnType;

    private final CodeBlockDescriptor codeDescriptor;

    public MethodDescriptor(String name, String returnType) {
        this.name = name;
        this.returnType = returnType;
        this.arguments = new HashMap<>();
        this.modifiers = new ArrayList<>();
        this.codeDescriptor = new CodeBlockDescriptor().setCodeIndentationLevel(2);
    }

    public MethodDescriptor addArgument(String argName, String argType) {
        this.arguments.put(argName, argType);
        return this;
    }

    public MethodDescriptor addModifier(String modifier) {
        this.modifiers.add(modifier);
        return this;
    }

    public String getName() {
        return name;
    }

    public List<String> getModifiers() {
        return Collections.unmodifiableList(modifiers);
    }

    public Map<String, String> getArguments() {
        return Collections.unmodifiableMap(arguments);
    }

    public String getReturnType() {
        return returnType;
    }

    public CodeBlockDescriptor getCodeDescriptor() {
        return this.codeDescriptor;
    }

    public MethodDescriptor addCodeLine(String line) {
        this.codeDescriptor.addLine(line);
        return this;
    }


    @Override
    public String toString() {
        return toStringZZ(arguments, codeDescriptor, modifiers, returnType, name);
    }

    public static String toStringZZ(Map<String, String> arguments,
                                    CodeBlockDescriptor codeDescriptor,
                                    List<String> modifiers, String returnType, String name) {
        StringBuilder argList = new StringBuilder();
        if (!arguments.isEmpty()) {
            for (Map.Entry<String, String> entry : arguments.entrySet()) {
                argList.append(entry.getValue()).append(" ").append(entry.getKey()).append(", ");
            }
            argList.delete(argList.length() - 2, argList.length());
        }
        StringBuilder codeBlock = new StringBuilder();
        if (codeDescriptor.isNotEmpty()) {
            codeBlock.append(codeDescriptor);
        } else {
            codeBlock.append("{}");
        }
        return String.format(Locale.ROOT, "%s %s %s(%s)%s",
                String.join(" ", modifiers),
                returnType,
                name,
                argList,
                codeBlock);
    }
}
