package data;

import org.junit.jupiter.api.Test;
import pennTagSet.PartOfSpeech;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static pennTagSet.PartOfSpeech.*;

class TransitionProbabilityTest {
    private final int[][] counts = new int[PartOfSpeech.total][PartOfSpeech.total];

    @Test
    void normalizesEachPreviousTagIndependentlyIncludingBoundaries() {
        counts[NN.getPOSIndex()][START.getPOSIndex()] = 2;
        counts[VB.getPOSIndex()][START.getPOSIndex()] = 1;
        counts[VB.getPOSIndex()][NN.getPOSIndex()] = 1;
        counts[END.getPOSIndex()][NN.getPOSIndex()] = 1;
        counts[END.getPOSIndex()][VB.getPOSIndex()] = 2;
        Transitions transitions = Transitions.fromCounts(counts);

        assertEquals(2.0 / 3, transitions.probability(NN.getPOSIndex(), START.getPOSIndex()));
        assertEquals(1.0 / 3, transitions.probability(VB.getPOSIndex(), START.getPOSIndex()));
        assertEquals(0.5, transitions.probability(VB.getPOSIndex(), NN.getPOSIndex()));
        assertEquals(0.5, transitions.probability(END.getPOSIndex(), NN.getPOSIndex()));
        assertEquals(1.0, transitions.probability(END.getPOSIndex(), VB.getPOSIndex()));
        assertEquals(0.0, transitions.probability(NN.getPOSIndex(), VB.getPOSIndex()));
    }

    @Test
    void emptyTrainingProducesOnlyZeroProbabilities() {
        Transitions transitions = Transitions.fromCounts(counts);

        for (int previous = 0; previous < PartOfSpeech.total; previous++) {
            for (int current = 0; current < PartOfSpeech.total; current++) {
                assertEquals(0.0, transitions.probability(current, previous));
            }
        }
    }
}
