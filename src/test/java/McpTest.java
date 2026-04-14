import io.modelcontextprotocol.spec.McpSchema;
import org.example.MCPClient;

import java.util.List;

public class McpTest {
    public static void main(String[] args) throws InterruptedException {
//        MCPClient fetch = new MCPClient("fetch", "uvx", new String[]{"mcp-server-fetch"}, null);
//        fetch.init();
//        List<McpSchema.Tool> tools = fetch.getTools();
//        System.out.println(tools);
        // TODO 无法正常关闭Java程序
//        fetch.close();

        String currentDir = System.getProperty("user.dir").replace("\\", "/");
        MCPClient fileMcp = new MCPClient("file", "C:\\Program Files\\nodejs\\npx.cmd", new String[]{
                "-y",
                "@modelcontextprotocol/server-filesystem",
                currentDir
        }, null);
        try {
            fileMcp.init();
            List<McpSchema.Tool> tools = fileMcp.getTools();
            System.out.println(tools);
            Thread.sleep(500);
        } finally {
            fileMcp.close();
        }
        System.exit(0);
    }
}
