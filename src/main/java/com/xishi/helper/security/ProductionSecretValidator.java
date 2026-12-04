package com.xishi.helper.security;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class ProductionSecretValidator implements InitializingBean {

    static final String DEVELOPMENT_JWT_SECRET =
            "wedding-helper-local-dev-secret-change-before-production-2026";

    private final String jwtSecret;

    public ProductionSecretValidator(@Value("${app.jwt.secret}") String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    @Override
    public void afterPropertiesSet() {
        if (jwtSecret == null
                || jwtSecret.isBlank()
                || jwtSecret.length() < 32
                || DEVELOPMENT_JWT_SECRET.equals(jwtSecret)) {
            throw new IllegalStateException(
                    "生产环境必须通过 JWT_SECRET 配置至少 32 字符的随机密钥");
        }
    }
}
