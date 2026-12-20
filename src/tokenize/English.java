package tokenize;

public class English {
	
	public static final String puctuation = "`\\!@#\\$%\\^\\&\\*\\(\\)+\\={\\[}\\]|:;\"<,>\\.\\?/";
	// Split "gon na" and "wan na" only when they are whole contractions.
	public static final String contraction = "'m|'s|n't|(?<=\\b(?:[Gg]on|[Ww]an))na\\b";
}
