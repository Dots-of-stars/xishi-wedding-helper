package com.xishi.helper.service;

import com.xishi.helper.dto.FamilyActivityResponse;
import com.xishi.helper.entity.FamilyActivity;
import com.xishi.helper.repository.FamilyActivityRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FamilyActivityServiceTest {

    @Mock
    private FamilyActivityRepository activityRepository;

    @InjectMocks
    private FamilyActivityService activityService;

    @Test
    void recordsFallbackActorAndTruncatesSummary() {
        activityService.record(null, " ", "TASK_CREATED", "a".repeat(300));

        ArgumentCaptor<FamilyActivity> captor = ArgumentCaptor.forClass(FamilyActivity.class);
        verify(activityRepository).save(captor.capture());
        assertEquals("家庭成员", captor.getValue().getActorName());
        assertEquals(255, captor.getValue().getSummary().length());
    }

    @Test
    void mapsRecentEntitiesToResponses() {
        FamilyActivity activity = new FamilyActivity();
        activity.setId(1L);
        activity.setActorName("新郎");
        activity.setAction("TASK_COMPLETED");
        activity.setSummary("完成了任务「买喜糖」");
        activity.setCreatedAt(LocalDateTime.of(2026, 11, 24, 12, 0));
        when(activityRepository.findAllByOrderByCreatedAtDesc(any(Pageable.class)))
                .thenReturn(List.of(activity));

        List<FamilyActivityResponse> result = activityService.getRecent(10);

        assertEquals(1, result.size());
        assertEquals("新郎", result.get(0).actorName());
        assertEquals("TASK_COMPLETED", result.get(0).action());
    }
}
