package mailProcessor;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TFCalculator {

    // 计算词频
    public static Map<String, Integer> calculateTF(List<String> tokens) {
        Map<String, Integer> tfMap = new HashMap<>();
        for (String token : tokens) {
            tfMap.put(token, tfMap.getOrDefault(token, 0) + 1);
        }
        return tfMap;
    }

    public static void main(String[] args) {
        List<String> tokens = Arrays.asList("hello", "world", "hello", "java", "world");
        Map<String, Integer> tfMap = calculateTF(tokens);
        System.out.println("词频：" + tfMap);
    }
}
