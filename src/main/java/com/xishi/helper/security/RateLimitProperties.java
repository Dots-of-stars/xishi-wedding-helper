package com.xishi.helper.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private int publicAiPerMinute = 5;
    private int publicAiPerDay = 50;
    private int memberAiPerMinute = 20;
    private int memberAiPerDay = 250;
    private int loginPerMinutePerIp = 10;
    private int loginPerFiveMinutesPerAccount = 5;
    private int smsPerPhone = 3;
    private int smsPhoneWindowSeconds = 600;
    private int smsPerIp = 10;
    private int smsIpWindowSeconds = 3600;
    private int smsLoginPerMinutePerIp = 10;
    private int smsLoginPerFiveMinutesPerPhone = 5;
    private int feedbackPerMinute = 3;
    private int feedbackPerDay = 20;
    private boolean trustForwardedHeaders;

    public int getPublicAiPerMinute() {
        return publicAiPerMinute;
    }

    public void setPublicAiPerMinute(int publicAiPerMinute) {
        this.publicAiPerMinute = publicAiPerMinute;
    }

    public int getPublicAiPerDay() {
        return publicAiPerDay;
    }

    public void setPublicAiPerDay(int publicAiPerDay) {
        this.publicAiPerDay = publicAiPerDay;
    }

    public int getMemberAiPerMinute() {
        return memberAiPerMinute;
    }

    public void setMemberAiPerMinute(int memberAiPerMinute) {
        this.memberAiPerMinute = memberAiPerMinute;
    }

    public int getMemberAiPerDay() {
        return memberAiPerDay;
    }

    public void setMemberAiPerDay(int memberAiPerDay) {
        this.memberAiPerDay = memberAiPerDay;
    }

    public int getLoginPerMinutePerIp() {
        return loginPerMinutePerIp;
    }

    public void setLoginPerMinutePerIp(int loginPerMinutePerIp) {
        this.loginPerMinutePerIp = loginPerMinutePerIp;
    }

    public int getLoginPerFiveMinutesPerAccount() {
        return loginPerFiveMinutesPerAccount;
    }

    public void setLoginPerFiveMinutesPerAccount(int loginPerFiveMinutesPerAccount) {
        this.loginPerFiveMinutesPerAccount = loginPerFiveMinutesPerAccount;
    }

    public int getSmsPerPhone() {
        return smsPerPhone;
    }

    public void setSmsPerPhone(int smsPerPhone) {
        this.smsPerPhone = smsPerPhone;
    }

    public int getSmsPhoneWindowSeconds() {
        return smsPhoneWindowSeconds;
    }

    public void setSmsPhoneWindowSeconds(int smsPhoneWindowSeconds) {
        this.smsPhoneWindowSeconds = smsPhoneWindowSeconds;
    }

    public int getSmsPerIp() {
        return smsPerIp;
    }

    public void setSmsPerIp(int smsPerIp) {
        this.smsPerIp = smsPerIp;
    }

    public int getSmsIpWindowSeconds() {
        return smsIpWindowSeconds;
    }

    public void setSmsIpWindowSeconds(int smsIpWindowSeconds) {
        this.smsIpWindowSeconds = smsIpWindowSeconds;
    }

    public int getSmsLoginPerMinutePerIp() {
        return smsLoginPerMinutePerIp;
    }

    public void setSmsLoginPerMinutePerIp(int smsLoginPerMinutePerIp) {
        this.smsLoginPerMinutePerIp = smsLoginPerMinutePerIp;
    }

    public int getSmsLoginPerFiveMinutesPerPhone() {
        return smsLoginPerFiveMinutesPerPhone;
    }

    public void setSmsLoginPerFiveMinutesPerPhone(int smsLoginPerFiveMinutesPerPhone) {
        this.smsLoginPerFiveMinutesPerPhone = smsLoginPerFiveMinutesPerPhone;
    }

    public int getFeedbackPerMinute() {
        return feedbackPerMinute;
    }

    public void setFeedbackPerMinute(int feedbackPerMinute) {
        this.feedbackPerMinute = feedbackPerMinute;
    }

    public int getFeedbackPerDay() {
        return feedbackPerDay;
    }

    public void setFeedbackPerDay(int feedbackPerDay) {
        this.feedbackPerDay = feedbackPerDay;
    }

    public boolean isTrustForwardedHeaders() {
        return trustForwardedHeaders;
    }

    public void setTrustForwardedHeaders(boolean trustForwardedHeaders) {
        this.trustForwardedHeaders = trustForwardedHeaders;
    }
}
