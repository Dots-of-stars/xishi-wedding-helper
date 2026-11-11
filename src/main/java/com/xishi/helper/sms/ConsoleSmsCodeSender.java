package com.xishi.helper.sms;

import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "console", matchIfMissing = true)
public class ConsoleSmsCodeSender implements SmsCodeSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleSmsCodeSender.class);
    private final boolean developmentMode;

    public ConsoleSmsCodeSender(@Value("${app.sms.dev-mode:false}") boolean developmentMode) {
        this.developmentMode = developmentMode;
    }

    @Override
    public void send(String phone, String code, SmsPurpose purpose) {
        if (!developmentMode) {
            throw new IllegalStateException("生产环境必须配置真实的短信网关");
        }
        log.info("Development SMS code: phone={}, purpose={}, code={}",
                maskPhone(phone), purpose, code);
    }

    private String maskPhone(String phone) {
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
