/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations.argumentMatching;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * Matches a decimal argument against another within a given margin of error.
 */
public final class NumericEqualityMatcher implements ArgumentMatcher<NumericEqualityMatcher> {
    /** The value. */
    private final double value;
    /** The delta. */
    private final double delta;

    /**
     * Instantiates a new numeric equality matcher.
     *
     * @param value
     *            the value
     * @param delta
     *            the delta
     */
    public NumericEqualityMatcher(double value, double delta) {
        this.value = value;
        this.delta = delta;
    }

    @Override
    @SuppressWarnings("FloatingPointEquality")
    public boolean same(@NonNull NumericEqualityMatcher other) {
        return value == other.value && delta == other.delta;
    }

    @Override
    @SuppressWarnings("ParameterNameDiffersFromOverriddenParameter")
    public boolean matches(@Nullable Object decimalValue) {
        return decimalValue instanceof Number && actualDelta((Number) decimalValue) <= delta;
    }

    /**
     * Actual delta.
     *
     * @param decimalValue
     *            the decimal value
     *
     * @return the double
     */
    private double actualDelta(@NonNull Number decimalValue) {
        return Math.abs(decimalValue.doubleValue() - value);
    }

    @Override
    public void writeMismatchPhrase(@NonNull ArgumentMismatch argumentMismatch) {
        argumentMismatch.append("a numeric value within ").append(delta).append(" of ").append(value);
    }
}
