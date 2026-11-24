package com.xishi.helper.controller;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.UpdateTaskRequest;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public Task createTask(@Valid @RequestBody CreateTaskRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return taskService.createTask(
                member.memberId(),
                member.displayName(),
                new CreateTaskRequest(
                        request.title(),
                        member.displayName(),
                        request.dueTime()));
    }

    @GetMapping
    public Object getTasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        if (page != null || size != null) {
            return taskService.getTasksPage(member.memberId(), status, page, size);
        }
        return taskService.getTasks(member.memberId(), status);
    }

    @GetMapping("/count")
    public Map<String, Long> countTasks() {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        long count = taskService.countTasks(member.memberId());
        return Map.of("count", count);
    }

    @PatchMapping("/{id}/status")
    public Task updateTaskStatus(@PathVariable Long id,
                                 @Valid @RequestBody UpdateTaskStatusRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return taskService.updateTaskStatus(id, member.memberId(), request);
    }

    @PutMapping("/{id}")
    public Task updateTask(@PathVariable Long id,
                           @Valid @RequestBody UpdateTaskRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return taskService.updateTask(id, member.memberId(), request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        taskService.deleteTask(id, member.memberId());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
