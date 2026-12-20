package hmmTagger;

import data.DataManager;
import data.Sentence;
import data.Text;
import data.Transitions;
import data.Word;
import hmmTagger.TaggedCorpus.Token;
import pennTagSet.PartOfSpeech;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Learner {
    private final DataManager database;
    private final List<List<Token>> training;
    private Transitions transitions;
    private Map<String, double[]> emissions;
    private double[] unknown;

    public Learner(File trainingFile, DataManager database) {
        this.database = database;
        try {
            training = TaggedCorpus.parse(Files.readString(trainingFile.toPath()));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read training file", e);
        }
        learn();
    }

    public void learn() {
        train(training);
    }

    public void tokenizeText(Text text) {
        List<List<Token>> sentences = TaggedCorpus.parse(text.getContent());
        train(sentences);
        for (List<Token> tokens : sentences) {
            Sentence sentence = new Sentence();
            for (Token token : tokens) {
                Word occurrence = getCopyWord(token.spelling());
                occurrence.setPos(token.tag());
                sentence.addWord(occurrence);
            }
            sentence.addEnd();
            text.addSentence(sentence);
        }
    }

    private void train(List<List<Token>> sentences) {
        Map<String, int[]> frequencies = new HashMap<>();
        int[] totals = new int[PartOfSpeech.total];
        int[][] counts = new int[PartOfSpeech.total][PartOfSpeech.total];
        for (List<Token> sentence : sentences) {
            PartOfSpeech previous = PartOfSpeech.START;
            for (Token token : sentence) {
                String spelling = token.spelling();
                PartOfSpeech tag = token.tag();
                int[] entry = frequencies.get(spelling);
                if (entry == null) {
                    entry = new int[PartOfSpeech.total];
                    frequencies.put(spelling, entry);
                } else if (database != null) {
                    // Retain the original SQL write only for repeat observations.
                    database.addWord(previous, spelling, tag);
                }
                entry[tag.getPOSIndex()]++;
                totals[tag.getPOSIndex()]++;
                counts[tag.getPOSIndex()][previous.getPOSIndex()]++;
                previous = tag;
            }
            counts[PartOfSpeech.END.getPOSIndex()][previous.getPOSIndex()]++;
        }
        emissions = new HashMap<>();
        frequencies.forEach((word, entry) ->
                emissions.put(word, smooth(entry, totals, frequencies.size())));
        unknown = smooth(new int[PartOfSpeech.total], totals, frequencies.size());
        transitions = Transitions.fromCounts(counts);
    }

    private static double[] smooth(int[] frequencies, int[] totals, int vocabularySize) {
        double[] result = new double[PartOfSpeech.total];
        // P(word | tag). Add one per spelling and reserve one count for unknown words.
        for (int tag = 1; tag < PartOfSpeech.END.getPOSIndex(); tag++) {
            result[tag] = (frequencies[tag] + 1.0) / (totals[tag] + 1.0 + vocabularySize);
        }
        return result;
    }

    public Word getCopyWord(String spelling) {
        return new Word(spelling, emissions.getOrDefault(spelling, unknown), transitions);
    }
}
