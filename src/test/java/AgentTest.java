import org.example.Agent;
import org.example.MCPClient;

public class AgentTest {


    public static void main(String[] args) {
        String currentDir = System.getProperty("user.dir");
        MCPClient fecthMcp = new MCPClient("fetch", "uvx", new String[]{"mcp-server-fetch"}, null);;
        MCPClient fileMcp = new MCPClient("file", "C:\\Program Files\\nodejs\\npx.cmd", new String[]{
                "-y",
                "@modelcontextprotocol/server-filesystem",
                currentDir
        }, null );

        Agent agent = new Agent("openai/gpt-4o-mini", new MCPClient[]{fecthMcp, fileMcp}, null, null);
        agent.init();
        String res = agent.invoke("爬取黑客新闻的首页，总结并且保存到" + currentDir + "的news.md文件中，用中文，并将原始链接一并整理好");
        System.out.println(res);
        System.exit(0);
    }

}
