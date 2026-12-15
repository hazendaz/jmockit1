/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.expectations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The Class EquivalentInstancesTest.
 */
final class EquivalentInstancesTest {

    /** The equivalent instances. */
    private EquivalentInstances equivalentInstances;
    /** The mock1. */
    private final Object mock1 = new Object();
    /** The mock2. */
    private final Object mock2 = new Object();
    /** The mock3. */
    private final Object mock3 = new Object();

    /**
     * Instantiates a new equivalent instances test.
     */
    EquivalentInstancesTest() {
    }

    /**
     * Set up.
     */
    @BeforeEach
    void setUp() {
        equivalentInstances = new EquivalentInstances();
    }

    /**
     * Checks if is equivalent instance when same object.
     */
    @Test
    void isEquivalentInstanceWhenSameObject() {
        assertTrue(equivalentInstances.isEquivalentInstance(mock1, mock1));
    }

    /**
     * Checks if is equivalent instance when different objects.
     */
    @Test
    void isEquivalentInstanceWhenDifferentObjects() {
        assertFalse(equivalentInstances.isEquivalentInstance(mock1, mock2));
    }

    /**
     * Checks if is equivalent instance when in replacement map.
     */
    @Test
    void isEquivalentInstanceWhenInReplacementMap() {
        equivalentInstances.replacementMap.put(mock2, mock1);
        assertTrue(equivalentInstances.isEquivalentInstance(mock1, mock2));
    }

    /**
     * Checks if is equivalent instance when in instance map.
     */
    @Test
    void isEquivalentInstanceWhenInInstanceMap() {
        equivalentInstances.instanceMap.put(mock2, mock1);
        assertTrue(equivalentInstances.isEquivalentInstance(mock1, mock2));
    }

    /**
     * Checks if is equivalent instance when in instance map reverse.
     */
    @Test
    void isEquivalentInstanceWhenInInstanceMapReverse() {
        equivalentInstances.instanceMap.put(mock1, mock2);
        assertTrue(equivalentInstances.isEquivalentInstance(mock1, mock2));
    }

    /**
     * Are non equivalent instances when both not in maps.
     */
    @Test
    void areNonEquivalentInstancesWhenBothNotInMaps() {
        // Neither in maps -> recordedInstanceMatchingAnyInstance=true, invokedInstanceMatchingSpecificInstance=false
        assertFalse(equivalentInstances.areNonEquivalentInstances(mock1, mock2));
    }

    /**
     * Are non equivalent instances when only invoked is in map.
     */
    @Test
    void areNonEquivalentInstancesWhenOnlyInvokedIsInMap() {
        equivalentInstances.instanceMap.put(mock2, mock3);
        // invocationInstance (mock1) not in maps -> recordedInstanceMatchingAnyInstance=true
        // invokedInstance (mock2) is in maps -> invokedInstanceMatchingSpecificInstance=true
        assertTrue(equivalentInstances.areNonEquivalentInstances(mock1, mock2));
    }

    /**
     * Are non equivalent instances when invocation instance is in map.
     */
    @Test
    void areNonEquivalentInstancesWhenInvocationInstanceIsInMap() {
        equivalentInstances.instanceMap.put(mock1, mock3);
        // invocationInstance (mock1) is in maps -> recordedInstanceMatchingAnyInstance=false
        assertFalse(equivalentInstances.areNonEquivalentInstances(mock1, mock2));
    }

    /**
     * Are matching instances when match instance true and same object.
     */
    @Test
    void areMatchingInstancesWhenMatchInstanceTrueAndSameObject() {
        assertTrue(equivalentInstances.areMatchingInstances(true, mock1, mock1));
    }

    /**
     * Are matching instances when match instance false and empty map.
     */
    @Test
    void areMatchingInstancesWhenMatchInstanceFalseAndEmptyMap() {
        assertTrue(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Are matching instances when match instance false and same object.
     */
    @Test
    void areMatchingInstancesWhenMatchInstanceFalseAndSameObject() {
        equivalentInstances.instanceMap.put(mock3, mock1);
        // mock1 == mock2 is false, but they're not in different equivalence sets if map is empty for them
        assertTrue(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Are matching instances when in different equivalence sets.
     */
    @Test
    void areMatchingInstancesWhenInDifferentEquivalenceSets() {
        equivalentInstances.instanceMap.put(mock1, mock3);
        equivalentInstances.instanceMap.put(mock2, new Object());
        // mock1 and mock2 are in different entries -> are in different equivalence sets
        assertFalse(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Are in different equivalence sets when mock1 equivalent is mock2.
     */
    @Test
    void areInDifferentEquivalenceSetsWhenMock1EquivalentIsMock2() {
        equivalentInstances.instanceMap.put(mock1, mock2);
        // mock1Equivalent == mock2 -> not in different sets -> areMatchingInstances returns true
        assertTrue(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Are in different equivalence sets when mock2 equivalent is mock1.
     */
    @Test
    void areInDifferentEquivalenceSetsWhenMock2EquivalentIsMock1() {
        equivalentInstances.instanceMap.put(mock2, mock1);
        // mock2Equivalent == mock1 -> not in different sets
        assertTrue(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Instance map has mocks in separate entries returns false.
     */
    @Test
    void instanceMapHasMocksInSeparateEntriesReturnsFalse() {
        // Only mock1 is in map, not mock2
        equivalentInstances.instanceMap.put(mock1, mock3);
        // mock1 found in map but mock2 not -> return false
        assertTrue(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Instance map has mocks in separate entries returns true.
     */
    @Test
    void instanceMapHasMocksInSeparateEntriesReturnsTrue() {
        // Both mock1 and mock2 are keys in the map (with different values)
        equivalentInstances.instanceMap.put(mock1, mock3);
        equivalentInstances.instanceMap.put(mock2, new Object());
        assertFalse(equivalentInstances.areMatchingInstances(false, mock1, mock2));
    }

    /**
     * Gets the replacement instance for method invocation for constructor.
     */
    @Test
    void getReplacementInstanceForMethodInvocationForConstructor() {
        equivalentInstances.replacementMap.put(mock1, mock2);
        // Constructor method name starts with '<'
        assertNull(equivalentInstances.getReplacementInstanceForMethodInvocation(mock1, "<init>()V"));
    }

    /**
     * Gets the replacement instance for method invocation for regular method.
     */
    @Test
    void getReplacementInstanceForMethodInvocationForRegularMethod() {
        equivalentInstances.replacementMap.put(mock1, mock2);
        assertEquals(mock2, equivalentInstances.getReplacementInstanceForMethodInvocation(mock1, "doSomething()V"));
    }

    /**
     * Gets the replacement instance for method invocation returns null when not in map.
     */
    @Test
    void getReplacementInstanceForMethodInvocationReturnsNullWhenNotInMap() {
        assertNull(equivalentInstances.getReplacementInstanceForMethodInvocation(mock1, "doSomething()V"));
    }

    /**
     * Checks if is replacement instance for constructor returns false.
     */
    @Test
    void isReplacementInstanceForConstructorReturnsFalse() {
        equivalentInstances.replacementMap.put(mock1, mock2);
        assertFalse(equivalentInstances.isReplacementInstance(mock1, "<init>()V"));
    }

    /**
     * Checks if is replacement instance for regular method when key in map.
     */
    @Test
    void isReplacementInstanceForRegularMethodWhenKeyInMap() {
        equivalentInstances.replacementMap.put(mock1, mock2);
        assertTrue(equivalentInstances.isReplacementInstance(mock1, "doSomething()V"));
    }

    /**
     * Checks if is replacement instance for regular method when value in map.
     */
    @Test
    void isReplacementInstanceForRegularMethodWhenValueInMap() {
        equivalentInstances.replacementMap.put(mock3, mock1);
        assertTrue(equivalentInstances.isReplacementInstance(mock1, "doSomething()V"));
    }

    /**
     * Checks if is replacement instance returns false when not in map.
     */
    @Test
    void isReplacementInstanceReturnsFalseWhenNotInMap() {
        assertFalse(equivalentInstances.isReplacementInstance(mock1, "doSomething()V"));
    }
}
