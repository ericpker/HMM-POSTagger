package hmmTagger;

import data.Sentence;
import data.Text;
import hmmTagger.TaggedCorpus.Token;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Score pretokenized sentences in file order, without running the database application. */
public final class Evaluate {
    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: hmmTagger.Evaluate <tagged-text-file>");
        }
        System.out.println(evaluate(Path.of(args[0])));
    }

    static String evaluate(Path file) {
        List<List<Token>> sentences = TaggedCorpus.read(file);
        if (sentences.size() < 2) {
            throw new IllegalArgumentException("Need at least two tagged sentences");
        }
        int split = (int) (sentences.size() * 4L / 5);
        Learner model = new Learner(sentences.subList(0, split), null);
        int correct = 0;
        int total = 0;
        int unseen = 0;
        int unreachable = 0;

        for (List<Token> gold : sentences.subList(split, sentences.size())) {
            Sentence sentence = new Sentence();
            for (Token token : gold) {
                if (!model.knows(token.spelling())) {
                    unseen++;
                }
                sentence.addWord(model.getCopyWord(token.spelling()));
            }
            sentence.addEnd();
            Text input = new Text();
            input.addSentence(sentence);
            total += gold.size();
            try {
                new Tagger(input);
            } catch (Tagger.NoPathException e) {
                // Keep all tokens from this sentence in the denominator.
                unreachable++;
                continue;
            }
            for (int i = 0; i < gold.size(); i++) {
                if (sentence.words.get(i + 1).getPos() == gold.get(i).tag()) {
                    correct++;
                }
            }
        }
        return String.format(Locale.ROOT,
                "train=%d test=%d correct=%d/%d accuracy=%.2f%% unseen=%d unreachable=%d",
                split, sentences.size() - split, correct, total, 100.0 * correct / total, unseen, unreachable);
    }
}
