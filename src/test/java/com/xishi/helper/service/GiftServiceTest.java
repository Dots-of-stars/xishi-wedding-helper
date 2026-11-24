package com.xishi.helper.service;

import com.xishi.helper.dto.CreateGiftRequest;
import com.xishi.helper.dto.GiftLedgerResponse;
import com.xishi.helper.entity.GiftRecord;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.GiftRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ToolContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GiftServiceTest {

    @Mock
    private GiftRecordRepository giftRecordRepository;

    @Mock
    private FamilyActivityService activityService;

    @InjectMocks
    private GiftService giftService;

    @Test
    void groomCannotRecordGift() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> giftService.recordGift(
                        "GROOM",
                        new CreateGiftRequest("张三", new BigDecimal("800"), "朋友")));

        assertEquals("无权限操作礼金", exception.getMessage());
        assertEquals(403, exception.getCode());
        verifyNoInteractions(giftRecordRepository);
    }

    @Test
    void nonParentToolInvocationIsRejected() {
        ToolContext context = new ToolContext(Map.of("role", "GROOM"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> giftService.recordGift(
                        "张三", new BigDecimal("800"), "朋友", context));

        assertEquals("无权限操作礼金", exception.getMessage());
        assertEquals(403, exception.getCode());
        verifyNoInteractions(giftRecordRepository);
    }

    @Test
    void fatherCanRecordGiftAndTotalIsCalculated() {
        when(giftRecordRepository.save(any(GiftRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GiftRecord first = giftService.recordGift(
                "FATHER",
                new CreateGiftRequest("李阿姨", new BigDecimal("1200.00"), "邻居"));

        GiftRecord second = new GiftRecord();
        second.setGuestName("王叔叔");
        second.setAmount(new BigDecimal("600.50"));

        assertEquals("李阿姨", first.getGuestName());
        assertEquals("邻居", first.getRelation());
        assertEquals(
                0,
                new BigDecimal("1800.50")
                        .compareTo(giftService.calculateTotal(List.of(first, second))));
    }

    @Test
    void fatherReceivesLedgerSummaryWithoutFrontendRecalculation() {
        GiftRecord first = new GiftRecord();
        first.setGuestName("李阿姨");
        first.setAmount(new BigDecimal("1200.00"));
        GiftRecord second = new GiftRecord();
        second.setGuestName("王叔叔");
        second.setAmount(new BigDecimal("600.50"));
        when(giftRecordRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(first, second));

        GiftLedgerResponse ledger = giftService.getGiftLedger("FATHER");

        assertEquals(2, ledger.count());
        assertEquals(0, new BigDecimal("1800.50").compareTo(ledger.total()));
        assertEquals(2, ledger.records().size());
    }
}
