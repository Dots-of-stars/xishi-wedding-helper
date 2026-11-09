package com.xishi.helper.service;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.repository.TaskRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TaskService {
    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Task createTask(CreateTaskRequest request) {
        Task task = new Task();
        task.setTitle(request.title());
        task.setOwnerName(request.ownerName());
        task.setStatus("TODO"); // 默认状态
        task.setCreatedAt(LocalDateTime.now());
        return taskRepository.save(task);
    }

    @Tool(name = "createTask", description = "创建一个新任务，需要任务标题和负责人姓名")
    public Task createTask(
            @ToolParam(description = "任务标题") String title,
            @ToolParam(description = "任务负责人姓名") String ownerName) {
        return createTask(new CreateTaskRequest(title, ownerName));
    }

    @Tool(name = "getTasks", description = "查询任务列表，可按负责人姓名和状态过滤，两个条件都是可选的")
    public List<Task> getTasks(
            @ToolParam(required = false, description = "任务负责人的名字，可选") String ownerName,
            @ToolParam(required = false, description = "任务状态，可选") String status) {
        if (ownerName != null && status != null) {
            return taskRepository.findByOwnerNameAndStatus(ownerName, status);
        } else if (ownerName != null) {
            return taskRepository.findByOwnerName(ownerName);
        } else if (status != null) {
            return taskRepository.findByStatus(status);
        }
        return taskRepository.findAll();
    }

    public Task updateTaskStatus(Long id, UpdateTaskStatusRequest request) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        task.setStatus(request.status());
        return taskRepository.save(task);
    }

    @Tool(name = "updateTaskStatus", description = "更新指定 ID 任务的状态。注意：如果你不知道任务的 ID，请先调用 getTasks 查询任务工具获取 ID，然后再执行更新。")
    public Task updateTaskStatus(
            @ToolParam(description = "任务 ID") Long id,
            @ToolParam(description = "新的任务状态") String status) {
        return updateTaskStatus(id, new UpdateTaskStatusRequest(status));
    }

    @Tool(name = "deleteTask", description = "删除指定 ID 的任务。注意：如果你不知道任务的 ID，请先调用 getTasks 查询任务工具获取 ID，然后再执行删除。")
    public void deleteTask(
            @ToolParam(description = "任务 ID") Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        taskRepository.delete(task);
    }
}