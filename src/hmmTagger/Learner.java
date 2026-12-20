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
    private Map<String, Word> words;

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
        Map<String, Word> entries = new HashMap<>();
        int[][] counts = new int[PartOfSpeech.total][PartOfSpeech.total];
        for (List<Token> sentence : sentences) {
            PartOfSpeech previous = PartOfSpeech.START;
            for (Token token : sentence) {
                String spelling = token.spelling();
                PartOfSpeech tag = token.tag();
                Word entry = entries.get(spelling);
                if (entry == null) {
                    entry = new Word(spelling);
                    entries.put(spelling, entry);
                } else if (database != null) {
                    // Retain the original SQL write only for repeat observations.
                    database.addWord(previous, spelling, tag);
                }
                entry.addInstance(tag);
                counts[tag.getPOSIndex()][previous.getPOSIndex()]++;
                previous = tag;
            }
            counts[PartOfSpeech.END.getPOSIndex()][previous.getPOSIndex()]++;
        }
        for (Word entry : entries.values()) {
            entry.smoothWords();
        }
        words = entries;
        transitions = Transitions.fromCounts(counts);
    }

    public Word getCopyWord(String spelling) {
        Word entry = words.get(spelling);
        return entry == null ? null : entry.copy(transitions);
    }
}
