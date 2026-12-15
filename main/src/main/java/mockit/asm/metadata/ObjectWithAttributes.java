/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.asm.metadata;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

import java.util.List;

import mockit.asm.metadata.ClassMetadataReader.AnnotationInfo;

/**
 * The Class ObjectWithAttributes.
 */
class ObjectWithAttributes {
    /** The annotations. */
    @Nullable
    public List<AnnotationInfo> annotations;

    /**
     * Instantiates a new object with attributes.
     */
    ObjectWithAttributes() {
    }

    /**
     * Has annotation.
     *
     * @param annotationName
     *            the annotation name
     *
     * @return true, if successful
     */
    public final boolean hasAnnotation(@NonNull String annotationName) {
        if (annotations != null) {
            for (AnnotationInfo annotation : annotations) {
                if (annotationName.equals(annotation.name)) {
                    return true;
                }
            }
        }

        return false;
    }
}
