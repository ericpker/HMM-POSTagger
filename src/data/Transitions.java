package data;

import pennTagSet.PartOfSpeech;

/** The transition table shared by tokens from one training run. */
public final class Transitions {
    static final Transitions EMPTY = new Transitions(new double[PartOfSpeech.total][PartOfSpeech.total]);
    private final double[][] probabilities;

    Transitions(double[][] probabilities) {
        this.probabilities = probabilities;
    }

    public static Transitions fromCounts(int[][] counts) {
        double[][] probabilities = new double[PartOfSpeech.total][PartOfSpeech.total];
        // Each column holds the possible successors of one previous tag.
        for (int previous = 0; previous < PartOfSpeech.total; previous++) {
            long outgoing = 0;
            for (int current = 0; current < PartOfSpeech.total; current++) {
                outgoing += counts[current][previous];
            }
            if (outgoing > 0) {
                for (int current = 0; current < PartOfSpeech.total; current++) {
                    probabilities[current][previous] = (double) counts[current][previous] / outgoing;
                }
            }
        }
        return new Transitions(probabilities);
    }

    public double probability(int current, int previous) {
        return probabilities[current][previous];
    }
}
