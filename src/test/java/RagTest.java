import org.example.Agent;
import org.example.EmbeddingRetriever;
import org.example.MCPClient;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

public class RagTest {
    public static void main(String[] args) throws Exception {
        String currentDir = System.getProperty("user.dir");
        MCPClient fecthMcp = new MCPClient("fetch", "uvx", new String[]{"mcp-server-fetch"}, null);;
        MCPClient fileMcp = new MCPClient("file", "C:\\Program Files\\nodejs\\npx.cmd", new String[]{
                "-y",
                "@modelcontextprotocol/server-filesystem",
                currentDir
        }, null );
        String prompt = "根据bert的信息。创作一个他的故事，翻译成中文保存在" + currentDir + "\\bert.md中";
        String context = retrieveContext(prompt);

        Agent agent = new Agent("openai/gpt-4o-mini", new MCPClient[]{fecthMcp, fileMcp}, null, context);
        agent.init();
        String res = agent.invoke(prompt);
        System.out.println(res);
        System.exit(0);
    }

    private static String retrieveContext(String prompt) throws Exception {
        EmbeddingRetriever embeddingRetriever = new EmbeddingRetriever("BAAI/bge-m3");
        String dir = System.getProperty("user.dir") + "\\knowledge";

        File knowledgeDir = new File(dir);

        // 检查目录是否存在
        if (!knowledgeDir.exists() || !knowledgeDir.isDirectory()) {
            System.err.println("Knowledge directory not found: " + dir);
            return "";
        }

        for (File file : knowledgeDir.listFiles()) {
            if (file.isFile()) {
                try {
                    // 读取文件内容
                    String content = readFileContent(file);

                    // 创建RAG知识库
                    embeddingRetriever.embedDocument(content);

                    System.out.println("Processed: " + file.getName());
                } catch (Exception e) {
                    System.err.println("Error processing file: " + file.getName());
                    e.printStackTrace();
                }
            }
        }

        int k = 5;
        return String.join("\n", embeddingRetriever.retrieve(prompt, k));
    }

    // 读取文件内容的辅助方法
    private static String readFileContent(File file) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }
}
