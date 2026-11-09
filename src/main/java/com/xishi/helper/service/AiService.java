package com.xishi.helper.service;

import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

@Service
public class AiService {

    private final OpenAiChatModel openAiChatModel;

    public AiService(OpenAiChatModel openAiChatModel) {
        this.openAiChatModel = openAiChatModel;
    }

    public String chat(String message) {
        return openAiChatModel.call(message);
    }
}
