package mailProcessor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class keywordExtractor {
    
    public static List<String> extractKeywords(Map<String, Integer> tfMap, int topN) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(tfMap.entrySet());
        entries.sort((entry1, entry2) -> entry2.getValue().compareTo(entry1.getValue()));

        List<String> topKeywords = new ArrayList<>();
        for (int i = 0; i < topN && i < entries.size(); i++) {
            topKeywords.add(entries.get(i).getKey());
        }

        return topKeywords;
    }

    public static void main(String[] args) {
        // 假设已经从邮件中提取了词汇并计算了词频
        List<String> emailTokens = Arrays.asList("hello", "world", "hello", "java", "world");
        Map<String, Integer> tfMap = TFCalculator.calculateTF(emailTokens);

        // 提取前 3 个关键词
        List<String> topKeywords = extractKeywords(tfMap, 3);

        System.out.println("Top 3 Keywords: " + topKeywords);
    }
}
