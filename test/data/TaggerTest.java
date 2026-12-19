package data;

import hmmTagger.Tagger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pennTagSet.PartOfSpeech;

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
