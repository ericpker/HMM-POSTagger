package data;

import org.junit.jupiter.api.Test;
import pennTagSet.PartOfSpeech;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SentenceTest {
    @Test
    void formattedSentenceOmitsBoundaryMarkers() {
        Sentence sentence = new Sentence();
        Word word = new Word("bank");
        word.setPos(PartOfSpeech.VB);
        sentence.addWord(word);
        sentence.addEnd();

        assertEquals("bank_VB", sentence.toString().trim());
    }
}
