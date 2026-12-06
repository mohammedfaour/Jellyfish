package Model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link QuestionBank} (SRS FR-Q-01, FR-Q-04). */
class QuestionBankTest {

    /** @return {@code perLevel} made-up questions of every level */
    static List<Question> questions(int perLevel) {
        List<Question> list = new ArrayList<>();
        for (QuestionLevel level : QuestionLevel.values()) {
            for (int i = 1; i <= perLevel; i++) {
                list.add(new Question(level + " question " + i,
                        List.of("A" + i, "B" + i, "C" + i, "D" + i), i % 4, level));
            }
        }
        return list;
    }

    @Test
    void bankGroupsTheQuestionsByLevel() {
        QuestionBank bank = new QuestionBank(questions(10), new Random(1));

        assertEquals(30, bank.size());
        for (QuestionLevel level : QuestionLevel.values()) {
            assertEquals(10, bank.getQuestions(level).size());
            for (Question q : bank.getQuestions(level)) {
                assertEquals(level, q.getLevel());
            }
        }
    }

    @Test
    void theMinimumIsTenQuestionsOfEachLevel() {
        assertTrue(new QuestionBank(questions(10), new Random(1)).meetsMinimum());
        assertFalse(new QuestionBank(questions(9), new Random(1)).meetsMinimum());
        assertEquals(30, QuestionBank.MIN_TOTAL);
    }

    @Test
    void pickedQuestionHasTheLevelOfTheSquare() {
        QuestionBank bank = new QuestionBank(questions(10), new Random(1));

        for (int i = 0; i < 100; i++) {
            for (QuestionLevel level : QuestionLevel.values()) {
                assertEquals(level, bank.pick(level).getLevel());
            }
        }
    }

    @Test
    void noQuestionIsRepeatedUntilAllOfItsLevelWereAsked() {
        QuestionBank bank = new QuestionBank(questions(10), new Random(3));

        Set<Question> firstRound = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            firstRound.add(bank.pick(QuestionLevel.HARD));
        }
        assertEquals(10, firstRound.size(), "ten picks give ten different questions");

        Set<Question> secondRound = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            secondRound.add(bank.pick(QuestionLevel.HARD));
        }
        assertEquals(firstRound, secondRound, "then every question comes round again");
    }

    @Test
    void questionsAreChosenAtRandom() {
        Set<Question> firstPicks = new HashSet<>();
        for (long seed = 0; seed < 20; seed++) {
            firstPicks.add(new QuestionBank(questions(10), new Random(seed)).pick(QuestionLevel.EASY));
        }
        assertTrue(firstPicks.size() > 3, "different games start with different questions");
    }

    @Test
    void sameSeedGivesTheSameQuestions() {
        QuestionBank a = new QuestionBank(questions(10), new Random(7));
        QuestionBank b = new QuestionBank(questions(10), new Random(7));
        for (int i = 0; i < 25; i++) {
            assertEquals(a.pick(QuestionLevel.MEDIUM), b.pick(QuestionLevel.MEDIUM));
        }
    }

    @Test
    void everyLevelNeedsAtLeastOneQuestion() {
        List<Question> noHard = new ArrayList<>(questions(10));
        noHard.removeIf(q -> q.getLevel() == QuestionLevel.HARD);

        assertThrows(IllegalArgumentException.class, () -> new QuestionBank(noHard, new Random(1)));
    }

    @Test
    void theSameQuestionCannotBeAddedTwice() {
        List<Question> twice = new ArrayList<>(questions(10));
        twice.add(new Question("easy QUESTION 1", List.of("w", "x", "y", "z"), 0, QuestionLevel.HARD));

        assertThrows(IllegalArgumentException.class, () -> new QuestionBank(twice, new Random(1)));
    }

    @Test
    void invalidInputIsRejected() {
        QuestionBank bank = new QuestionBank(questions(10), new Random(1));
        assertThrows(IllegalArgumentException.class, () -> bank.pick(null));
        assertThrows(IllegalArgumentException.class, () -> bank.getQuestions(null));
        assertThrows(IllegalArgumentException.class, () -> new QuestionBank(null, new Random(1)));
        assertThrows(IllegalArgumentException.class, () -> new QuestionBank(questions(10), null));
        assertThrows(UnsupportedOperationException.class,
                () -> bank.getQuestions(QuestionLevel.EASY).clear());
    }
}
