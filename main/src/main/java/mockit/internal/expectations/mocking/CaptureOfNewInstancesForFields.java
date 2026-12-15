/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.mocking;

import edu.umd.cs.findbugs.annotations.NonNull;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;

/**
 * The Class CaptureOfNewInstancesForFields.
 */
final class CaptureOfNewInstancesForFields extends CaptureOfNewInstances {
    /**
     * Instantiates a new capture of new instances for fields.
     */
    CaptureOfNewInstancesForFields() {
    }

    /**
     * Reset capture count.
     *
     * @param mockField
     *            the mock field
     */
    void resetCaptureCount(@NonNull Field mockField) {
        Collection<List<Capture>> capturesForAllBaseTypes = getCapturesForAllBaseTypes();

        for (List<Capture> fieldsWithCapture : capturesForAllBaseTypes) {
            resetCaptureCount(mockField, fieldsWithCapture);
        }
    }

    /**
     * Reset capture count.
     *
     * @param mockField
     *            the mock field
     * @param fieldsWithCapture
     *            the fields with capture
     */
    private static void resetCaptureCount(@NonNull Field mockField, @NonNull List<Capture> fieldsWithCapture) {
        for (Capture fieldWithCapture : fieldsWithCapture) {
            if (fieldWithCapture.typeMetadata.field == mockField) {
                fieldWithCapture.reset();
            }
        }
    }
}
