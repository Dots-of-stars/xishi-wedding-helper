package com.xishi.helper.service;

import com.xishi.helper.dto.CreateFeedbackRequest;
import com.xishi.helper.dto.UserFeedbackResponse;
import com.xishi.helper.entity.UserFeedback;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.UserFeedbackRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserFeedbackServiceTest {

    @Mock
    private UserFeedbackRepository feedbackRepository;

    @InjectMocks
    private UserFeedbackService feedbackService;

    @Test
    void memberCanSubmitFeedback() {
        when(feedbackRepository.save(any(UserFeedback.class)))
                .thenAnswer(invocation -> {
                    UserFeedback feedback = invocation.getArgument(0);
                    feedback.setId(9L);
                    return feedback;
                });

        UserFeedbackResponse response = feedbackService.submit(
                2L,
                "新娘",
                "BRIDE",
                new CreateFeedbackRequest("/dashboard/tasks", 5, "很好用"));

        assertEquals(9L, response.id());
        assertEquals(5, response.rating());
        assertEquals("很好用", response.message());
    }

    @Test
    void onlyHostCanReviewFeedback() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> feedbackService.getRecent("GROOM", 50));

        assertEquals(403, exception.getCode());
    }

    @Test
    void hostReceivesRecentFeedback() {
        UserFeedback feedback = new UserFeedback();
        feedback.setId(1L);
        feedback.setActorName("爸爸");
        feedback.setRole("FATHER");
        feedback.setPage("/dashboard/gifts");
        feedback.setRating(4);
        feedback.setMessage("希望能导出打印");
        feedback.setCreatedAt(LocalDateTime.of(2026, 11, 24, 12, 0));
        when(feedbackRepository.findAllByOrderByCreatedAtDesc(any(Pageable.class)))
                .thenReturn(List.of(feedback));

        List<UserFeedbackResponse> result = feedbackService.getRecent("HOST", 50);

        assertEquals(1, result.size());
        assertEquals("爸爸", result.get(0).actorName());
    }
}
