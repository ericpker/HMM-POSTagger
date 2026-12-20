package data;

import pennTagSet.PartOfSpeech;

public class Word {
	private String word = "";
	private PartOfSpeech pos = null;
	private Transitions transitions = Transitions.EMPTY;
	private double[] observedProbability;
	private int[] numberPOS;
	private int numberOfWord;
	
	public Word(String word) {
		this.setWord(word);
		this.setPos(PartOfSpeech.NN);
		observedProbability = new double[PartOfSpeech.total];
		for(int i = 0; i<PartOfSpeech.total; i++) {
			observedProbability[i] = 0;
		}
		numberPOS = new int[PartOfSpeech.total];
		for(int i = 0; i<PartOfSpeech.total; i++) {
			numberPOS[i]=0;
		}
		numberOfWord = 0;
	}
	
	public Word() {
		
	}

	public Word(double[] probability) {
		this(probability, Transitions.EMPTY);
	}

	Word(double[] probability, Transitions transitions) {
		observedProbability = probability;
		this.transitions = transitions;
	}

	public void addInstance(PartOfSpeech currentPOS) {
		int currentPOSIndex = currentPOS.getPOSIndex();
		numberOfWord++;
		numberPOS[currentPOSIndex]++;
		observedProbability[currentPOSIndex] = (double)numberPOS[currentPOSIndex]/numberOfWord;
	}

	public void smoothWords() {
		numberOfWord+=PartOfSpeech.total;
		for(int i=0;i<PartOfSpeech.total;i++) {
			numberPOS[i]++;
			observedProbability[i] = (double)numberPOS[i]/numberOfWord;
		}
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
		return copy(transitions);
	}

	public Word copy(Transitions transitions) {
		Word copy = new Word(observedProbability.clone(), transitions);
		copy.setWord(word);
		return copy;
	}
}
