package tokenize;

import data.DataManager;
import data.Sentence;
import data.Text;
import data.Word;

import java.util.function.Function;
import java.util.regex.Pattern;

public class Tokenize {
    private static final Pattern PUNCTUATION = Pattern.compile("([" + English.puctuation + "] *)");
    private static final Pattern CONTRACTION = Pattern.compile("(" + English.contraction + ")");
    private final Function<String, Word> lookup;

    public Tokenize(DataManager dataManager) {
        this(dataManager::queryWord);
    }

    public Tokenize(Function<String, Word> lookup) {
        this.lookup = lookup;
    }

    public void tokenizeText(Text text) {
        String content = PUNCTUATION.matcher(text.getContent()).replaceAll(" $1 ");
        content = CONTRACTION.matcher(content).replaceAll(" $1");
        content = content.replaceAll(" +", " ").replace(". ", ".");
        text.setContent(content);

        for (String line : content.split("[.\\r\\n]+")) {
            if (line.isBlank()) {
                continue;
            }
            Sentence sentence = new Sentence();
            for (String spelling : line.strip().split("\\s+")) {
                sentence.addWord(lookup.apply(spelling));
            }
            sentence.addEnd();
            text.addSentence(sentence);
        }
    }
}
