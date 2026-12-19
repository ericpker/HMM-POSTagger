package data;

import pennTagSet.PartOfSpeech;

public class Word {
	private String word = "";
	private PartOfSpeech pos = null;
	static double[][] transitionProbability = new double[PartOfSpeech.total][PartOfSpeech.total];
	static int[][] transitionCount = new int[PartOfSpeech.total][PartOfSpeech.total];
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
		observedProbability = probability;
	}

	public void addInstance(PartOfSpeech currentPOS,PartOfSpeech previousPOS) {
		System.out.println("Word transitioning from " + previousPOS + " to " + currentPOS);
		int currentPOSIndex = currentPOS.getPOSIndex();
		int previousPOSIndex = previousPOS.getPOSIndex();
		numberOfWord++;
		numberPOS[currentPOSIndex]++;
		observedProbability[currentPOSIndex] = (double)numberPOS[currentPOSIndex]/numberOfWord;

		transitionCount[currentPOSIndex][previousPOSIndex]++;
	}
	
	public static void calculateProbabilities() {
		// Each column holds the possible successors of one previous tag.
		for (int previous = 0; previous < PartOfSpeech.total; previous++) {
			long outgoing = 0;
			for (int current = 0; current < PartOfSpeech.total; current++) {
				outgoing += transitionCount[current][previous];
			}
			for (int current = 0; current < PartOfSpeech.total; current++) {
				transitionProbability[current][previous] = outgoing == 0
						? 0.0 : (double) transitionCount[current][previous] / outgoing;
			}
		}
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
		return transitionProbability[current][previous];
	}

	public double getObservedProbability(int n) {
		return observedProbability[n];
	}

	public Word copy() {
		Word copy = new Word(this.observedProbability);
		copy.setWord(this.word);
//		for(int i=0;i<PartOfSpeech.total;i++)
//			System.out.println(copy.observedProbability[i]);
		return copy;
	}
}
