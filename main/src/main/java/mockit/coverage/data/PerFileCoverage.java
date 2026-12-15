/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.coverage.data;

import java.io.Serializable;

import org.checkerframework.checker.index.qual.NonNegative;

/**
 * The Interface PerFileCoverage.
 */
public interface PerFileCoverage extends Serializable {
    /**
     * Gets the total items.
     *
     * @return the total items
     */
    @NonNegative
    int getTotalItems();

    /**
     * Gets the covered items.
     *
     * @return the covered items
     */
    @NonNegative
    int getCoveredItems();

    /**
     * Gets the coverage percentage.
     *
     * @return the coverage percentage
     */
    int getCoveragePercentage();
}
