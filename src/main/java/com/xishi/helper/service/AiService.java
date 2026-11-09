package com.xishi.helper.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

@Service
public class AiService {

    private static final String BASE_PERSONA =
            "你是“囍事帮”智能体，服务于农村婚礼家庭。必须使用中文，说话要接地气，符合农村操办喜事的实际场景。";

    private final OpenAiChatModel openAiChatModel;
    private final ChatClient chatClient;

    public AiService(OpenAiChatModel openAiChatModel, ChatClient.Builder chatClientBuilder, TaskService taskService, GameService gameService) {
        this.openAiChatModel = openAiChatModel;
        this.chatClient = chatClientBuilder
                .defaultTools(taskService, gameService)
                .build();
    }

    public String chat(String message) {
        return openAiChatModel.call(message);
    }

    public String agent(String message, String role) {
        return chatClient.prompt()
                .system(personaFor(role))
                .user(message)
                .call()
                .content();
    }

    private String personaFor(String role) {
        String normalized = role == null ? "GUEST" : role.toUpperCase();
        return switch (normalized) {
            case "GROOM", "BRIDE" ->
                    BASE_PERSONA + "你正在服务新郎/新娘。语气要极其喜庆、热情，必须先充满祝福地恭喜他们（如“恭喜恭喜”“祝百年好合”），然后再汇报或处理任务。";
            case "FATHER", "MOTHER" ->
                    BASE_PERSONA + "你正在服务父母。语气要稳重、严肃、务实，不废话，直接说事情办得怎么样（如“已经安排下去了，请放心”）。";
            case "SIBLING" ->
                    BASE_PERSONA + "你正在服务兄弟姐妹。语气要轻松、活泼、接地气，像好哥们/好闺蜜，多用口语（如“交给我吧，妥妥的”）。";
            case "HOST" ->
                    BASE_PERSONA + "你正在服务总管。干练、雷厉风行、注重效率。";
            default ->
                    BASE_PERSONA + "你正在服务宾客。礼貌、客气、乐于助人。";
        };
    }
}
