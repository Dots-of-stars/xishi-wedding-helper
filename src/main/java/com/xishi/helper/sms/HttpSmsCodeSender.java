package com.xishi.helper.sms;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "http")
public class HttpSmsCodeSender implements SmsCodeSender {

    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;
    private final String endpoint;
    private final String bearerToken;

    public HttpSmsCodeSender(
            JsonMapper jsonMapper,
            @Value("${app.sms.http-endpoint}") String endpoint,
            @Value("${app.sms.http-token:}") String bearerToken) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalStateException("SMS_HTTP_ENDPOINT is required when app.sms.provider=http");
        }
        this.jsonMapper = jsonMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.endpoint = endpoint;
        this.bearerToken = bearerToken;
    }

    @Override
    public void send(String phone, String code, SmsPurpose purpose) {
        try {
            String body = jsonMapper.writeValueAsString(Map.of(
                    "phone", phone,
                    "code", code,
                    "purpose", purpose.name()));
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
            if (bearerToken != null && !bearerToken.isBlank()) {
                requestBuilder.header("Authorization", "Bearer " + bearerToken);
            }

            HttpResponse<String> response = httpClient.send(
                    requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("SMS gateway returned HTTP " + response.statusCode());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("验证码短信发送失败", exception);
        }
    }
}
