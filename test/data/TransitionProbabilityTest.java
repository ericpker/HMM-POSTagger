package data;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pennTagSet.PartOfSpeech;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static pennTagSet.PartOfSpeech.*;

class TransitionProbabilityTest {
    private final int[][] originalCounts = Word.transitionCount;
    private final double[][] originalProbabilities = Word.transitionProbability;
    private final Word word = new Word("bank");

    @BeforeEach
    void isolateTransitions() {
        Word.transitionCount = new int[PartOfSpeech.total][PartOfSpeech.total];
        Word.transitionProbability = new double[PartOfSpeech.total][PartOfSpeech.total];
    }

    @AfterEach
    void restoreTransitions() {
        Word.transitionCount = originalCounts;
        Word.transitionProbability = originalProbabilities;
    }

    @Test
    void normalizesEachPreviousTagIndependentlyIncludingBoundaries() {
        word.addInstance(NN, START);
        word.addInstance(NN, START);
        word.addInstance(VB, START);
        word.addInstance(VB, NN);
        word.addInstance(END, NN);
        word.addInstance(END, VB);
        word.addInstance(END, VB);
        Word.calculateProbabilities();

        assertEquals(2.0 / 3, probability(NN, START));
        assertEquals(1.0 / 3, probability(VB, START));
        assertEquals(0.5, probability(VB, NN));
        assertEquals(0.5, probability(END, NN));
        assertEquals(1.0, probability(END, VB));
        assertEquals(0.0, probability(NN, VB));
    }

    @Test
    void emptyTrainingProducesOnlyZeroProbabilities() {
        Word.calculateProbabilities();

        for (double[] row : Word.transitionProbability) {
            for (double value : row) {
                assertEquals(0.0, value);
            }
        }
    }

    private double probability(PartOfSpeech current, PartOfSpeech previous) {
        return word.getTransitionProbability(current.getPOSIndex(), previous.getPOSIndex());
    }
}
