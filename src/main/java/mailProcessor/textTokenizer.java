package mailProcessor;

import java.util.ArrayList;
import java.util.List;

public class textTokenizer {

    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        
        // 将文本转换为小写并用空格分割成词汇
        String[] words = text.toLowerCase().split("\\s+");
        
        // 正则表达式，匹配单词，只保留字母和字母组合，去除标点符号、数字等
        String regex = "[a-zA-Z]+";

        for (String word : words) {
            // 如果该单词符合正则（即只包含字母），则添加到 tokens 中
            if (word.matches(regex)) {
                tokens.add(word);
            }
        }

        return tokens;
    }
}
