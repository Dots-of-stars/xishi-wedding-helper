package com.xishi.helper.exception;

import com.xishi.helper.common.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void missingAuthenticationReturnsUnifiedUnauthorizedResponse() {
        ResponseEntity<ApiResponse<Void>> response = handler
                .handleAuthenticationCredentialsNotFound(
                        new AuthenticationCredentialsNotFoundException("未认证"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals(401, response.getBody().getCode());
        assertEquals("请先登录", response.getBody().getMessage());
    }
}
