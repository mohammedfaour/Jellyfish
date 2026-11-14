package Model;

import java.util.ArrayDeque;
import java.util.Deque;

/** Test die that returns preset values in order, so a test can play an exact turn sequence. */
final class ScriptedDie implements Dice {

    private final Deque<Integer> values = new ArrayDeque<>();
    private int lastValue;

    ScriptedDie(int... rolls) {
        for (int roll : rolls) {
            values.add(roll);
        }
    }

    @Override
    public int roll() {
        if (values.isEmpty()) {
            throw new IllegalStateException("no more scripted rolls");
        }
        lastValue = values.poll();
        return lastValue;
    }

    @Override
    public int getMinValue() {
        return 1;
    }

    @Override
    public int getMaxValue() {
        return 6;
    }

    @Override
    public int getLastValue() {
        return lastValue;
    }

    @Override
    public String getName() {
        return "Scripted";
    }
}
