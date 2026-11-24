package com.xishi.helper.security;

import com.xishi.helper.entity.Task;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.GiftRecordRepository;
import com.xishi.helper.repository.TaskRepository;
import com.xishi.helper.service.GiftService;
import com.xishi.helper.service.FamilyActivityService;
import com.xishi.helper.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ToolContext;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiToolSecurityTest {

    @Mock
    private GiftRecordRepository giftRecordRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private FamilyActivityService activityService;

    private GiftService giftService;
    private TaskService taskService;

    @BeforeEach
    void setUp() {
        giftService = new GiftService(giftRecordRepository, activityService);
        taskService = new TaskService(taskRepository, activityService);
    }

    @Test
    void giftToolRejectsNonParentRole() {
        ToolContext context = new ToolContext(Map.of(
                "member_id", 22L,
                "role", "SIBLING",
                "display_name", "小华"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> giftService.recordGift(
                        "测试宾客",
                        new BigDecimal("666"),
                        "朋友",
                        context));

        assertEquals("无权限操作礼金", exception.getMessage());
        assertEquals(403, exception.getCode());
        verifyNoInteractions(giftRecordRepository);
    }

    @Test
    void taskToolCannotModifyAnotherUsersTask() {
        Task task = new Task();
        task.setId(9L);
        task.setTitle("新娘的任务");
        task.setOwnerName("新娘");
        task.setOwnerMemberId(21L);
        task.setStatus("TODO");
        when(taskRepository.findById(9L)).thenReturn(Optional.of(task));

        ToolContext context = new ToolContext(Map.of(
                "member_id", 22L,
                "role", "SIBLING",
                "display_name", "小华"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> taskService.updateTaskStatusForCurrentUser(9L, "DONE", context));

        assertEquals("无权限操作该任务", exception.getMessage());
        assertEquals(403, exception.getCode());
        verify(taskRepository, never()).save(any(Task.class));
    }
}
