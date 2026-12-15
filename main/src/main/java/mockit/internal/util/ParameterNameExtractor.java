/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.util.EnumSet;
import java.util.List;

import mockit.asm.metadata.ClassMetadataReader;
import mockit.asm.metadata.ClassMetadataReader.Attribute;
import mockit.asm.metadata.ClassMetadataReader.MethodInfo;
import mockit.internal.ClassFile;
import mockit.internal.state.ParameterNames;

/**
 * The Class ParameterNameExtractor.
 */
public final class ParameterNameExtractor {
    /** The parameters. */
    private static final EnumSet<Attribute> PARAMETERS = EnumSet.of(Attribute.Parameters);

    /**
     * Instantiates a new parameter name extractor.
     */
    private ParameterNameExtractor() {
    }

    /**
     * Extract names.
     *
     * @param classOfInterest
     *            the class of interest
     *
     * @return the string
     */
    @NonNull
    public static String extractNames(@NonNull Class<?> classOfInterest) {
        String className = classOfInterest.getName();
        String classDesc = className.replace('.', '/');

        if (!ParameterNames.hasNamesForClass(classDesc)) {
            byte[] classfile = ClassFile.readBytesFromClassFile(classDesc);
            ClassMetadataReader cmr = new ClassMetadataReader(classfile, PARAMETERS);
            List<MethodInfo> methods = cmr.getMethods();

            for (MethodInfo method : methods) {
                if (!method.isSynthetic()) {
                    String[] parameters = method.parameters;

                    if (parameters != null) {
                        ParameterNames.register(classDesc, method.name, method.desc, parameters);
                    }
                }
            }
        }

        return classDesc;
    }
}
