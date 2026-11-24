package com.xishi.helper.dto;

import com.xishi.helper.entity.GiftRecord;

import java.math.BigDecimal;
import java.util.List;

public record GiftLedgerResponse(
        List<GiftRecord> records,
        BigDecimal total,
        long count
) {
}
