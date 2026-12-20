package data;

import pennTagSet.PartOfSpeech;

public class Word {
	private String word;
	private PartOfSpeech pos;
	private final Transitions transitions;
	private final double[] observedProbability;

	public Word(String word) {
		this(word, new double[PartOfSpeech.total], Transitions.EMPTY);
		pos = PartOfSpeech.NN;
	}

	public Word() {
		this(new double[PartOfSpeech.total]);
	}

	public Word(double[] probability) {
		this("", probability, Transitions.EMPTY);
	}

	public Word(String word, double[] probability, Transitions transitions) {
		this.word = word;
		this.observedProbability = probability.clone();
		this.transitions = transitions;
	}

	public String getWord() {
		return word;
	}

	public void setWord(String word) {
		this.word = word;
	}

	public PartOfSpeech getPos() {
		return pos;
	}

	public void setPos(PartOfSpeech pos) {
		this.pos = pos;
	}

	@Override
	public String toString() {
		return word + "_" + pos;
	}

	public double getTransitionProbability(int current, int previous) {
		return transitions.probability(current, previous);
	}

	public double getObservedProbability(int n) {
		return observedProbability[n];
	}

	public Word copy() {
		Word copy = new Word(word, observedProbability, transitions);
		copy.setPos(pos);
		return copy;
	}
}
