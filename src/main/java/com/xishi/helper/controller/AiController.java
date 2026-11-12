package com.xishi.helper.controller;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.dto.PublicChatRequest;
import com.xishi.helper.dto.HostScriptRequest;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.ClientIpResolver;
import com.xishi.helper.security.RateLimitService;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.service.AiService;
import com.xishi.helper.service.SseStreamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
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
    private final RateLimitService rateLimitService;
    private final ClientIpResolver clientIpResolver;
    private final SseStreamService sseStreamService;

    public AiController(
            AiService aiService,
            RateLimitService rateLimitService,
            ClientIpResolver clientIpResolver,
            SseStreamService sseStreamService) {
        this.aiService = aiService;
        this.rateLimitService = rateLimitService;
        this.clientIpResolver = clientIpResolver;
        this.sseStreamService = sseStreamService;
    }

    @PostMapping(value = "/public-chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> publicChat(
            @Valid @RequestBody PublicChatRequest request,
            HttpServletRequest httpRequest) {
        rateLimitService.checkPublicAi(clientIpResolver.resolve(httpRequest));
        return sseStreamService.withHeartbeat(aiService.publicChat(request.message()));
    }

    @PostMapping(value = "/host-script", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> hostScript(@Valid @RequestBody HostScriptRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        rateLimitService.checkMemberAi(member.memberId());
        return sseStreamService.withHeartbeat(aiService.generateHostScript(
                request.gameName(),
                request.style(),
                request.story(),
                request.rules()));
    }

    @GetMapping(value = "/agent/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> agentStream(@RequestParam String message) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        rateLimitService.checkMemberAi(member.memberId());
        return sseStreamService.withHeartbeat(
                aiService.agent(member.memberId(), message, member.role(), member.displayName()));
    }

    @GetMapping("/traces")
    public List<AgentTrace> traces() {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return aiService.getRecentTraces(member.memberId());
    }
}
