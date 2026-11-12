package com.xishi.helper.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SseStreamServiceTest {

    private final SseStreamService service = new SseStreamService();

    @Test
    void emitsTypedTokenEventsWithIds() {
        List<ServerSentEvent<String>> events = service
                .withHeartbeat(Flux.just("你", "好"))
                .collectList()
                .block(Duration.ofSeconds(2));

        assertTrue(events != null);
        List<ServerSentEvent<String>> tokenEvents = events.stream()
                .filter(event -> "token".equals(event.event()))
                .toList();
        assertEquals(2, tokenEvents.size());
        assertEquals("你", tokenEvents.get(0).data());
        assertEquals("1", tokenEvents.get(0).id());
    }

    @Test
    void convertsStreamFailureIntoControlledErrorEvent() {
        List<ServerSentEvent<String>> events = service
                .withHeartbeat(Flux.error(new IllegalStateException("upstream failed")))
                .collectList()
                .block(Duration.ofSeconds(2));

        assertTrue(events != null);
        ServerSentEvent<String> errorEvent = events.stream()
                .filter(event -> "error".equals(event.event()))
                .findFirst()
                .orElseThrow();
        assertEquals("AI 服务暂时不可用，请稍后重试", errorEvent.data());
    }
}
