package com.xishi.helper.controller;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.security.AuthenticatedMember;
import com.xishi.helper.security.SecurityUtils;
import com.xishi.helper.service.TaskService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public Task createTask(@RequestBody CreateTaskRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return taskService.createTask(new CreateTaskRequest(
                request.title(),
                member.displayName(),
                request.dueTime()));
    }

    @GetMapping
    public List<Task> getTasks(@RequestParam(required = false) String status) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        return taskService.getTasks(member.displayName(), status);
    }

    @PatchMapping("/{id}/status")
    public Task updateTaskStatus(@PathVariable Long id,
                                 @RequestBody UpdateTaskStatusRequest request) {
        AuthenticatedMember member = SecurityUtils.requireCurrentMember();
        Task task = taskService.getTask(id);
        if (!member.displayName().equals(task.getOwnerName())) {
            throw new BusinessException(403, "无权限操作该任务");
        }
        return taskService.updateTaskStatus(id, request);
    }
}
