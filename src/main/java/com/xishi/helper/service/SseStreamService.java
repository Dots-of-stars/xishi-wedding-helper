package com.xishi.helper.service;

import com.xishi.helper.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class SseStreamService {

    private static final Logger log = LoggerFactory.getLogger(SseStreamService.class);
    private static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(15);
    private static final Duration RETRY_DELAY = Duration.ofSeconds(3);

    public Flux<ServerSentEvent<String>> withHeartbeat(Flux<String> source) {
        return Flux.create(sink -> {
            AtomicLong eventId = new AtomicLong();
            sink.next(ServerSentEvent.<String>builder()
                    .comment("connected")
                    .retry(RETRY_DELAY)
                    .build());

            Disposable heartbeat = Flux.interval(HEARTBEAT_INTERVAL)
                    .subscribe(
                            ignored -> sink.next(ServerSentEvent.<String>builder()
                                    .comment("heartbeat")
                                    .retry(RETRY_DELAY)
                                    .build()),
                            error -> sink.error(error));

            Disposable tokens = source.subscribe(
                    token -> sink.next(ServerSentEvent.<String>builder()
                            .id(Long.toString(eventId.incrementAndGet()))
                            .event("token")
                            .data(token)
                            .build()),
                    error -> {
                        if (error instanceof BusinessException businessException) {
                            sink.next(ServerSentEvent.<String>builder()
                                    .event("error")
                                    .data(businessException.getMessage())
                                    .build());
                        } else {
                            log.error("AI SSE stream failed", error);
                            sink.next(ServerSentEvent.<String>builder()
                                    .event("error")
                                    .data("AI 服务暂时不可用，请稍后重试")
                                    .build());
                        }
                        sink.complete();
                    },
                    sink::complete);

            sink.onDispose(() -> {
                heartbeat.dispose();
                tokens.dispose();
            });
        }, FluxSink.OverflowStrategy.BUFFER);
    }
}
