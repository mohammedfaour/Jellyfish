package Controller;

import Model.Question;
import Model.QuestionLevel;
import Model.QuestionManager;
import Model.QuestionStorageException;
import Model.StoredQuestion;
import View.QuestionFormDialog;
import View.QuestionManagerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Connects the Question Manager screen to the questions database (FR-UI-06, FR-A-06..11).
 * <p>
 * Every change goes through {@link QuestionManager}, which saves it in {@code questions.db};
 * the next game uses the changed questions without any change to the code (FR-A-11).
 * A refused change is shown in red and changes nothing (FR-A-10).
 */
public class QuestionManagerController {

    private final QuestionManagerView view;
    private final QuestionManager manager;

    /**
     * @param view       the Question Manager screen
     * @param manager    the rules of the Question Manager
     * @param backToMenu what Back to Menu does
     */
    public QuestionManagerController(QuestionManagerView view, QuestionManager manager,
                                     Runnable backToMenu) {
        this.view = view;
        this.manager = manager;
        view.addAddListener(e -> addQuestion());
        view.addEditListener(e -> editQuestion());
        view.addDeleteListener(e -> deleteQuestion());
        view.addMenuListener(e -> backToMenu.run());
    }

    /**
     * Reads the questions again and shows them (FR-A-06).
     *
     * @return true if they could be read
     */
    public boolean refresh() {
        try {
            view.showQuestions(toRows(manager.allQuestions()));
            view.showSummary(summary(manager.countByLevel()));
            return true;
        } catch (QuestionStorageException e) {
            view.showQuestions(List.of());
            view.showSummary(" ");
            view.showMessage(e.getMessage(), true);
            return false;
        }
    }

    private void addQuestion() {
        int[] newId = {-1};
        boolean saved = QuestionFormDialog.open(view, "Add question", null, values -> {
            try {
                newId[0] = manager.add(toQuestion(values)).id();
                return null;
            } catch (IllegalArgumentException | QuestionStorageException e) {
                return toSentence(e.getMessage());
            }
        });
        if (saved) {
            refresh();
            view.selectQuestion(newId[0]);
            view.showMessage("Question " + newId[0] + " was added.", false);
        }
    }

    private void editQuestion() {
        StoredQuestion selected = selectedQuestion();
        if (selected == null) {
            return;
        }
        int id = selected.id();
        boolean saved = QuestionFormDialog.open(view, "Edit question " + id,
                toValues(selected.question()), values -> {
                    try {
                        manager.edit(id, toQuestion(values));
                        return null;
                    } catch (IllegalArgumentException | QuestionStorageException e) {
                        return toSentence(e.getMessage());
                    }
                });
        if (saved) {
            refresh();
            view.selectQuestion(id);
            view.showMessage("Question " + id + " was changed.", false);
        }
    }

    private void deleteQuestion() {
        StoredQuestion selected = selectedQuestion();
        if (selected == null) {
            return;
        }
        int id = selected.id();
        if (!view.confirmDelete(id, selected.question().getText())) {
            return;
        }
        try {
            manager.delete(id);
            refresh();
            view.showMessage("Question " + id + " was deleted.", false);
        } catch (QuestionStorageException e) {
            view.showMessage(e.getMessage(), true);
        }
    }

    /** The selected question as it is saved now, or null (with a message) if there is none. */
    private StoredQuestion selectedQuestion() {
        int id = view.getSelectedId();
        if (id < 0) {
            view.showMessage("Select a question first.", true);
            return null;
        }
        try {
            for (StoredQuestion stored : manager.allQuestions()) {
                if (stored.id() == id) {
                    return stored;
                }
            }
            view.showMessage("Question " + id + " no longer exists.", true);
            refresh();
        } catch (QuestionStorageException e) {
            view.showMessage(e.getMessage(), true);
        }
        return null;
    }

    // ------------------------------------------------------------------ conversions (tested)

    /**
     * The values of the form as a question. The rules of FR-A-10 (text not blank, four
     * different answers that are not blank, one correct answer, a level) are checked by
     * {@link Question}; a duplicate text is rejected later by the database.
     *
     * @throws IllegalArgumentException if a rule is broken; the message says which
     */
    static Question toQuestion(QuestionFormDialog.Values values) {
        if (values.correctIndex() < 0) {
            throw new IllegalArgumentException("choose which answer is correct");
        }
        return new Question(values.text(), values.answers(), values.correctIndex(),
                values.level(), values.explanation());
    }

    /** A saved question as the starting values of the edit form. */
    static QuestionFormDialog.Values toValues(Question question) {
        return new QuestionFormDialog.Values(question.getText(), question.getOptions(),
                question.getCorrectIndex(), question.getLevel(), question.getExplanation());
    }

    /**
     * The rows of the table: id, level, question, correct answer, the four answers, the
     * number (1-4) of the correct answer and the explanation ("" if there is none).
     */
    static List<String[]> toRows(List<StoredQuestion> questions) {
        List<String[]> rows = new ArrayList<>();
        for (StoredQuestion stored : questions) {
            Question question = stored.question();
            List<String> answers = question.getOptions();
            rows.add(new String[] {
                String.valueOf(stored.id()),
                question.getLevel().getDisplayName(),
                question.getText(),
                question.getCorrectAnswer(),
                answers.get(0), answers.get(1), answers.get(2), answers.get(3),
                String.valueOf(question.getCorrectIndex() + 1),
                question.getExplanation()});
        }
        return rows;
    }

    /** For example "Easy 10 · Medium 11 · Hard 10 · Total 31". */
    static String summary(Map<QuestionLevel, Integer> counts) {
        StringBuilder text = new StringBuilder();
        int total = 0;
        for (QuestionLevel level : QuestionLevel.values()) {
            int count = counts.getOrDefault(level, 0);
            total += count;
            text.append(level.getDisplayName()).append(' ').append(count).append("  ·  ");
        }
        return text.append("Total ").append(total).toString();
    }

    /** "question text must not be blank" becomes "Question text must not be blank." */
    static String toSentence(String message) {
        if (message == null || message.isBlank()) {
            return "The question could not be saved.";
        }
        String text = message.strip();
        text = text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
        return text.endsWith(".") ? text : text + ".";
    }
}
