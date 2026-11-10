package com.xishi.helper.controller;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.service.AiService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@RequestParam String message) {
        return aiService.chat(message);
    }

    /**
     * 保留原路径作为流式响应别名，避免已有调用方突然失去接口。
     */
    @GetMapping(value = "/agent", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> agent(@RequestParam String message,
                              @RequestParam(defaultValue = "GUEST") String role) {
        return aiService.agent(message, role);
    }

    @GetMapping(value = "/agent/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> agentStream(@RequestParam String message,
                                    @RequestParam(defaultValue = "GUEST") String role) {
        return aiService.agent(message, role);
    }

    @GetMapping("/traces")
    public List<AgentTrace> traces() {
        return aiService.getRecentTraces();
    }
}
