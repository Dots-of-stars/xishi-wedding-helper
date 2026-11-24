package com.xishi.helper.service;

import com.xishi.helper.dto.CreateFeedbackRequest;
import com.xishi.helper.dto.UserFeedbackResponse;
import com.xishi.helper.entity.UserFeedback;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.UserFeedbackRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserFeedbackService {

    private final UserFeedbackRepository feedbackRepository;

    public UserFeedbackService(UserFeedbackRepository feedbackRepository) {
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional
    public UserFeedbackResponse submit(
            Long memberId,
            String actorName,
            String role,
            CreateFeedbackRequest request) {
        if (request.rating() == null) {
            throw new BusinessException(400, "评分不能为空");
        }
        UserFeedback feedback = new UserFeedback();
        feedback.setMemberId(memberId);
        feedback.setActorName(actorName);
        feedback.setRole(role);
        feedback.setPage(request.page() == null ? null : request.page().trim());
        feedback.setRating(request.rating());
        feedback.setMessage(request.message().trim());
        feedback.setCreatedAt(LocalDateTime.now());
        return toResponse(feedbackRepository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<UserFeedbackResponse> getRecent(String role, int limit) {
        if (!"HOST".equalsIgnoreCase(role)) {
            throw new BusinessException(403, "仅管理员可以查看用户反馈");
        }
        if (limit < 1 || limit > 100) {
            throw new BusinessException(400, "反馈数量必须在 1 到 100 之间");
        }
        return feedbackRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private UserFeedbackResponse toResponse(UserFeedback feedback) {
        return new UserFeedbackResponse(
                feedback.getId(),
                feedback.getActorName(),
                feedback.getRole(),
                feedback.getPage(),
                feedback.getRating(),
                feedback.getMessage(),
                feedback.getCreatedAt());
    }
}
