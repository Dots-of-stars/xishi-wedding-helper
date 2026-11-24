package com.xishi.helper.controller;

import com.xishi.helper.dto.FamilyActivityResponse;
import com.xishi.helper.service.FamilyActivityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/activity")
public class FamilyActivityController {

    private final FamilyActivityService activityService;

    public FamilyActivityController(FamilyActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public List<FamilyActivityResponse> getActivity(
            @RequestParam(defaultValue = "20") int limit) {
        return activityService.getRecent(limit);
    }
}
