/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import mockit.internal.state.ParameterNames;

/**
 * The Class MethodFormatter.
 */
public final class MethodFormatter {
    /** The constructor name. */
    private static final Pattern CONSTRUCTOR_NAME = Pattern.compile("<init>");
    /** The java lang prefix. */
    private static final Pattern JAVA_LANG_PREFIX = Pattern.compile("java/lang/");

    /** The out. */
    @NonNull
    private final StringBuilder out;
    /** The parameter types. */
    @NonNull
    private final List<String> parameterTypes;
    /** The class desc. */
    @NonNull
    private final String classDesc;
    /** The method desc. */
    @NonNull
    private String methodDesc;

    // Auxiliary fields for handling method parameters:
    /** The parameter index. */
    private int parameterIndex;
    /** The type desc pos. */
    private int typeDescPos;
    /** The type code. */
    private char typeCode;
    /** The array dimensions. */
    private int arrayDimensions;

    /**
     * Instantiates a new method formatter.
     *
     * @param classDesc
     *            the class desc
     */
    public MethodFormatter(@Nullable String classDesc) {
        out = new StringBuilder();
        parameterTypes = new ArrayList<>(5);
        this.classDesc = classDesc;
        methodDesc = "";
    }

    /**
     * Instantiates a new method formatter.
     *
     * @param classDesc
     *            the class desc
     * @param methodNameAndDesc
     *            the method name and desc
     */
    public MethodFormatter(@NonNull String classDesc, @NonNull String methodNameAndDesc) {
        this(classDesc, methodNameAndDesc, true);
    }

    /**
     * Instantiates a new method formatter.
     *
     * @param classDesc
     *            the class desc
     * @param methodNameAndDesc
     *            the method name and desc
     * @param withParametersAppended
     *            the with parameters appended
     */
    public MethodFormatter(@NonNull String classDesc, @NonNull String methodNameAndDesc,
            boolean withParametersAppended) {
        out = new StringBuilder();
        parameterTypes = new ArrayList<>(5);
        this.classDesc = classDesc;
        methodDesc = "";
        methodDesc = methodNameAndDesc;
        appendFriendlyMethodSignature(withParametersAppended);
    }

    @Override
    public String toString() {
        return out.toString();
    }

    /**
     * Gets the parameter types.
     *
     * @return the parameter types
     */
    @NonNull
    public List<String> getParameterTypes() {
        return parameterTypes;
    }

    /**
     * Append friendly method signature.
     *
     * @param withParametersAppended
     *            the with parameters appended
     */
    private void appendFriendlyMethodSignature(boolean withParametersAppended) {
        String className = classDesc.replace('/', '.');
        out.append(className).append('#');

        String constructorName = getConstructorName(className);
        String friendlyDesc = CONSTRUCTOR_NAME.matcher(methodDesc).replaceFirst(constructorName);

        int leftParenNextPos = friendlyDesc.indexOf('(') + 1;
        int rightParenPos = friendlyDesc.indexOf(')');

        if (leftParenNextPos < rightParenPos) {
            out.append(friendlyDesc, 0, leftParenNextPos);

            String concatenatedParameterTypes = friendlyDesc.substring(leftParenNextPos, rightParenPos);

            if (withParametersAppended) {
                parameterIndex = 0;
                appendParameterTypesAndNames(concatenatedParameterTypes);
                out.append(')');
            } else {
                addParameterTypes(concatenatedParameterTypes);
            }
        } else {
            out.append(friendlyDesc, 0, rightParenPos + 1);
        }
    }

    /**
     * Get constructor name.
     *
     * @param className
     *            the class name
     *
     * @return the string
     */
    @NonNull
    private static String getConstructorName(@NonNull String className) {
        int p = className.lastIndexOf('.');
        String constructorName = p < 0 ? className : className.substring(p + 1);

        // noinspection ReuseOfLocalVariable
        p = constructorName.lastIndexOf('$');

        if (p > 0) {
            constructorName = constructorName.substring(p + 1);
        }

        return constructorName;
    }

    /**
     * Append parameter types and names.
     *
     * @param typeDescs
     *            the type descs
     */
    private void appendParameterTypesAndNames(@NonNull String typeDescs) {
        String sep = "";

        for (String typeDesc : typeDescs.split(";", 0)) {
            out.append(sep);

            if (typeDesc.charAt(0) == 'L') {
                appendParameterType(friendlyReferenceType(typeDesc));
                appendParameterName();
            } else {
                appendPrimitiveParameterTypesAndNames(typeDesc);
            }

            sep = ", ";
        }
    }

    /**
     * Friendly reference type.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return the string
     */
    @NonNull
    private static String friendlyReferenceType(@NonNull String typeDesc) {
        return JAVA_LANG_PREFIX.matcher(typeDesc.substring(1)).replaceAll("").replace('/', '.');
    }

    /**
     * Append parameter type.
     *
     * @param friendlyTypeDesc
     *            the friendly type desc
     */
    private void appendParameterType(@NonNull String friendlyTypeDesc) {
        out.append(friendlyTypeDesc);
        parameterTypes.add(friendlyTypeDesc);
    }

    /**
     * Append parameter name.
     */
    private void appendParameterName() {
        if (classDesc == null) {
            return;
        }
        Class<?> type;
        try {
            type = Class.forName(classDesc.replace('/', '.'), false, Thread.currentThread().getContextClassLoader());
        } catch (ClassNotFoundException | LinkageError unavailable) {
            return;
        }
        String name = ParameterNames.getName(type, methodDesc, parameterIndex);

        if (name != null) {
            out.append(' ').append(name);
        }

        parameterIndex++;
    }

    /**
     * Append primitive parameter types and names.
     *
     * @param typeDesc
     *            the type desc
     */
    private void appendPrimitiveParameterTypesAndNames(@NonNull String typeDesc) {
        String sep = "";

        for (typeDescPos = 0; typeDescPos < typeDesc.length(); typeDescPos++) {
            typeCode = typeDesc.charAt(typeDescPos);
            advancePastArrayDimensionsIfAny(typeDesc);

            out.append(sep);

            String paramType = getTypeNameForTypeDesc(typeDesc) + getArrayBrackets();
            appendParameterType(paramType);
            appendParameterName();

            sep = ", ";
        }
    }

    /**
     * Add parameter types.
     *
     * @param typeDescs
     *            the type descs
     */
    private void addParameterTypes(@NonNull String typeDescs) {
        for (String typeDesc : typeDescs.split(";", 0)) {
            if (typeDesc.charAt(0) == 'L') {
                parameterTypes.add(friendlyReferenceType(typeDesc));
            } else {
                addPrimitiveParameterTypes(typeDesc);
            }
        }
    }

    /**
     * Add primitive parameter types.
     *
     * @param typeDesc
     *            the type desc
     */
    private void addPrimitiveParameterTypes(@NonNull String typeDesc) {
        for (typeDescPos = 0; typeDescPos < typeDesc.length(); typeDescPos++) {
            typeCode = typeDesc.charAt(typeDescPos);
            advancePastArrayDimensionsIfAny(typeDesc);

            String paramType = getTypeNameForTypeDesc(typeDesc) + getArrayBrackets();
            parameterTypes.add(paramType);
        }
    }

    /**
     * Get type name for type desc.
     *
     * @param typeDesc
     *            the type desc
     *
     * @return the string
     */
    @NonNull
    @SuppressWarnings("OverlyComplexMethod")
    private String getTypeNameForTypeDesc(@NonNull String typeDesc) {
        String paramType;

        switch (typeCode) {
            case 'B':
                return "byte";
            case 'C':
                return "char";
            case 'D':
                return "double";
            case 'F':
                return "float";
            case 'I':
                return "int";
            case 'J':
                return "long";
            case 'S':
                return "short";
            case 'V':
                return "void";
            case 'Z':
                return "boolean";
            case 'L':
                paramType = friendlyReferenceType(typeDesc.substring(typeDescPos));
                typeDescPos = typeDesc.length();
                break;
            default:
                paramType = typeDesc.substring(typeDescPos);
                typeDescPos = typeDesc.length();
        }

        return paramType;
    }

    /**
     * Advance past array dimensions if any.
     *
     * @param param
     *            the param
     */
    private void advancePastArrayDimensionsIfAny(@NonNull String param) {
        arrayDimensions = 0;

        while (typeCode == '[') {
            typeDescPos++;
            typeCode = param.charAt(typeDescPos);
            arrayDimensions++;
        }
    }

    /**
     * Gets the array brackets.
     *
     * @return the array brackets
     */
    @NonNull
    private String getArrayBrackets() {
        @SuppressWarnings("NonConstantStringShouldBeStringBuffer")
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < arrayDimensions; i++) {
            // noinspection StringContatenationInLoop
            result.append("[]");
        }

        return result.toString();
    }

    /**
     * Append.
     *
     * @param text
     *            the text
     */
    public void append(@NonNull String text) {
        out.append(text);
    }
}
