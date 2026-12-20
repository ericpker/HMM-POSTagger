package hmmTagger;

import pennTagSet.PartOfSpeech;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The legacy word_TAG format uses newlines or periods as sentence separators. */
final class TaggedCorpus {
    record Token(String spelling, PartOfSpeech tag) {}

    static List<List<Token>> read(Path file) {
        try {
            return parse(Files.readString(file));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read tagged text", e);
        }
    }

    static List<List<Token>> parse(String content) {
        List<List<Token>> sentences = new ArrayList<>();
        for (String line : content.split("[.\\r\\n]+")) {
            if (line.isBlank()) {
                continue;
            }
            List<Token> sentence = new ArrayList<>();
            for (String token : line.strip().split("\\s+")) {
                int separator = token.lastIndexOf('_');
                if (separator <= 0) {
                    throw new IllegalArgumentException("Expected word_TAG");
                }
                PartOfSpeech tag;
                try {
                    tag = PartOfSpeech.valueOf(token.substring(separator + 1).toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException("Expected a Penn tag");
                }
                if (tag == PartOfSpeech.START || tag == PartOfSpeech.END || tag == PartOfSpeech.UNK) {
                    throw new IllegalArgumentException("Expected a Penn tag");
                }
                sentence.add(new Token(token.substring(0, separator), tag));
            }
            sentences.add(sentence);
        }
        return sentences;
    }
}
