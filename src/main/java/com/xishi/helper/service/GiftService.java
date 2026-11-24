package com.xishi.helper.service;

import com.xishi.helper.dto.CreateGiftRequest;
import com.xishi.helper.dto.GiftLedgerResponse;
import com.xishi.helper.entity.GiftRecord;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.GiftRecordRepository;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class GiftService {

    private static final String FORBIDDEN_MESSAGE = "无权限操作礼金";

    private final GiftRecordRepository giftRecordRepository;
    private final FamilyActivityService activityService;

    public GiftService(
            GiftRecordRepository giftRecordRepository,
            FamilyActivityService activityService) {
        this.giftRecordRepository = giftRecordRepository;
        this.activityService = activityService;
    }

    public boolean isParentRole(String role) {
        if (role == null) {
            return false;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        return "FATHER".equals(normalized) || "MOTHER".equals(normalized);
    }

    public GiftRecord recordGift(String role, CreateGiftRequest request) {
        return recordGift(role, null, "家庭成员", request);
    }

    @Transactional
    public GiftRecord recordGift(
            String role,
            Long actorMemberId,
            String actorName,
            CreateGiftRequest request) {
        assertParentRole(role);
        if (request == null || request.guestName() == null || request.guestName().isBlank()) {
            throw new BusinessException(400, "宾客姓名不能为空");
        }
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(400, "礼金金额必须大于 0");
        }

        GiftRecord record = new GiftRecord();
        record.setGuestName(request.guestName().trim());
        record.setAmount(request.amount());
        record.setRelation(request.relation() == null ? null : request.relation().trim());
        record.setCreatedAt(LocalDateTime.now());
        GiftRecord saved = giftRecordRepository.save(record);
        activityService.record(
                actorMemberId,
                actorName,
                "GIFT_RECORDED",
                "登记了一笔宾客礼金（金额已脱敏）");
        return saved;
    }

    public List<GiftRecord> getGiftRecords(String role) {
        assertParentRole(role);
        return giftRecordRepository.findAllByOrderByCreatedAtDesc();
    }

    public GiftLedgerResponse getGiftLedger(String role) {
        List<GiftRecord> records = getGiftRecords(role);
        return new GiftLedgerResponse(
                records,
                calculateTotal(records),
                records.size());
    }

    public BigDecimal calculateTotal(List<GiftRecord> records) {
        if (records == null || records.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return records.stream()
                .map(GiftRecord::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Tool(name = "recordGift", description = "记录一笔宾客礼金。仅父母角色可以登记礼金，需要宾客姓名和礼金金额。")
    public GiftRecord recordGift(
            @ToolParam(description = "宾客姓名") String guestName,
            @ToolParam(description = "礼金金额，单位元") BigDecimal amount,
            @ToolParam(required = false, description = "与新人或家庭的关系，可选") String relation,
            ToolContext toolContext) {
        Object roleValue = toolContext == null || toolContext.getContext() == null
                ? null
                : toolContext.getContext().get("role");
        String role = roleValue == null ? null : roleValue.toString();
        Object memberIdValue = toolContext == null || toolContext.getContext() == null
                ? null
                : toolContext.getContext().get("member_id");
        Object displayNameValue = toolContext == null || toolContext.getContext() == null
                ? null
                : toolContext.getContext().get("display_name");
        Long memberId = memberIdValue instanceof Number number ? number.longValue() : null;
        String displayName = displayNameValue == null ? "家庭成员" : displayNameValue.toString();
        return recordGift(
                role,
                memberId,
                displayName,
                new CreateGiftRequest(guestName, amount, relation));
    }

    private void assertParentRole(String role) {
        if (!isParentRole(role)) {
            throw new BusinessException(403, FORBIDDEN_MESSAGE);
        }
    }
}
