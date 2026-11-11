package com.xishi.helper.service;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.repository.AgentTraceRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AiService {

    private static final String BASE_PERSONA =
            "你是“囍事帮”智能体，服务于农村婚礼家庭。必须使用中文，说话要接地气，符合农村操办喜事的实际场景。";
    private static final String PUBLIC_WELCOME_PERSONA =
            "你是“囍事帮”的迎宾小助手，用极其热情、恭喜、接地气的语气回答问题。保持简短可爱。"
                    + "不要透露任何用户隐私，不要操作任务、礼金或其他业务数据。";

    private final ChatClient chatClient;
    private final ChatClient publicChatClient;
    private final AgentTraceRepository agentTraceRepository;

    public AiService(ChatClient.Builder chatClientBuilder, TaskService taskService, GameService gameService,
                     GiftService giftService, AgentTraceRepository agentTraceRepository) {
        // 工具注册在 ChatClient 上，call/stream 两种方式都会经过同一套 Tool Calling 流程。
        this.publicChatClient = chatClientBuilder.clone().build();
        this.chatClient = chatClientBuilder
                .defaultTools(taskService, gameService, giftService)
                .build();
        this.agentTraceRepository = agentTraceRepository;
    }

    public Flux<String> publicChat(String message) {
        String safeMessage = message == null ? "" : message.trim();
        return publicChatClient.prompt()
                .system(PUBLIC_WELCOME_PERSONA)
                .user(safeMessage)
                .stream()
                .content();
    }

    public Flux<String> generateHostScript(
            String gameName,
            String style,
            String story,
            String rules) {
        String safeStory = story == null || story.isBlank()
                ? "未提供"
                : story.trim();
        String safeRules = rules == null || rules.isBlank()
                ? "请根据游戏名称自然引出玩法。"
                : rules.trim();
        String systemPrompt =
                "你现在是一位极擅长情感表达的顶级婚礼主持人。"
                        + "现在是【" + gameName.trim() + "】互动环节。"
                        + "请用【" + style.trim() + "】风格写一段串场词。"
                        + "要求：如果用户提供了新人故事：【" + safeStory + "】，"
                        + "请巧妙地将这个故事融入台词中；如果没有故事，"
                        + "请用讲述电影镜头般的语言，假设一个美好的爱情瞬间"
                        + "（如初见、牵手等），将游戏与缘分、陪伴结合在一起。"
                        + "字数150-200字，画面感极强，最后温柔地引出游戏规则。"
                        + "游戏规则参考：【" + safeRules + "】。";

        return publicChatClient.prompt()
                .system(systemPrompt)
                .user("请直接输出主持词正文，不要解释创作过程。")
                .stream()
                .content();
    }

    public Flux<String> agent(String message, String role, String displayName) {
        return Flux.defer(() -> {
            long start = System.currentTimeMillis();
            StringBuffer responseBuffer = new StringBuffer();
            String normalizedRole = normalizeRole(role);
            String safeDisplayName = displayName == null || displayName.isBlank() ? "家庭成员" : displayName;

            Flux<String> tokenStream = chatClient.prompt()
                .system(personaFor(normalizedRole) + "当前登录人是“" + safeDisplayName + "”，请按此身份称呼对方。")
                .user(message)
                .toolContext(Map.of(
                        "role", normalizedRole,
                        "display_name", safeDisplayName))
                .stream()
                .content();

            return tokenStream
                    .doOnNext(responseBuffer::append)
                    .concatWith(Mono.defer(() -> {
                        saveTrace(normalizedRole, message, responseBuffer.toString(), System.currentTimeMillis() - start);
                        return Mono.<String>empty();
                    }).subscribeOn(Schedulers.boundedElastic()));
        });
    }

    private void saveTrace(String role, String message, String response, long latencyMs) {
        AgentTrace trace = new AgentTrace();
        trace.setUserRole(role);
        trace.setUserMessage(message);
        trace.setAiResponse(response);
        trace.setLatencyMs(latencyMs);
        trace.setCreatedAt(LocalDateTime.now());
        agentTraceRepository.save(trace);
    }

    public List<AgentTrace> getRecentTraces(String role) {
        return agentTraceRepository.findTop20ByUserRoleOrderByIdDesc(role);
    }

    private String personaFor(String role) {
        return switch (normalizeRole(role)) {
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

    private String normalizeRole(String role) {
        return role == null || role.isBlank() ? "GUEST" : role.trim().toUpperCase(Locale.ROOT);
    }
}
