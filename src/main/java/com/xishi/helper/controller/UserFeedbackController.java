package com.xishi.helper.controller;

import com.xishi.helper.dto.CreateFeedbackRequest;
import com.xishi.helper.dto.UserFeedbackResponse;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.RateLimitService;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.service.UserFeedbackService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class UserFeedbackController {

    private final UserFeedbackService feedbackService;
    private final RateLimitService rateLimitService;

    public UserFeedbackController(
            UserFeedbackService feedbackService,
            RateLimitService rateLimitService) {
        this.feedbackService = feedbackService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping
    public UserFeedbackResponse submit(
            @Valid @RequestBody CreateFeedbackRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        rateLimitService.checkFeedback(member.memberId());
        return feedbackService.submit(
                member.memberId(),
                member.displayName(),
                member.role(),
                request);
    }

    @GetMapping
    public List<UserFeedbackResponse> getRecent(
            @RequestParam(defaultValue = "50") int limit) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return feedbackService.getRecent(member.role(), limit);
    }
}
