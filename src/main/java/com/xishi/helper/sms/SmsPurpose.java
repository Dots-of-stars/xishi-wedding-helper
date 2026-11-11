package com.xishi.helper.sms;

import java.util.Locale;

public enum SmsPurpose {
    REGISTER,
    LOGIN,
    BIND;

    public static SmsPurpose from(String value) {
        try {
            return SmsPurpose.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            throw new SmsCodeException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "不支持的验证码用途");
        }
    }
}
