package com.xishi.helper.service;

import com.xishi.helper.dto.FamilyActivityResponse;
import com.xishi.helper.entity.FamilyActivity;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.FamilyActivityRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FamilyActivityService {

    private final FamilyActivityRepository activityRepository;

    public FamilyActivityService(FamilyActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    public void record(
            Long actorMemberId,
            String actorName,
            String action,
            String summary) {
        FamilyActivity activity = new FamilyActivity();
        activity.setActorMemberId(actorMemberId);
        activity.setActorName(truncate(defaultActor(actorName), 50));
        activity.setAction(truncate(action, 40));
        activity.setSummary(truncate(summary, 255));
        activity.setCreatedAt(LocalDateTime.now());
        activityRepository.save(activity);
    }

    @Transactional(readOnly = true)
    public List<FamilyActivityResponse> getRecent(int limit) {
        if (limit < 1 || limit > 50) {
            throw new BusinessException(400, "动态数量必须在 1 到 50 之间");
        }
        return activityRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit))
                .stream()
                .map(activity -> new FamilyActivityResponse(
                        activity.getId(),
                        activity.getActorName(),
                        activity.getAction(),
                        activity.getSummary(),
                        activity.getCreatedAt()))
                .toList();
    }

    private String defaultActor(String actorName) {
        return actorName == null || actorName.isBlank() ? "家庭成员" : actorName.trim();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
