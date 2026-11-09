package com.xishi.helper.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

@Service
public class AiService {

    private final OpenAiChatModel openAiChatModel;
    private final ChatClient chatClient;

    public AiService(OpenAiChatModel openAiChatModel, ChatClient.Builder chatClientBuilder, TaskService taskService) {
        this.openAiChatModel = openAiChatModel;
        this.chatClient = chatClientBuilder.defaultTools(taskService).build();
    }

    public String chat(String message) {
        return openAiChatModel.call(message);
    }

    public String agent(String message) {
        return chatClient.prompt().user(message).call().content();
    }
}
