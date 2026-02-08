package mailProcessor;

public class emailCleaner {

    // 去除邮件头信息和签名
    public static String cleanEmailContent(String emailContent) {
        // 去除 HTML 标签（如果有的话）
        emailContent = emailContent.replaceAll("<[^>]*>", "");

        // 简单的去除邮件头部信息（根据具体格式调整正则表达式）
        emailContent = emailContent.replaceAll("(?i)From:.*|To:.*|Date:.*|Subject:.*", "");

        // 去除邮件签名（根据邮件签名模式调整）
        emailContent = emailContent.replaceAll("(?i)--.*", "");

        // 去除多余的空格和换行
        emailContent = emailContent.replaceAll("\\s+", " ").trim();

        return emailContent;
    }

    public static void main(String[] args) {
        String rawEmail = "From: someone@example.com\nTo: other@example.com\nDate: 2023-06-16\n\nHello, this is the body of the email.\n\n--\nBest regards,\nJohn Doe";
        String cleanedEmail = cleanEmailContent(rawEmail);
        System.out.println("清洗后的邮件内容：\n" + cleanedEmail);
    }
}
