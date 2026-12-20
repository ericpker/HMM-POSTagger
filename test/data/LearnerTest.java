package data;

import hmmTagger.Learner;
import hmmTagger.Tagger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pennTagSet.PartOfSpeech;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static pennTagSet.PartOfSpeech.*;

class LearnerTest {
    @TempDir
    Path directory;

    private Learner train(String corpus) throws IOException {
        Path input = Files.createTempFile(directory, "training", ".txt");
        Files.writeString(input, corpus);
        return new Learner(input.toFile(), null);
    }

    @Test
    void trainingAnotherModelPreservesTheFirstModelAndEarlierCopies() throws IOException {
        assertIndependent("cat", NN, "run", VB);
        assertIndependent("run", VB, "cat", NN);
    }

    private void assertIndependent(String firstWord, PartOfSpeech firstTag,
                                   String secondWord, PartOfSpeech secondTag) throws IOException {
        Learner first = train(firstWord + "_" + firstTag);
        Word earlier = first.getCopyWord(firstWord);
        Learner second = train(secondWord + "_" + secondTag);

        assertSingleTag(second.getCopyWord(secondWord), secondTag);
        assertSingleTag(first.getCopyWord(firstWord), firstTag);
        assertSingleTag(earlier, firstTag);
        assertSingleTag(earlier.copy(), firstTag);
    }

    private void assertSingleTag(Word word, PartOfSpeech tag) {
        assertEquals(1.0, word.getTransitionProbability(tag.getPOSIndex(), START.getPOSIndex()));
        assertEquals(1.0, word.getTransitionProbability(END.getPOSIndex(), tag.getPOSIndex()));
        Sentence sentence = new Sentence();
        sentence.addWord(word);
        sentence.addEnd();
        Text text = new Text();
        text.addSentence(sentence);

        new Tagger(text);

        assertEquals(tag, word.getPos());
    }
}
