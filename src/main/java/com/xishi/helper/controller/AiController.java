package com.xishi.helper.controller;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.dto.PublicChatRequest;
import com.xishi.helper.dto.HostScriptRequest;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.service.AiService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @PostMapping(value = "/public-chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> publicChat(@Valid @RequestBody PublicChatRequest request) {
        return aiService.publicChat(request.message());
    }

    @PostMapping(value = "/host-script", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> hostScript(@Valid @RequestBody HostScriptRequest request) {
        return aiService.generateHostScript(
                request.gameName(),
                request.style(),
                request.story(),
                request.rules());
    }

    @GetMapping(value = "/agent/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> agentStream(@RequestParam String message) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return aiService.agent(message, member.role(), member.displayName());
    }

    @GetMapping("/traces")
    public List<AgentTrace> traces() {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return aiService.getRecentTraces(member.role());
    }
}
