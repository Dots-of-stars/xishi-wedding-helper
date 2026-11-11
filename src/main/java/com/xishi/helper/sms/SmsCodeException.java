package com.xishi.helper.sms;

import com.xishi.helper.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class SmsCodeException extends BusinessException {

    public SmsCodeException(HttpStatus status, String message) {
        super(status.value(), message);
    }
}
