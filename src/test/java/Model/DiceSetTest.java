package Model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link DiceSet}, the dice of one game (SRS FR-G-06). */
class DiceSetTest {

    @Test
    void stepDieIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> new DiceSet(null, new BoostDie()));
    }

    @Test
    void setWithoutMultiplierDieHasOnlyTheStepDie() {
        Dice step = new RegularDie(new Random(1));
        DiceSet dice = new DiceSet(step, null);

        assertSame(step, dice.getStepDie());
        assertFalse(dice.hasMultiplierDie());
        assertTrue(dice.getMultiplierDie().isEmpty());
        assertEquals("Regular", dice.toString());
    }

    @Test
    void setWithMultiplierDieGivesBothDice() {
        Dice step = new RegularDie(new Random(1));
        Dice boost = new BoostDie(new Random(1));
        DiceSet dice = new DiceSet(step, boost);

        assertSame(step, dice.getStepDie());
        assertTrue(dice.hasMultiplierDie());
        assertSame(boost, dice.getMultiplierDie().orElseThrow());
        assertEquals("Regular + Boost", dice.toString());
    }
}
