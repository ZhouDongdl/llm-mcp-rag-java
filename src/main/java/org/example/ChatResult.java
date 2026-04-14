package org.example;


import com.openai.models.chat.completions.ChatCompletionChunk;

import java.util.List;

public class ChatResult {
    public void setContent(String content) {
        this.content = content;
    }

    public void setToolCalls(List<ChatCompletionChunk.Choice.Delta.ToolCall> toolCalls) {
        this.toolCalls = toolCalls;
    }

    public String getContent() {
        return content;
    }

    public List<ChatCompletionChunk.Choice.Delta.ToolCall> getToolCalls() {
        return toolCalls;
    }

    public ChatResult(String content, List<ChatCompletionChunk.Choice.Delta.ToolCall> toolCalls) {
        this.content = content;
        this.toolCalls = toolCalls;
    }

    private String content;
    private List<ChatCompletionChunk.Choice.Delta.ToolCall> toolCalls;

}
