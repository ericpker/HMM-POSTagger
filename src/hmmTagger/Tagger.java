package hmmTagger;

import pennTagSet.PartOfSpeech;
import data.Sentence;
import data.Text;
import data.Word;

public class Tagger {
	
    static final class NoPathException extends IllegalStateException {
        private static final long serialVersionUID = 1L;

        NoPathException() {
            super("No tag sequence reaches END");
        }
    }

    public Tagger(Text text) {
        for (Sentence sentence : text.sentences) {
            decode(sentence);
        }
    }

    private void decode(Sentence sentence) {
        int start = PartOfSpeech.START.getPOSIndex();
        int end = PartOfSpeech.END.getPOSIndex();
        int last = sentence.words.size() - 2; // Exclude the END marker.
        if (last == 0) {
            return;
        }

        int[][] backpointer = new int[last + 1][end];
        double[] previous = new double[end];
        // Boundary markers carry no model. All lexical tokens share the same table.
        Word first = sentence.words.get(1);
        for (int tag = 1; tag < end; tag++) {
            previous[tag] = Math.log(first.getTransitionProbability(tag, start))
                    + Math.log(first.getObservedProbability(tag));
        }

        for (int t = 2; t <= last; t++) {
            Word word = sentence.words.get(t);
            double[] current = new double[end];
            for (int tag = 1; tag < end; tag++) {
                double best = Double.NEGATIVE_INFINITY;
                for (int from = 1; from < end; from++) {
                    double score = previous[from]
                            + Math.log(first.getTransitionProbability(tag, from));
                    if (score > best) {
                        best = score;
                        backpointer[t][tag] = from;
                    }
                }
                current[tag] = best + Math.log(word.getObservedProbability(tag));
            }
            previous = current;
        }

        double best = Double.NEGATIVE_INFINITY;
        int winner = -1;
        for (int tag = 1; tag < end; tag++) {
            double score = previous[tag] + Math.log(first.getTransitionProbability(end, tag));
            if (score > best) {
                best = score;
                winner = tag;
            }
        }
        if (winner == -1) {
            throw new NoPathException();
        }

        for (int t = last; t >= 1; t--) {
            sentence.words.get(t).setPos(getPOS(winner));
            winner = backpointer[t][winner];
        }
    }

	public PartOfSpeech getPOS(int index) {
		switch (index) {
		case 0: return PartOfSpeech.START; //Start State
		case 1: return PartOfSpeech.CC; // Coordinating conjunction
		case 2: return PartOfSpeech.CD; // Cardinal number
		case 3: return PartOfSpeech.DT; // Determiner
		case 4: return PartOfSpeech.EX; // Existential there
		case 5: return PartOfSpeech.FW; // Foreign word
		case 6: return PartOfSpeech.IN; // Preposition or subordinating conjunction
		case 7: return PartOfSpeech.JJ; // Adjective
		case 8: return PartOfSpeech.JJR; // Adjective, comparative
		case 9: return PartOfSpeech.JJS; // Adjective, superlative
		case 10: return PartOfSpeech.LS; // List item marker
		case 11: return PartOfSpeech.MD; // Modal
		case 12: return PartOfSpeech.NN; // Noun, singular or mass
		case 13: return PartOfSpeech.NNS; // Noun, plural
		case 14: return PartOfSpeech.NNP; // Proper noun, singular
		case 15: return PartOfSpeech.NNPS; // Proper noun, plural
		case 16: return PartOfSpeech.PDT; // Predeterminer
		case 17: return PartOfSpeech.POS; // Possessive ending
		case 18: return PartOfSpeech.PRP; // Personal pronoun
		case 19: return PartOfSpeech.PRP$; // Possessive pronoun
		case 20: return PartOfSpeech.RB; // Adverb
		case 21: return PartOfSpeech.RBR; // Adverb, comparative
		case 22: return PartOfSpeech.RBS; // Adverb, superlative
		case 23: return PartOfSpeech.RP; // Particle
		case 24: return PartOfSpeech.SYM; // Symbol
		case 25: return PartOfSpeech.TO; // to
		case 26: return PartOfSpeech.UH; // Interjection
		case 27: return PartOfSpeech.VB; // Verb, base form
		case 28: return PartOfSpeech.VBD; // Verb, past tense
		case 29: return PartOfSpeech.VBG; // Verb, gerund or present participle
		case 30: return PartOfSpeech.VBN; // Verb, past participle
		case 31: return PartOfSpeech.VBP; // Verb, non-3rd person singular present
		case 32: return PartOfSpeech.VBZ; // Verb, 3rd person singular present
		case 33: return PartOfSpeech.WDT; // Wh-determiner
		case 34: return PartOfSpeech.WP; // Wh-pronoun
		case 35: return PartOfSpeech.WP$; // Possessive wh-pronoun
		case 36: return PartOfSpeech.WRB; // Wh-adverb
		case 37: return PartOfSpeech.END; //ending position for viterbi
		default: return PartOfSpeech.UNK; // Unknown word or unable to determine a tag
		}
	}

	public void tag() {
		
	}

}
