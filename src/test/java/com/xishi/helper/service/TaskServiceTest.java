package com.xishi.helper.service;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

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
                new CreateTaskRequest("确认接亲车队", "二哥", dueTime));

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task saved = captor.getValue();

        assertEquals(101L, result.getId());
        assertEquals("确认接亲车队", saved.getTitle());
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

        when(taskRepository.findByOwnerName("二哥")).thenReturn(List.of(ownTask));

        List<Task> result = taskService.getTasks("二哥", null);

        assertEquals(1, result.size());
        assertSame(ownTask, result.get(0));
        verify(taskRepository).findByOwnerName("二哥");
        verify(taskRepository, never()).findAll();
        verify(taskRepository, never()).findByStatus(any());
    }
}
