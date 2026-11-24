package com.xishi.helper.controller;

import com.xishi.helper.dto.CreateGiftRequest;
import com.xishi.helper.dto.GiftLedgerResponse;
import com.xishi.helper.entity.GiftRecord;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.service.GiftService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gifts")
public class GiftController {

    private final GiftService giftService;

    public GiftController(GiftService giftService) {
        this.giftService = giftService;
    }

    @PostMapping
    public ResponseEntity<Object> createGift(
            @Valid @RequestBody CreateGiftRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        if (!giftService.isParentRole(member.role())) {
            throw new BusinessException(403, "无权限访问礼金账本");
        }

        GiftRecord record = giftService.recordGift(
                member.role(),
                member.memberId(),
                member.displayName(),
                request);
        return ResponseEntity.ok(record);
    }

    @GetMapping
    public GiftLedgerResponse getGifts() {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        if (!giftService.isParentRole(member.role())) {
            throw new BusinessException(403, "无权限访问礼金账本");
        }

        return giftService.getGiftLedger(member.role());
    }
}
