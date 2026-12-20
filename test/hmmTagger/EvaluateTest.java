package hmmTagger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EvaluateTest {
    private static final Path EXAMPLE = Path.of("test", "fixtures", "evaluation.txt");

    @TempDir
    Path directory;

    @Test
    void heldOutWordsStayOutOfTraining() {
        assertEquals("train=4 test=1 correct=2/2 accuracy=100.00% unseen=1 unreachable=0",
                Evaluate.evaluate(EXAMPLE));
    }

    @Test
    void countsMistaggedTokensAndUnreachableSentencesAsErrors() throws IOException {
        // The only trained path is NN VBZ. The first test sentence disagrees on
        // the second token, and there is no complete path for the last sentence.
        String training = "cat_NN runs_VBZ\n".repeat(4);
        Path input = Files.writeString(directory.resolve("test.txt"),
                training + "wolf_NN runs_NN\ncat_NN");

        assertEquals("train=4 test=2 correct=1/3 accuracy=33.33% unseen=1 unreachable=1",
                Evaluate.evaluate(input));
    }

    @Test
    void requiresSeparateTrainingAndTestSentences() throws IOException {
        Path shortFile = Files.writeString(directory.resolve("short.txt"), "cat_NN\n\n  ");
        assertThrows(IllegalArgumentException.class, () -> Evaluate.evaluate(shortFile));
        assertThrows(IllegalArgumentException.class, () -> Evaluate.main(new String[0]));
    }
}
