package com.xishi.helper.service;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.TaskPageResponse;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.dto.UpdateTaskRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private FamilyActivityService activityService;

    @InjectMocks
    private TaskService taskService;

    @Test
    void createTaskSavesAndReturnsTaskWithId() {
        LocalDateTime dueTime = LocalDateTime.of(2026, 11, 12, 18, 30);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(101L);
            return task;
        });

        Task result = taskService.createTask(
                12L,
                "二哥",
                new CreateTaskRequest("确认接亲车队", "二哥", dueTime));

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task saved = captor.getValue();

        assertEquals(101L, result.getId());
        assertEquals("确认接亲车队", saved.getTitle());
        assertEquals(12L, saved.getOwnerMemberId());
        assertEquals("二哥", saved.getOwnerName());
        assertEquals("TODO", saved.getStatus());
        assertEquals(dueTime, saved.getDueTime());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void getTasksOnlyQueriesCurrentOwnersTasks() {
        Task ownTask = new Task();
        ownTask.setId(1L);
        ownTask.setTitle("买喜糖");
        ownTask.setOwnerName("二哥");

        ownTask.setOwnerMemberId(12L);
        when(taskRepository.findByOwnerMemberId(12L)).thenReturn(List.of(ownTask));

        List<Task> result = taskService.getTasks(12L, null);

        assertEquals(1, result.size());
        assertSame(ownTask, result.get(0));
        verify(taskRepository).findByOwnerMemberId(12L);
        verify(taskRepository, never()).findAll();
        verify(taskRepository, never()).findByStatus(any());
    }
    @Test
    void countTasksOnlyCountsCurrentOwnersTasks() {
        long memberId = 12L;

        when(taskRepository.countByOwnerMemberId(memberId))
                .thenReturn(2L);

        long result = taskService.countTasks(memberId);

        assertEquals(2L, result);
        verify(taskRepository).countByOwnerMemberId(memberId);
    }

    @Test
    void createTaskRejectsBlankTitleBeforeDatabaseWrite() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> taskService.createTask(
                        12L,
                        "二哥",
                        new CreateTaskRequest("   ", "二哥", null)));

        assertEquals(400, exception.getCode());
        assertEquals("任务标题不能为空", exception.getMessage());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void updateTaskRejectsInvalidStatusBeforeSave() {
        Task task = new Task();
        task.setId(1L);
        task.setOwnerMemberId(12L);
        task.setStatus("TODO");
        when(taskRepository.findById(1L)).thenReturn(java.util.Optional.of(task));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> taskService.updateTaskStatus(
                        1L,
                        12L,
                        new UpdateTaskStatusRequest("INVALID")));

        assertEquals(400, exception.getCode());
        assertEquals("任务状态必须为 TODO、DOING 或 DONE", exception.getMessage());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void getTasksPageOnlyQueriesCurrentOwnersTasks() {
        Task ownTask = new Task();
        ownTask.setId(2L);
        ownTask.setTitle("确认接亲路线");
        ownTask.setOwnerMemberId(12L);
        PageRequest expectedPage = PageRequest.of(0, 10);
        when(taskRepository.findByOwnerMemberId(eq(12L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ownTask), expectedPage, 1));

        TaskPageResponse result = taskService.getTasksPage(12L, null, 0, 10);

        assertEquals(1, result.content().size());
        assertEquals(1, result.total());
        assertEquals(0, result.page());
        assertEquals(10, result.size());
        assertEquals(1, result.totalPages());
        verify(taskRepository).findByOwnerMemberId(eq(12L), any(Pageable.class));
        verify(taskRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void updateTaskRejectsAnotherMembersTask() {
        Task otherMembersTask = new Task();
        otherMembersTask.setId(3L);
        otherMembersTask.setOwnerMemberId(99L);
        when(taskRepository.findById(3L)).thenReturn(java.util.Optional.of(otherMembersTask));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> taskService.updateTask(
                        3L,
                        12L,
                        new UpdateTaskRequest("试图越权修改", null)));

        assertEquals(403, exception.getCode());
        assertEquals("无权限操作该任务", exception.getMessage());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void deleteTaskRemovesOnlyTheOwnedTask() {
        Task ownTask = new Task();
        ownTask.setId(4L);
        ownTask.setOwnerMemberId(12L);
        when(taskRepository.findById(4L)).thenReturn(java.util.Optional.of(ownTask));

        taskService.deleteTask(4L, 12L);

        verify(taskRepository).delete(ownTask);
    }
}
