package com.xishi.helper.sms;

public interface SmsCodeSender {
    void send(String phone, String code, SmsPurpose purpose);
}
