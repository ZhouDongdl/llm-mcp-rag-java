import org.example.ChatOpenAI;
import org.example.ChatResult;

public class ChatTest {
    public static void main(String[] args) {
        ChatOpenAI llm = new ChatOpenAI("openai/gpt-4o-mini", null, null, null);
        ChatResult result = llm.chat("你好");
        System.out.println(result.getContent());
        System.out.println(result.getToolCalls());
    }
}
