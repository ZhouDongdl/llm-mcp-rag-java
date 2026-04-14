package org.example;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.JsonValue;
import com.openai.core.http.StreamResponse;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;
import com.openai.models.chat.completions.*;
import io.github.cdimascio.dotenv.Dotenv;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


public class ChatOpenAI {
    private OpenAIClient llm;
    private String model;
    private List<ChatCompletionMessageParam> messages = new ArrayList<>();
    private List<Tool> tools;

    /**
     * 构造函数
     * @param model 模型名称
     * @param systemPrompt 系统提示词
     * @param tools 工具列表
     * @param context 上下文
     */
    public ChatOpenAI(String model, @Nullable String systemPrompt, @Nullable List<Tool> tools, @Nullable String context) {
        Dotenv dotenv = Dotenv.load();
        String openaiApiKey = dotenv.get("OPENAI_API_KEY");
        String openaiApiUrl = dotenv.get("OPENAI_BASE_URL");
        this.llm = OpenAIOkHttpClient.builder()
                .apiKey(openaiApiKey)
                .baseUrl(openaiApiUrl)
                .build();
        this.model = model;
        this.tools = tools == null ? new ArrayList<>() : tools;
        // 添加系统提示词
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            this.messages.add(
                    ChatCompletionMessageParam.ofSystem(ChatCompletionSystemMessageParam.builder()
                            .content(systemPrompt)
                            .build())
            );
        }

        if (context != null && !context.isEmpty()) {
            this.messages.add(
                    ChatCompletionMessageParam.ofUser(ChatCompletionUserMessageParam.builder()
                            .content(context)
                            .build())
            );
        }
    }

    public ChatResult chat(String prompt) {
        LogUtil.LogTitle("CHAT");
        if (prompt != null && !prompt.isEmpty()) {
            this.messages.add(
                    ChatCompletionMessageParam.ofUser(ChatCompletionUserMessageParam.builder()
                            .content(prompt)
                            .build())
            );
        }

        // 构建请求
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                                            .model(this.model)
                                            .messages(this.messages)
                                            .tools(this.getToolsDefinition())
                                            .build();

        StreamResponse<ChatCompletionChunk> stream = this.llm.chat().completions().createStreaming(params);

        StringBuilder content = new StringBuilder();
        List<ChatCompletionChunk.Choice.Delta.ToolCall> toolCalls = new ArrayList<>();

        LogUtil.LogTitle("RESPONSE");

        stream.stream().forEach(chunk -> {
            ChatCompletionChunk.Choice.Delta delta = chunk.choices().get(0).delta();
            // 处理content
            if (delta.content() != null && !delta.content().isEmpty()) {
                content.append(delta.content().get());
                System.out.print(delta.content().get());
            }

            List<ChatCompletionChunk.Choice.Delta.ToolCall> resToolCalls = delta.toolCalls().orElse(null);
            // Todo 处理tool_calls
            if (resToolCalls != null) {
                resToolCalls.stream().forEach(toolCallChunk -> {
                    // 第一个toolCall要创建，并且后续的同个工具的id和name都为空，需要将arguments拼接到一起
                    if (toolCalls.size() <= toolCallChunk.index()) {
                        toolCalls.add(ChatCompletionChunk.Choice.Delta.ToolCall.builder().index(toolCallChunk.index()).build());
                    }
                    int index = (int) toolCallChunk.index();

                    // 先检查是否存在，避免 NoSuchElementException
                    String id = "";
                    if (toolCalls.get(index).id().isPresent()) {
                        id = toolCalls.get(index).id().get();
                    }
                    if (toolCallChunk.id().isPresent()) {
                        id = toolCallChunk.id().get() + id;
                    }

                    String name = "";
                    if (toolCalls.get(index).function().isPresent() && toolCalls.get(index).function().get().name().isPresent()) {
                        name = toolCalls.get(index).function().get().name().get();
                    }
                    if (toolCallChunk.function().isPresent() && toolCallChunk.function().get().name().isPresent()) {
                        name += toolCallChunk.function().get().name().get();
                    }

                    String arguments = "";
                    if (toolCalls.get(index).function().isPresent() && toolCalls.get(index).function().get().arguments().isPresent()) {
                        arguments = toolCalls.get(index).function().get().arguments().get();
                    }
                    if (toolCallChunk.function().isPresent() && toolCallChunk.function().get().arguments().isPresent()) {
                        arguments += toolCallChunk.function().get().arguments().get();
                    }

                    ChatCompletionChunk.Choice.Delta.ToolCall newToolCall = ChatCompletionChunk.Choice.Delta.ToolCall.builder()
                            .index(index)
                            .id(id.isEmpty() ? null : id)
                            .function(ChatCompletionChunk.Choice.Delta.ToolCall.Function.builder().name(name).arguments(arguments).build())
                            .build();
                    toolCalls.set(index, newToolCall);
                });
            }
        });

        List<ChatCompletionMessageToolCall> finalToolCalls =
                toolCalls.stream().map(call -> {

                    String id = call.id().orElse(null);

                    String name = call.function()
                            .flatMap(f -> f.name())
                            .orElse(null);

                    String arguments = call.function()
                            .flatMap(f -> f.arguments())
                            .orElse("");

                    ChatCompletionMessageFunctionToolCall functionCall =
                            ChatCompletionMessageFunctionToolCall.builder()
                                    .id(id)
                                    .function(ChatCompletionMessageFunctionToolCall.Function.builder().name(name).arguments(arguments).build())
                                    .build();

                    return ChatCompletionMessageToolCall.ofFunction(functionCall);

                }).collect(Collectors.toList());

        this.messages.add(
                ChatCompletionMessageParam.ofAssistant(
                        ChatCompletionAssistantMessageParam.builder()
                                .content(content.toString())
                                .toolCalls(finalToolCalls)
                                .build()
                )
        );

        return new ChatResult(content.toString(), toolCalls);
    }

    // 将 MCP 的 Tool 转换为 OpenAI 的 Tool

    private List<ChatCompletionTool> getToolsDefinition() {
        if (this.tools == null || this.tools.isEmpty()) {
            return new ArrayList<>();
        }

        return this.tools.stream()
                .map(tool -> {
                    // 将 JsonSchema 转为 Map
                    Map<String, JsonValue> parametersMap = new HashMap<>();
                    // 处理 type 字段，确保不为空
                    String type = "object";  // 默认值
                    if (tool.inputSchema() != null && tool.inputSchema().type() != null
                            && !tool.inputSchema().type().isEmpty()) {
                        type = tool.inputSchema().type();
                    }
                    parametersMap.put("type", JsonValue.from(type));

                    // 处理 properties 字段
                    Object properties = new HashMap<>();  // 默认空对象
                    if (tool.inputSchema() != null && tool.inputSchema().properties() != null) {
                        properties = tool.inputSchema().properties();
                    }
                    parametersMap.put("properties", JsonValue.from(properties));

                    // 处理 required 字段，只在不为 null 时才添加
                    if (tool.inputSchema() != null) {
                        List<String> required = tool.inputSchema().required();
                        if (required != null) {
                            parametersMap.put("required", JsonValue.from(required));
                        }
                    }

                    return ChatCompletionTool.ofFunction(
                            ChatCompletionFunctionTool.builder()
                                    .function(FunctionDefinition.builder()
                                            .name(tool.name())
                                            .description(tool.description() == null ? tool.name() : tool.description())
                                            .parameters(FunctionParameters.builder().putAllAdditionalProperties(parametersMap).build()) // ✅ 传 Map
                                            .build())
                                    .type(JsonValue.from("function"))
                                    .build()
                    );
                })
                .collect(Collectors.toList());
    }

    public void appendToolResult(String toolCallId, String toolOutput) {
        System.out.println("toolOutput is :" + toolOutput);
        this.messages.add(
                ChatCompletionMessageParam.ofTool(ChatCompletionToolMessageParam.builder()
                        .content(toolOutput)
                        .toolCallId(toolCallId)
                        .build())
        );
    }
}
