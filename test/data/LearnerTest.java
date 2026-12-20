package data;

import hmmTagger.Learner;
import hmmTagger.Tagger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pennTagSet.PartOfSpeech;
import tokenize.Tokenize;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pennTagSet.PartOfSpeech.*;

class LearnerTest {
    @TempDir
    Path directory;

    private Learner train(String corpus) throws IOException {
        Path input = Files.createTempFile(directory, "training", ".txt");
        Files.writeString(input, corpus);
        return new Learner(input.toFile(), null);
    }

    private Text tag(Learner model, String content) {
        Text text = new Text();
        text.setContent(content);
        new Tokenize(model::getCopyWord).tokenizeText(text);
        new Tagger(text);
        return text;
    }

    @Test
    void unknownWordsKeepTheirSpellingAndDecodeInAnyPosition() throws IOException {
        Learner model = train("the_DT cat_NN runs_VBZ");
        Text text = tag(model, "  a cat runs.\nthe otter runs.  the cat walks.\nsame same same. ");

        assertEquals(4, text.sentences.size());
        assertEquals("a_DT cat_NN runs_VBZ", text.sentences.get(0).toString().trim());
        assertEquals("the_DT otter_NN runs_VBZ", text.sentences.get(1).toString().trim());
        assertEquals("the_DT cat_NN walks_VBZ", text.sentences.get(2).toString().trim());
        assertEquals("same_DT same_NN same_VBZ", text.sentences.get(3).toString().trim());
        assertThrows(IllegalStateException.class, () -> tag(model, "alone"));
    }

    @Test
    void knownAndUnknownWordsEndingInNaRemainSingleTokens() throws IOException {
        Learner model = train("banana_NN");
        Text text = tag(model, "banana. arena. China. pigonna.");

        assertEquals(4, text.sentences.size());
        assertEquals("banana_NN", text.sentences.get(0).toString().trim());
        assertEquals("arena_NN", text.sentences.get(1).toString().trim());
        assertEquals("China_NN", text.sentences.get(2).toString().trim());
        assertEquals("pigonna_NN", text.sentences.get(3).toString().trim());
    }

    @Test
    void gonnaAndWannaStillSplitAtTheContraction() throws IOException {
        Learner model = train("gon_VBG na_TO\nWan_VB na_TO");
        Text text = tag(model, "gonna. Wanna.");

        assertEquals("gon_VBG na_TO", text.sentences.get(0).toString().trim());
        assertEquals("Wan_VB na_TO", text.sentences.get(1).toString().trim());
    }

    @Test
    void tokenizationStillSplitsKnownContractionsAndSkipsBlankLines() throws IOException {
        Learner model = train("I_PRP 'm_VBP here_RB");
        Text text = tag(model, "  \nI'm here.\n  ");

        assertEquals(1, text.sentences.size());
        assertEquals("I_PRP 'm_VBP here_RB", text.toString().trim());
    }

    @Test
    void unknownSpellingsShareOneBucketWithoutChangingTheVocabulary() throws IOException {
        Learner model = train("cat_NN\ncat_NN\nrun_VB");
        Word first = model.getCopyWord("otter");
        Word second = model.getCopyWord("fox");

        assertEquals(1.0 / 5, first.getObservedProbability(NN.getPOSIndex()));
        assertEquals(1.0 / 4, second.getObservedProbability(VB.getPOSIndex()));
        assertEquals("otter_NN", tag(model, "otter").toString().trim());
        Word cat = model.getCopyWord("cat");
        Word run = model.getCopyWord("run");
        for (int tag = 1; tag < END.getPOSIndex(); tag++) {
            assertEquals(first.getObservedProbability(tag), second.getObservedProbability(tag));
            assertEquals(1.0, cat.getObservedProbability(tag) + run.getObservedProbability(tag)
                    + first.getObservedProbability(tag), 1e-12);
        }
    }

    @Test
    void emissionsNormalizeWordFrequenciesWithinEachTag() throws IOException {
        Learner model = train("bank_NN bank_NN river_NN\nbank_VB run_VB");
        Word bank = model.getCopyWord("bank");
        Word river = model.getCopyWord("river");
        Word run = model.getCopyWord("run");

        // Three spellings and one reserved unknown bucket, with one extra count each.
        assertEquals(3.0 / 7, bank.getObservedProbability(NN.getPOSIndex()));
        assertEquals(2.0 / 7, river.getObservedProbability(NN.getPOSIndex()));
        assertEquals(1.0 / 7, run.getObservedProbability(NN.getPOSIndex()));
        assertEquals(2.0 / 6, bank.getObservedProbability(VB.getPOSIndex()));
        assertEquals(1.0 / 6, river.getObservedProbability(VB.getPOSIndex()));
        assertEquals(2.0 / 6, run.getObservedProbability(VB.getPOSIndex()));
        assertEquals(0.0, bank.getObservedProbability(START.getPOSIndex()));
        assertEquals(0.0, run.getObservedProbability(END.getPOSIndex()));
    }

    @Test
    void retrainingStartsFreshAndKeepsOccurrencesDistinct() throws IOException {
        Learner model = train("cat_NN");
        Word before = model.getCopyWord("cat");
        Text text = new Text();
        text.setContent("  sea_lion_nn\tsea_lion_VB \r\n  ");

        model.tokenizeText(text);

        assertEquals(1, text.sentences.size());
        assertEquals("sea_lion_NN sea_lion_VB", text.toString().trim());
        Word first = text.sentences.get(0).words.get(1);
        assertEquals(1.0, first.getTransitionProbability(VB.getPOSIndex(), NN.getPOSIndex()));
        model.learn();
        assertSingleTag(model.getCopyWord("cat"), NN);
        assertSingleTag(before, NN);
        new Tagger(text);
        assertEquals("sea_lion_NN sea_lion_VB", text.toString().trim());
    }

    @Test
    void rejectsMissingFilesAndMalformedOrReservedTags() {
        assertThrows(UncheckedIOException.class,
                () -> new Learner(directory.resolve("missing").toFile(), null));
        for (String bad : new String[]{"word", "_NN", "word_", "x_XX", "x_START", "x_END", "x_UNK"}) {
            assertThrows(IllegalArgumentException.class, () -> train(bad));
        }
    }

    @Test
    void repeatedWordsCountOncePerTokenAndSmoothOncePerSpelling() throws IOException {
        String a = "bank_NN bank_NN jump_VB";
        String b = "jump_VB jump_NN bank_VB";
        Learner forward = train(a + "\n" + b);
        Learner reverse = train(b + "\n" + a);
        Word bank = forward.getCopyWord("bank");

        assertEquals(1.0 / 3, bank.getTransitionProbability(NN.getPOSIndex(), NN.getPOSIndex()));
        assertEquals(2.0 / 3, bank.getTransitionProbability(VB.getPOSIndex(), NN.getPOSIndex()));
        assertEquals(2.0 / 3, bank.getTransitionProbability(END.getPOSIndex(), VB.getPOSIndex()));
        // Both tags occur three times. Add one to bank's two NN and one VB observations.
        assertEquals(3.0 / 2, bank.getObservedProbability(NN.getPOSIndex())
                / bank.getObservedProbability(VB.getPOSIndex()), 1e-12);
        for (String spelling : new String[]{"bank", "jump"}) {
            Word before = forward.getCopyWord(spelling);
            Word after = reverse.getCopyWord(spelling);
            for (int tag = 0; tag < PartOfSpeech.total; tag++) {
                assertEquals(before.getObservedProbability(tag), after.getObservedProbability(tag));
                for (int previous = 0; previous < PartOfSpeech.total; previous++) {
                    assertEquals(before.getTransitionProbability(tag, previous),
                            after.getTransitionProbability(tag, previous));
                }
            }
        }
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
