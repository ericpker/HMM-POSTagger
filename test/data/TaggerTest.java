package data;

import hmmTagger.Tagger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import pennTagSet.PartOfSpeech;

import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pennTagSet.PartOfSpeech.*;

class TaggerTest {
    private final double[][] original = Word.transitionProbability;
    private final Sentence sentence = new Sentence();
    private final Text text = new Text();

    @BeforeEach
    void setUp() {
        Word.transitionProbability = new double[PartOfSpeech.total][PartOfSpeech.total];
        text.addSentence(sentence);
    }

    @AfterEach
    void restoreTransitions() {
        Word.transitionProbability = original;
    }

    private void transition(PartOfSpeech from, PartOfSpeech to, double probability) {
        Word.transitionProbability[to.getPOSIndex()][from.getPOSIndex()] = probability;
    }

    private void token(double noun, double verb) {
        double[] emissions = new double[PartOfSpeech.total];
        emissions[NN.getPOSIndex()] = noun;
        emissions[VB.getPOSIndex()] = verb;
        sentence.addWord(new Word(emissions));
    }

    // All binary observation strings of lengths 1 through 6, including leading zeroes.
    static Stream<String> observations() {
        return IntStream.range(2, 128).mapToObj(i -> Integer.toBinaryString(i).substring(1));
    }

    @ParameterizedTest
    @MethodSource("observations")
    void decodedScoreMatchesExhaustiveSearch(String observations) {
        transition(START, NN, .6);
        transition(START, VB, .4);
        transition(NN, NN, .15);
        transition(NN, VB, .75);
        transition(NN, END, .10);
        transition(VB, NN, .55);
        transition(VB, VB, .15);
        transition(VB, END, .30);
        for (char observation : observations.toCharArray()) {
            if (observation == '0') {
                token(.7, .2);
            } else {
                token(.3, .8);
            }
        }
        sentence.addEnd();

        int length = observations.length();
        double best = 0;
        PartOfSpeech[] path = new PartOfSpeech[length];
        for (int mask = 0; mask < (1 << length); mask++) {
            for (int i = 0; i < length; i++) {
                path[i] = (mask & (1 << i)) == 0 ? NN : VB;
            }
            best = Math.max(best, score(path));
        }

        new Tagger(text);

        for (int i = 0; i < length; i++) {
            path[i] = sentence.words.get(i + 1).getPos();
        }
        // Different paths can tie for the maximum.
        assertEquals(best, score(path), 1e-14);
    }

    private double score(PartOfSpeech[] path) {
        double probability = 1;
        int previous = START.getPOSIndex();
        for (int i = 0; i < path.length; i++) {
            int tag = path[i].getPOSIndex();
            probability *= Word.transitionProbability[tag][previous];
            probability *= sentence.words.get(i + 1).getObservedProbability(tag);
            previous = tag;
        }
        return probability * Word.transitionProbability[END.getPOSIndex()][previous];
    }

    @Test
    void laterEvidenceCanChangeTheFirstTag() {
        transition(START, NN, .6);
        transition(START, VB, .4);
        transition(NN, NN, .7);
        transition(NN, VB, .1);
        transition(VB, NN, .05);
        transition(VB, VB, .75);
        transition(NN, END, .2);
        transition(VB, END, .2);
        token(.4, .4);
        token(.1, .6);
        sentence.addEnd();

        new Tagger(text);

        // NN NN scores .00336, while VB VB scores .0144.
        assertEquals(VB, sentence.words.get(1).getPos());
        assertEquals(VB, sentence.words.get(2).getPos());
        assertEquals(END, sentence.words.get(3).getPos());
    }

    @Test
    void finalTransitionCanDecideASingleWordSentence() {
        transition(START, NN, .6);
        transition(START, VB, .4);
        transition(NN, END, .1);
        transition(VB, END, .9);
        token(.5, .5);
        sentence.addEnd();

        new Tagger(text);

        assertEquals(VB, sentence.words.get(1).getPos());
    }

    @Test
    void rejectsAnUnreachableEnd() {
        transition(START, NN, 1);
        token(1, 0);
        sentence.addEnd();

        assertThrows(IllegalStateException.class, () -> new Tagger(text));
    }

    @Test
    void aLongPathDoesNotUnderflow() {
        transition(START, NN, 1);
        transition(NN, NN, .5);
        transition(NN, END, .5);
        for (int i = 0; i < 200; i++) {
            token(.001, 0);
        }
        sentence.addEnd();

        new Tagger(text);

        assertEquals(NN, sentence.words.get(200).getPos());
    }
}
