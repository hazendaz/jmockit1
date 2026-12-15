/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.reflection;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.lang.reflect.GenericArrayType;
import java.lang.reflect.GenericDeclaration;
import java.lang.reflect.Member;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

/**
 * The Class GenericTypeReflection.
 */
@SuppressWarnings("OverlyComplexClass")
public final class GenericTypeReflection {
    /** The type parameters to type arguments. */
    @NonNull
    private final Map<String, Type> typeParametersToTypeArguments;
    /** The type parameters to type argument names. */
    @NonNull
    private final Map<String, String> typeParametersToTypeArgumentNames;
    /** The with signatures. */
    private final boolean withSignatures;

    /**
     * Instantiates a new generic type reflection.
     *
     * @param ownerClass
     *            the owner class
     * @param genericType
     *            the generic type
     */
    public GenericTypeReflection(@NonNull Class<?> ownerClass, @Nullable Type genericType) {
        this(ownerClass, genericType, true);
    }

    /**
     * Instantiates a new generic type reflection.
     *
     * @param ownerClass
     *            the owner class
     * @param genericType
     *            the generic type
     * @param withSignatures
     *            the with signatures
     */
    public GenericTypeReflection(@NonNull Class<?> ownerClass, @Nullable Type genericType, boolean withSignatures) {
        typeParametersToTypeArguments = new HashMap<>(4);
        typeParametersToTypeArgumentNames = withSignatures ? new HashMap<>(4) : Map.of();
        this.withSignatures = withSignatures;
        discoverTypeMappings(ownerClass, genericType);
    }

    /**
     * Discover type mappings.
     *
     * @param rawType
     *            the raw type
     * @param genericType
     *            the generic type
     */
    private void discoverTypeMappings(@NonNull Class<?> rawType, @Nullable Type genericType) {
        if (genericType instanceof ParameterizedType) {
            addMappingsFromTypeParametersToTypeArguments(rawType, (ParameterizedType) genericType);
        }

        addGenericTypeMappingsForSuperTypes(rawType);
    }

    /**
     * Add generic type mappings for super types.
     *
     * @param rawType
     *            the raw type
     */
    private void addGenericTypeMappingsForSuperTypes(@NonNull Class<?> rawType) {
        Type superType = rawType;

        while (superType != null && superType != Object.class) {
            Class<?> superClass = (Class<?>) superType;
            superType = superClass.getGenericSuperclass();

            if (superType != null && superType != Object.class) {
                superClass = addGenericTypeMappingsIfParameterized(superType);
                superType = superClass;
            }

            addGenericTypeMappingsForInterfaces(superClass);
        }
    }

    /**
     * Add generic type mappings if parameterized.
     *
     * @param superType
     *            the super type
     *
     * @return the class
     */
    @NonNull
    private Class<?> addGenericTypeMappingsIfParameterized(@NonNull Type superType) {
        if (superType instanceof ParameterizedType) {
            ParameterizedType genericSuperType = (ParameterizedType) superType;
            Class<?> rawType = (Class<?>) genericSuperType.getRawType();
            addMappingsFromTypeParametersToTypeArguments(rawType, genericSuperType);
            return rawType;
        }

        return (Class<?>) superType;
    }

    /**
     * Add generic type mappings for interfaces.
     *
     * @param classOrInterface
     *            the class or interface
     */
    private void addGenericTypeMappingsForInterfaces(@NonNull Class<?> classOrInterface) {
        for (Type implementedInterface : classOrInterface.getGenericInterfaces()) {
            Class<?> implementedType = addGenericTypeMappingsIfParameterized(implementedInterface);
            addGenericTypeMappingsForInterfaces(implementedType);
        }
    }

    /**
     * Add mappings from type parameters to type arguments.
     *
     * @param rawType
     *            the raw type
     * @param genericType
     *            the generic type
     */
    private void addMappingsFromTypeParametersToTypeArguments(@NonNull Class<?> rawType,
            @NonNull ParameterizedType genericType) {
        String ownerTypeDesc = getOwnerClassDesc(rawType);
        TypeVariable<?>[] typeParameters = rawType.getTypeParameters();
        Type[] typeArguments = genericType.getActualTypeArguments();

        for (int i = 0, n = typeParameters.length; i < n; i++) {
            TypeVariable<?> typeParam = typeParameters[i];
            String typeVarName = typeParam.getName();

            if (typeParametersToTypeArguments.containsKey(ownerTypeDesc + ':' + typeVarName)) {
                continue;
            }

            Type typeArg = typeArguments[i];

            if (typeArg instanceof Class<?>) {
                addMappingForClassType(ownerTypeDesc, typeVarName, typeArg);
            } else if (typeArg instanceof TypeVariable<?>) {
                addMappingForTypeVariable(ownerTypeDesc, typeVarName, typeArg);
            } else if (typeArg instanceof ParameterizedType) {
                addMappingForParameterizedType(ownerTypeDesc, typeVarName, typeArg);
            } else if (typeArg instanceof GenericArrayType) {
                addMappingForArrayType(ownerTypeDesc, typeVarName, typeArg);
            } else {
                addMappingForFirstTypeBound(ownerTypeDesc, typeParam);
            }
        }

        Type outerType = genericType.getOwnerType();

        if (outerType instanceof ParameterizedType) {
            ParameterizedType parameterizedOuterType = (ParameterizedType) outerType;
            Class<?> rawOuterType = (Class<?>) parameterizedOuterType.getRawType();
            addMappingsFromTypeParametersToTypeArguments(rawOuterType, parameterizedOuterType);
        }
    }

    /**
     * Add mapping for class type.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeName
     *            the type name
     * @param typeArg
     *            the type arg
     */
    private void addMappingForClassType(@NonNull String ownerTypeDesc, @NonNull String typeName,
            @NonNull Type typeArg) {
        String mappedTypeArgName = null;

        if (withSignatures) {
            Class<?> classArg = (Class<?>) typeArg;
            String ownerClassDesc = getOwnerClassDesc(classArg);
            mappedTypeArgName = classArg.isArray() ? ownerClassDesc : 'L' + ownerClassDesc;
        }

        addTypeMapping(ownerTypeDesc, typeName, typeArg, mappedTypeArgName);
    }

    /**
     * Add mapping for type variable.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeName
     *            the type name
     * @param typeArg
     *            the type arg
     */
    private void addMappingForTypeVariable(@NonNull String ownerTypeDesc, @NonNull String typeName,
            @NonNull Type typeArg) {
        @Nullable
        String mappedTypeArgName = null;

        if (withSignatures) {
            TypeVariable<?> typeVar = (TypeVariable<?>) typeArg;
            String ownerClassDesc = getOwnerClassDesc(typeVar);
            String intermediateTypeArg = ownerClassDesc + ":T" + typeVar.getName();
            mappedTypeArgName = typeParametersToTypeArgumentNames.get(intermediateTypeArg);
        }

        addTypeMapping(ownerTypeDesc, typeName, typeArg, mappedTypeArgName);
    }

    /**
     * Add mapping for parameterized type.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeName
     *            the type name
     * @param typeArg
     *            the type arg
     */
    private void addMappingForParameterizedType(@NonNull String ownerTypeDesc, @NonNull String typeName,
            @NonNull Type typeArg) {
        String mappedTypeArgName = getMappedTypeArgName(typeArg);
        addTypeMapping(ownerTypeDesc, typeName, typeArg, mappedTypeArgName);
    }

    /**
     * Get mapped type arg name.
     *
     * @param typeArg
     *            the type arg
     *
     * @return the string
     */
    @Nullable
    private String getMappedTypeArgName(@NonNull Type typeArg) {
        if (withSignatures) {
            Class<?> classType = getClassType(typeArg);
            return 'L' + getOwnerClassDesc(classType);
        }

        return null;
    }

    /**
     * Add mapping for array type.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeName
     *            the type name
     * @param typeArg
     *            the type arg
     */
    private void addMappingForArrayType(@NonNull String ownerTypeDesc, @NonNull String typeName,
            @NonNull Type typeArg) {
        String mappedTypeArgName = null;

        if (withSignatures) {
            mappedTypeArgName = getMappedTypeArgName((GenericArrayType) typeArg);
        }

        addTypeMapping(ownerTypeDesc, typeName, typeArg, mappedTypeArgName);
    }

    /**
     * Add mapping for first type bound.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeParam
     *            the type param
     */
    private void addMappingForFirstTypeBound(@NonNull String ownerTypeDesc, @NonNull TypeVariable<?> typeParam) {
        Type typeArg = typeParam.getBounds()[0];
        String mappedTypeArgName = getMappedTypeArgName(typeArg);
        addTypeMapping(ownerTypeDesc, typeParam.getName(), typeArg, mappedTypeArgName);
    }

    /**
     * Get owner class desc.
     *
     * @param rawType
     *            the raw type
     *
     * @return the string
     */
    @NonNull
    private static String getOwnerClassDesc(@NonNull Class<?> rawType) {
        return rawType.getName().replace('.', '/');
    }

    /**
     * Get class type.
     *
     * @param type
     *            the type
     *
     * @return the class
     */
    @NonNull
    private Class<?> getClassType(@NonNull Type type) {
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) type;
            return (Class<?>) parameterizedType.getRawType();
        }

        if (type instanceof TypeVariable<?>) {
            TypeVariable<?> typeVar = (TypeVariable<?>) type;
            String typeVarKey = getTypeVariableKey(typeVar);
            @Nullable
            Type typeArg = typeParametersToTypeArguments.get(typeVarKey);

            if (typeArg == null) {
                throw new IllegalArgumentException("Unable to resolve type variable \"" + typeVar.getName() + '"');
            }

            // noinspection TailRecursion
            return getClassType(typeArg);
        }

        return (Class<?>) type;
    }

    /**
     * Get mapped type arg name.
     *
     * @param arrayType
     *            the array type
     *
     * @return the string
     */
    @NonNull
    private String getMappedTypeArgName(@NonNull GenericArrayType arrayType) {
        StringBuilder argName = new StringBuilder(20);
        argName.append('[');

        while (true) {
            Type componentType = arrayType.getGenericComponentType();

            if (!(componentType instanceof GenericArrayType)) {
                Class<?> classType = getClassType(componentType);
                argName.append('L').append(getOwnerClassDesc(classType));
                return argName.toString();
            }
            argName.append('[');
            // noinspection AssignmentToMethodParameter
            arrayType = (GenericArrayType) componentType;
        }
    }

    /**
     * Add type mapping.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeVarName
     *            the type var name
     * @param mappedTypeArg
     *            the mapped type arg
     * @param mappedTypeArgName
     *            the mapped type arg name
     */
    private void addTypeMapping(@NonNull String ownerTypeDesc, @NonNull String typeVarName, @NonNull Type mappedTypeArg,
            @Nullable String mappedTypeArgName) {
        typeParametersToTypeArguments.put(ownerTypeDesc + ':' + typeVarName, mappedTypeArg);

        if (mappedTypeArgName != null) {
            addTypeMapping(ownerTypeDesc, typeVarName, mappedTypeArgName);
        }
    }

    /**
     * Add type mapping.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeVarName
     *            the type var name
     * @param mappedTypeArgName
     *            the mapped type arg name
     */
    private void addTypeMapping(@NonNull String ownerTypeDesc, @NonNull String typeVarName,
            @NonNull String mappedTypeArgName) {
        String typeMappingKey = ownerTypeDesc + ":T" + typeVarName;
        typeParametersToTypeArgumentNames.put(typeMappingKey, mappedTypeArgName);
    }

    /**
     * The Class GenericSignature.
     */
    public final class GenericSignature {
        /** The parameters. */
        private final List<String> parameters = new ArrayList<>();
        /** The parameter type descs. */
        private final String parameterTypeDescs;
        /** The length of parameter type descs. */
        private final int lengthOfParameterTypeDescs;
        /** The current pos. */
        private int currentPos;

        /**
         * Instantiates a new generic signature.
         *
         * @param signature
         *            the signature
         */
        GenericSignature(@NonNull String signature) {
            int p = signature.indexOf('(');
            int q = signature.lastIndexOf(')');
            parameterTypeDescs = signature.substring(p + 1, q);
            lengthOfParameterTypeDescs = parameterTypeDescs.length();
            addTypeDescsToList();
        }

        /**
         * Add type descs to list.
         */
        private void addTypeDescsToList() {
            while (currentPos < lengthOfParameterTypeDescs) {
                addNextParameter();
            }
        }

        /**
         * Add next parameter.
         */
        private void addNextParameter() {
            int startPos = currentPos;
            int endPos;
            char c = parameterTypeDescs.charAt(startPos);

            switch (c) {
                case 'T':
                    endPos = parameterTypeDescs.indexOf(';', startPos);
                    currentPos = endPos;
                    break;
                case 'L':
                    endPos = advanceToEndOfTypeDesc();
                    break;
                case '[': {
                    char elemTypeStart = firstCharacterOfArrayElementType();
                    if (elemTypeStart == 'T') {
                        endPos = parameterTypeDescs.indexOf(';', startPos);
                        currentPos = endPos;
                    } else if (elemTypeStart == 'L') {
                        endPos = advanceToEndOfTypeDesc();
                    } else {
                        endPos = currentPos + 1;
                    }
                    break;
                }
                default:
                    endPos = currentPos + 1;
                    break;
            }

            currentPos++;
            String parameter = parameterTypeDescs.substring(startPos, endPos);
            parameters.add(parameter);
        }

        /**
         * Advance to end of type desc.
         *
         * @return the int
         */
        private int advanceToEndOfTypeDesc() {
            char c = '\0';

            do {
                currentPos++;
                if (currentPos == lengthOfParameterTypeDescs) {
                    break;
                }
                c = parameterTypeDescs.charAt(currentPos);
            } while (c != ';' && c != '<');

            int endPos = currentPos;

            if (c == '<') {
                advancePastTypeArguments();
                currentPos++;
            }

            return endPos;
        }

        /**
         * First character of array element type.
         *
         * @return the char
         */
        private char firstCharacterOfArrayElementType() {
            char c;

            do {
                currentPos++;
                c = parameterTypeDescs.charAt(currentPos);
            } while (c == '[');

            return c;
        }

        /**
         * Advance past type arguments.
         */
        private void advancePastTypeArguments() {
            int angleBracketDepth = 1;

            do {
                currentPos++;
                char c = parameterTypeDescs.charAt(currentPos);
                if (c == '>') {
                    angleBracketDepth--;
                } else if (c == '<') {
                    angleBracketDepth++;
                }
            } while (angleBracketDepth > 0);
        }

        /**
         * Satisfies generic signature.
         *
         * @param otherSignature
         *            the other signature
         *
         * @return true, if successful
         */
        public boolean satisfiesGenericSignature(@NonNull String otherSignature) {
            GenericSignature other = new GenericSignature(otherSignature);
            return areMatchingSignatures(other);
        }

        /**
         * Are matching signatures.
         *
         * @param other
         *            the other
         *
         * @return true, if successful
         */
        private boolean areMatchingSignatures(@NonNull GenericSignature other) {
            int n = parameters.size();

            if (n != other.parameters.size()) {
                return false;
            }

            for (int i = 0; i < n; i++) {
                String p1 = other.parameters.get(i);
                String p2 = parameters.get(i);

                if (!areParametersOfSameType(p1, p2)) {
                    return false;
                }
            }

            return true;
        }

        /**
         * Are parameters of same type.
         *
         * @param param1
         *            the param1
         * @param param2
         *            the param2
         *
         * @return true, if successful
         */
        @SuppressWarnings("MethodWithMultipleLoops")
        private boolean areParametersOfSameType(@NonNull String param1, @NonNull String param2) {
            if (param1.equals(param2)) {
                return true;
            }

            int i = -1;
            char c;
            do {
                i++;
                c = param1.charAt(i);
            } while (c == '[');
            if (c != 'T') {
                return false;
            }

            String typeVarName1 = param1.substring(i);
            String typeVarName2 = param2.substring(i);
            String typeArg1 = null;

            for (Entry<String, String> typeParamAndArgName : typeParametersToTypeArgumentNames.entrySet()) {
                String typeMappingKey = typeParamAndArgName.getKey();
                String typeVarName = typeMappingKey.substring(typeMappingKey.indexOf(':') + 1);

                if (typeVarName.equals(typeVarName1)) {
                    typeArg1 = typeParamAndArgName.getValue();
                    break;
                }
            }

            return typeVarName2.equals(typeArg1);
        }

        /**
         * Satisfies signature.
         *
         * @param otherSignature
         *            the other signature
         *
         * @return true, if successful
         */
        public boolean satisfiesSignature(@NonNull String otherSignature) {
            GenericSignature other = new GenericSignature(otherSignature);
            return other.areMatchingSignatures(this);
        }
    }

    /**
     * Parse signature.
     *
     * @param genericSignature
     *            the generic signature
     *
     * @return the generic signature
     */
    @NonNull
    public GenericSignature parseSignature(@NonNull String genericSignature) {
        return new GenericSignature(genericSignature);
    }

    /**
     * Resolve signature.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param genericSignature
     *            the generic signature
     *
     * @return the string
     */
    @NonNull
    public String resolveSignature(@NonNull String ownerTypeDesc, @NonNull String genericSignature) {
        addTypeArgumentsIfAvailable(ownerTypeDesc, genericSignature);

        int p = genericSignature.lastIndexOf(')') + 1;
        int q = genericSignature.length();
        String returnType = genericSignature.substring(p, q);
        String resolvedReturnType = replaceTypeParametersWithActualTypes(ownerTypeDesc, returnType);

        StringBuilder finalSignature = new StringBuilder(genericSignature);
        finalSignature.replace(p, q, resolvedReturnType);
        return finalSignature.toString();
    }

    /**
     * Add type arguments if available.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param signature
     *            the signature
     */
    private void addTypeArgumentsIfAvailable(@NonNull String ownerTypeDesc, @NonNull String signature) {
        int firstParen = signature.indexOf('(');
        if (firstParen == 0) {
            return;
        }

        int p = 1;
        boolean lastMappingFound = false;

        while (!lastMappingFound) {
            int q = signature.indexOf(':', p);
            String typeVar = signature.substring(p, q);

            q++;

            if (signature.charAt(q) == ':') {
                q++; // an unbounded type argument uses ":" as separator, while a bounded one uses "::"
            }

            int r = signature.indexOf(':', q);

            if (r < 0) {
                r = firstParen - 2;
                lastMappingFound = true;
            } else {
                r = signature.lastIndexOf(';', r);
                p = r + 1;
            }

            String typeArg = signature.substring(q, r);
            addTypeMapping(ownerTypeDesc, typeVar, typeArg);
        }
    }

    /**
     * Replace type parameters with actual types.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeDesc
     *            the type desc
     *
     * @return the string
     */
    @NonNull
    private String replaceTypeParametersWithActualTypes(@NonNull String ownerTypeDesc, @NonNull String typeDesc) {
        if (typeDesc.charAt(0) == 'T' && !typeParametersToTypeArgumentNames.isEmpty()) {
            return replaceTypeParameters(ownerTypeDesc, typeDesc);
        }

        int p = typeDesc.indexOf('<');

        if (p < 0) {
            return typeDesc;
        }

        String resolvedTypeDesc = typeDesc;

        for (Entry<String, String> paramAndArg : typeParametersToTypeArgumentNames.entrySet()) {
            String typeMappingKey = paramAndArg.getKey();
            String typeParam = typeMappingKey.substring(typeMappingKey.indexOf(':') + 1) + ';';
            String typeArg = paramAndArg.getValue() + ';';
            resolvedTypeDesc = resolvedTypeDesc.replace(typeParam, typeArg);
        }

        return resolvedTypeDesc;
    }

    /**
     * Replace type parameters.
     *
     * @param ownerTypeDesc
     *            the owner type desc
     * @param typeDesc
     *            the type desc
     *
     * @return the string
     */
    @NonNull
    private String replaceTypeParameters(@NonNull String ownerTypeDesc, @NonNull String typeDesc) {
        String typeParameter = typeDesc.substring(0, typeDesc.length() - 1);

        while (true) {
            @Nullable
            String typeArg = typeParametersToTypeArgumentNames.get(ownerTypeDesc + ':' + typeParameter);

            if (typeArg == null) {
                return typeDesc;
            }

            if (typeArg.charAt(0) != 'T') {
                return typeArg + ';';
            }

            typeParameter = typeArg;
        }
    }

    /**
     * Resolve type variable.
     *
     * @param typeVariable
     *            the type variable
     *
     * @return the type
     */
    @NonNull
    public Type resolveTypeVariable(@NonNull TypeVariable<?> typeVariable) {
        String typeVarKey = getTypeVariableKey(typeVariable);
        @Nullable
        Type typeArgument = typeParametersToTypeArguments.get(typeVarKey);

        if (typeArgument == null) {
            typeArgument = typeVariable.getBounds()[0];
        }

        if (typeArgument instanceof TypeVariable<?>) {
            typeArgument = resolveTypeVariable((TypeVariable<?>) typeArgument);
        }

        return typeArgument;
    }

    /**
     * Get type variable key.
     *
     * @param typeVariable
     *            the type variable
     *
     * @return the string
     */
    @NonNull
    private static String getTypeVariableKey(@NonNull TypeVariable<?> typeVariable) {
        String ownerClassDesc = getOwnerClassDesc(typeVariable);
        return ownerClassDesc + ':' + typeVariable.getName();
    }

    /**
     * Get owner class desc.
     *
     * @param typeVariable
     *            the type variable
     *
     * @return the string
     */
    @NonNull
    private static String getOwnerClassDesc(@NonNull TypeVariable<?> typeVariable) {
        GenericDeclaration owner = typeVariable.getGenericDeclaration();
        Class<?> ownerClass = owner instanceof Member ? ((Member) owner).getDeclaringClass() : (Class<?>) owner;
        return getOwnerClassDesc(ownerClass);
    }

    /**
     * Are matching types.
     *
     * @param declarationType
     *            the declaration type
     * @param realizationType
     *            the realization type
     *
     * @return true, if successful
     */
    public boolean areMatchingTypes(@NonNull Type declarationType, @NonNull Type realizationType) {
        if (declarationType.equals(realizationType)) {
            return true;
        }

        if (declarationType instanceof Class<?>) {
            if (realizationType instanceof Class<?>) {
                return ((Class<?>) declarationType).isAssignableFrom((Class<?>) realizationType);
            }
        } else if (declarationType instanceof TypeVariable<?>) {
            if (realizationType instanceof TypeVariable<?>) {
                return false;
            }

            // noinspection RedundantIfStatement
            if (areMatchingTypes((TypeVariable<?>) declarationType, realizationType)) {
                return true;
            }
        } else if (declarationType instanceof ParameterizedType) {
            ParameterizedType parameterizedDeclarationType = (ParameterizedType) declarationType;
            ParameterizedType parameterizedRealizationType = getParameterizedType(realizationType);

            if (parameterizedRealizationType != null) {
                return areMatchingTypes(parameterizedDeclarationType, parameterizedRealizationType);
            }
        }

        return false;
    }

    /**
     * Get parameterized type.
     *
     * @param realizationType
     *            the realization type
     *
     * @return the parameterized type
     */
    @Nullable
    private static ParameterizedType getParameterizedType(@NonNull Type realizationType) {
        if (realizationType instanceof ParameterizedType) {
            return (ParameterizedType) realizationType;
        }

        if (realizationType instanceof Class<?>) {
            return findRealizationSupertype((Class<?>) realizationType);
        }

        return null;
    }

    /**
     * Find realization supertype.
     *
     * @param realizationType
     *            the realization type
     *
     * @return the parameterized type
     */
    @Nullable
    private static ParameterizedType findRealizationSupertype(@NonNull Class<?> realizationType) {
        Type realizationSuperclass = realizationType.getGenericSuperclass();
        ParameterizedType parameterizedRealizationType = null;

        if (realizationSuperclass instanceof ParameterizedType) {
            parameterizedRealizationType = (ParameterizedType) realizationSuperclass;
        } else {
            for (Type realizationSupertype : realizationType.getGenericInterfaces()) {
                if (realizationSupertype instanceof ParameterizedType) {
                    parameterizedRealizationType = (ParameterizedType) realizationSupertype;
                    break;
                }
            }
        }

        return parameterizedRealizationType;
    }

    /**
     * Are matching types.
     *
     * @param declarationType
     *            the declaration type
     * @param realizationType
     *            the realization type
     *
     * @return true, if successful
     */
    private boolean areMatchingTypes(@NonNull TypeVariable<?> declarationType, @NonNull Type realizationType) {
        String typeVarKey = getTypeVariableKey(declarationType);
        @Nullable
        Type resolvedType = typeParametersToTypeArguments.get(typeVarKey);

        return resolvedType != null && (resolvedType.equals(realizationType)
                || typeSatisfiesResolvedTypeVariable(resolvedType, realizationType));
    }

    /**
     * Are matching types.
     *
     * @param declarationType
     *            the declaration type
     * @param realizationType
     *            the realization type
     *
     * @return true, if successful
     */
    private boolean areMatchingTypes(@NonNull ParameterizedType declarationType,
            @NonNull ParameterizedType realizationType) {
        return declarationType.getRawType().equals(realizationType.getRawType())
                && haveMatchingActualTypeArguments(declarationType, realizationType);
    }

    /**
     * Have matching actual type arguments.
     *
     * @param declarationType
     *            the declaration type
     * @param realizationType
     *            the realization type
     *
     * @return true, if successful
     */
    private boolean haveMatchingActualTypeArguments(@NonNull ParameterizedType declarationType,
            @NonNull ParameterizedType realizationType) {
        Type[] declaredTypeArguments = declarationType.getActualTypeArguments();
        Type[] concreteTypeArguments = realizationType.getActualTypeArguments();

        for (int i = 0, n = declaredTypeArguments.length; i < n; i++) {
            Type declaredTypeArg = declaredTypeArguments[i];
            Type concreteTypeArg = concreteTypeArguments[i];

            if (declaredTypeArg instanceof TypeVariable<?>) {
                if (areMatchingTypeArguments((TypeVariable<?>) declaredTypeArg, concreteTypeArg)) {
                    continue;
                }
            } else if (areMatchingTypes(declaredTypeArg, concreteTypeArg)) {
                continue;
            }

            return false;
        }

        return true;
    }

    /**
     * Are matching type arguments.
     *
     * @param declaredType
     *            the declared type
     * @param concreteType
     *            the concrete type
     *
     * @return true, if successful
     */
    @SuppressWarnings("RedundantIfStatement")
    private boolean areMatchingTypeArguments(@NonNull TypeVariable<?> declaredType, @NonNull Type concreteType) {
        String typeVarKey = getTypeVariableKey(declaredType);
        @Nullable
        Type resolvedType = typeParametersToTypeArguments.get(typeVarKey);

        if (resolvedType != null) {
            if (resolvedType.equals(concreteType) || concreteType instanceof Class<?>
                    && typeSatisfiesResolvedTypeVariable(resolvedType, (Class<?>) concreteType)) {
                return true;
            }

            if (concreteType instanceof WildcardType
                    && typeSatisfiesUpperBounds(resolvedType, ((WildcardType) concreteType).getUpperBounds())) {
                return true;
            }
        } else if (typeSatisfiesUpperBounds(concreteType, declaredType.getBounds())) {
            return true;
        }

        return false;
    }

    /**
     * Type satisfies resolved type variable.
     *
     * @param resolvedType
     *            the resolved type
     * @param realizationType
     *            the realization type
     *
     * @return true, if successful
     */
    private boolean typeSatisfiesResolvedTypeVariable(@NonNull Type resolvedType, @NonNull Type realizationType) {
        Class<?> realizationClass = getClassType(realizationType);
        return typeSatisfiesResolvedTypeVariable(resolvedType, realizationClass);
    }

    /**
     * Type satisfies resolved type variable.
     *
     * @param resolvedType
     *            the resolved type
     * @param realizationType
     *            the realization type
     *
     * @return true, if successful
     */
    private boolean typeSatisfiesResolvedTypeVariable(@NonNull Type resolvedType, @NonNull Class<?> realizationType) {
        Class<?> resolvedClass = getClassType(resolvedType);
        return resolvedClass.isAssignableFrom(realizationType);
    }

    /**
     * Type satisfies upper bounds.
     *
     * @param type
     *            the type
     * @param upperBounds
     *            the upper bounds
     *
     * @return true, if successful
     */
    private boolean typeSatisfiesUpperBounds(@NonNull Type type, @NonNull Type[] upperBounds) {
        Class<?> classType = getClassType(type);

        for (Type upperBound : upperBounds) {
            Class<?> classBound = getClassType(upperBound);

            if (!classBound.isAssignableFrom(classType)) {
                return false;
            }
        }

        return true;
    }
}
