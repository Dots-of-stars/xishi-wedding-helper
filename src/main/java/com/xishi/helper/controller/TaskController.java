package com.xishi.helper.controller;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.entity.Task;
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
        return taskService.createTask(request);
    }

    @GetMapping
    public List<Task> getTasks(@RequestParam(required = false) String ownerName,
                               @RequestParam(required = false) String status) {
        return taskService.getTasks(ownerName, status);
    }

    @PatchMapping("/{id}/status")
    public Task updateTaskStatus(@PathVariable Long id,
                                 @RequestBody UpdateTaskStatusRequest request) {
        return taskService.updateTaskStatus(id, request);
    }
}