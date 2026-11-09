package com.xishi.helper.controller;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.service.AiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam String message) {
        return aiService.chat(message);
    }

    @GetMapping("/agent")
    public String agent(@RequestParam String message,
                        @RequestParam(defaultValue = "GUEST") String role) {
        return aiService.agent(message, role);
    }

    @GetMapping("/traces")
    public List<AgentTrace> traces() {
        return aiService.getRecentTraces();
    }
}
