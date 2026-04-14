package org.example;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.jetbrains.annotations.Nullable;
import com.openai.models.chat.completions.ChatCompletionChunk.Choice.Delta.ToolCall;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MCPClient {
    private McpSyncClient mcp;
    private StdioClientTransport transport;
    private List<Tool> tools;
    private String command;
    private List<String> args;
    private String name;
    private String version;


    public MCPClient(String name, String command, String[] arguments, @Nullable String version) {
        this.command = command;
        this.args = new ArrayList<>();
        for (String arg : arguments) {
            this.args.add(arg);
        }
        this.name = name;
        this.version = version == null ? "1.0.0" : version;
    }

    private void connectToServer() {
        try {
            // 创建 ServerParameters
            ServerParameters params = ServerParameters.builder(command)
                    .args(args)
                    .build();

            // 创建 JsonMapper（使用默认的）
            McpJsonMapper jsonMapper = McpJsonMapper.createDefault();

            // 创建 transport
            this.transport = new StdioClientTransport(params, jsonMapper);

            // 创建 MCP 客户端
            // 创建 MCP 客户端
            this.mcp = McpClient.sync(this.transport)
                    .clientInfo(new McpSchema.Implementation(this.name, this.version))
                    .build();
            // 获取工具列表
            this.tools = this.mcp.listTools().tools();
            System.out.println("Found " + tools.size() + " tools");

        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize MCP client", e);
        }
    }

    public void init() {
        this.connectToServer();
    }

    public void close() {
        try {
            if (this.mcp != null) {
                this.mcp.closeGracefully();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            if (this.transport != null) {
                this.transport.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<Tool> getTools() {
        return this.tools;
    }

    public McpSchema.CallToolResult callTool(ToolCall toolCall) {

        String name = toolCall.function().get().name().get();

        String s = toolCall.function().get().arguments().get();

        Map<String, Object> paramsMap = JSON.parseObject(s,
                new TypeReference<Map<String, Object>>() {});
        // 创建工具调用请求
        McpSchema.CallToolRequest request = new McpSchema.CallToolRequest(name, paramsMap);

        // 调用工具
        return this.mcp.callTool(request);
    }
}
