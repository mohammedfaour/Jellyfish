package Model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for the range checks in {@link UniformDie}, the base of every die.
 * Boundary values: the smallest allowed minimum is 1, and the maximum may equal the
 * minimum but not be below it.
 */
class UniformDieTest {

    /** The smallest possible subclass, so the base class can be tested on its own. */
    private static final class TestDie extends UniformDie {
        TestDie(int minValue, int maxValue, Random random) {
            super(minValue, maxValue, random);
        }

        @Override
        public String getName() {
            return "Test";
        }
    }

    @Test
    void minimumBelowOneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TestDie(0, 6, new Random(1)));
    }

    @Test
    void maximumBelowMinimumIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TestDie(4, 3, new Random(1)));
    }

    @Test
    void dieWithOneValueAlwaysRollsThatValue() {
        TestDie die = new TestDie(5, 5, new Random(1));
        for (int i = 0; i < 100; i++) {
            assertEquals(5, die.roll());
        }
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TestDie(1, 6, null));
    }

    @Test
    void describesItselfByNameAndRange() {
        assertEquals("Test die (1-3)", new TestDie(1, 3, new Random(1)).toString());
    }
}
