package org.example;

import com.alibaba.fastjson.JSON;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.jetbrains.annotations.Nullable;
import com.openai.models.chat.completions.ChatCompletionChunk.Choice.Delta.ToolCall;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Agent {
    private MCPClient[] mcpClients ;
    private ChatOpenAI llm;
    private String model;
    private String systemPrompt;
    private String context;

    public Agent(String model, MCPClient[] mcpClients, @Nullable String systemPrompt, @Nullable String context) {
        this.mcpClients = mcpClients;
        this.model = model;
        this.systemPrompt = systemPrompt == null ? "" : systemPrompt;
        this.context = context == null ? "" : context;
    }

    public void init() {
        LogUtil.LogTitle("TOOLS");
        for (MCPClient mcpClient : mcpClients)
            mcpClient.init();

        List<Tool> tools = Arrays.stream(mcpClients)
                .flatMap(client -> client.getTools().stream())
                .collect(Collectors.toList());

        this.llm = new ChatOpenAI(model, this.systemPrompt, tools, this.context);
    }

    public void close() {
        for (MCPClient mcpClient : mcpClients)
            mcpClient.close();
    }

    public String invoke(String prompt) {
        if (llm == null) {
            System.err.println("LLM not initialized");
            return "";
        }
        ChatResult response = this.llm.chat(prompt);
        while (true) {
            if (response.getToolCalls().size() > 0) {
                for (ToolCall toolCall : response.getToolCalls()) {
                    MCPClient mcp = Arrays.stream(this.mcpClients)
                            .filter(c -> c.getTools().stream()
                                    .anyMatch(tool -> tool.name().equals(toolCall.function().get().name().get())))
                            .findFirst()
                            .orElse(null);
                    if (mcp != null) {
                        LogUtil.LogTitle("TOOL USE");
                        System.out.println("Calling Tool " + toolCall.function().get().name().get());
                        System.out.println("Arguments " + toolCall.function().get().arguments().get());
                        McpSchema.CallToolResult callToolResult = mcp.callTool(toolCall);
//                        System.out.println("调用工具返回的内容为：" + callToolResult.content());
                        System.out.println("Result " + JSON.toJSONString(callToolResult.content().get(0).toString()));
                        this.llm.appendToolResult(toolCall.id().get(), JSON.toJSONString(callToolResult.content().get(0).toString()));
                    }
                    else {
                        System.out.println("Tool not found");
                        this.llm.appendToolResult(toolCall.id().get(), "Tool not found");
                    }
                }

                // 工具调用，继续对话
                response = this.llm.chat("");
                continue;

            }
            this.close();
            return response.getContent();
        }
    }
}
