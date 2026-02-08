package mailProcessor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class stopWords {
	// 预定义的停用词列表
	private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList("we", "her", "he", "his", "our", "your",
			"Content-Transfer-Encoding:", "X-cc:", "x", "X-", ">", "-", "not", "am", "going", "a", "I", "i", "the",
			"of", "to", "in", "at", "can", "is", "and", "for", "on", "this", "will", "have", "are", "documents",
			"please", "if", "or", "from", "pm", "enron", "me", "but", "been", "was", "any", "my", "all", "here",
			"about", "new", "has", "do", "an", "they", "need", "may", "no", "get", "next", "very", "these", "like",
			"what", "how", "other", "hi", "which", "up", "had", "so", "she", "her", "when", "one", "last", "us",
			"still", "use", "just", "him", "good", "them", "go", "were", "now", "it", "that", "you", "with", "as", "be",
			"by", "e", "d", "j", "c", "each", "two", "only", "b", "a", "b", "c", "d", "e", "f", "j", "h", "i", "j", "k",
			"l", "m", "n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z", "why", "while", "the", "which",
			"who", "whom", "whose", "this", "these", "that", "those", "there", "where", "when", "how", "how's",
			"what's", "do", "does", "did", "doing", "done", "had", "has", "have", "having", "more", "most", "least",
			"many", "few", "less", "own", "some", "such", "no", "nor", "not", "only", "own", "same", "so", "than",
			"too", "very", "just", "don’t", "should", "now", "then", "than", "too", "here", "yet", "all", "any", "both",
			"each", "few", "more", "most", "several", "some", "such", "no", "nor", "not", "only", "own", "same", "so",
			"than", "too", "very", "just", "don’t", "should", "will", "shall", "each", "every", "either", "neither",
			"everybody", "everyone", "anybody", "anyone", "nothing", "nobody", "noone", "someone", "somebody", "all",
			"alone", "all", "always", "any", "back", "before", "being", "between", "both", "but", "by", "can", "cannot",
			"could", "couldn't", "else", "elsewhere", "enough", "even", "ever", "every", "few", "for", "from",
			"further", "here", "hers", "herself", "how", "how's", "however", "i", "i'm", "i've", "i'd", "i'll", "i'm",
			"if", "it", "it's", "it's", "just", "let's", "like", "me", "mine", "more", "my", "myself", "no", "nor",
			"not", "of", "on", "only", "or", "other", "ought", "our", "ours", "ourselves", "out", "over", "own", "same",
			"should", "should've", "that", "that's", "the", "theirs", "their", "themselves", "then", "there", "there's",
			"there's", "they", "they've", "they'll", "they'd", "they're", "they've", "this", "this's", "those", "too",
			"under", "until", "very", "was", "wasn't", "we", "we've", "we'll", "we'd", "we're", "we've", "we've",
			"when", "when's", "where", "where's", "while", "who", "who's", "whoever", "whom", "whom's", "whose", "why",
			"why's", "why", "why's", "you", "you've", "you'll", "you'd", "you're", "you've", "your", "yours",
			"yourself", "yourselves", "yours", "yourself", "yourself's", "up", "upon", "us", "was", "wasn't", "we",
			"we've", "when", "when's", "where", "where's", "who", "who's", "whom", "whom's", "why", "why's", "how",
			"how's", "with", "without", "within", "won't", "would", "wouldn't", "you", "you're", "your", "you've",
			"you'll", "you'd", "yourself", "yourselves", "yes", "no", "here", "all", "only", "more", "next", "part",
			"before", "always", "later", "again", "after", "before", "during", "while", "until", "since", "as",
			"because", "although", "however", "therefore", "thus", "although", "if", "either", "neither", "its", "said",
			"know"));

	// 去除停用词
	public static List<String> removeStopWords(List<String> tokens) {
		List<String> filteredTokens = new ArrayList<>();
		for (String token : tokens) {
			if (token.length() < 20)
				if (!STOP_WORDS.contains(token)) {
					filteredTokens.add(token);
				}

		}
		return filteredTokens;
	}

	public static void main(String[] args) {
		// 测试停用词移除
		List<String> tokens = Arrays.asList("I", "am", "going", "to", "the", "store","aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
		List<String> filteredTokens = removeStopWords(tokens);
		System.out.println("过滤后的词汇：" + filteredTokens);
	}
}
