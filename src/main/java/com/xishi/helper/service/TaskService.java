package com.xishi.helper.service;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.TaskRepository;
import org.springframework.ai.chat.model.ToolContext;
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
        task.setDueTime(request.dueTime());
        return taskRepository.save(task);
    }

    @Tool(name = "createTask", description = "为当前登录用户创建一个新任务，需要任务标题")
    public Task createTask(
            @ToolParam(description = "任务标题") String title,
            ToolContext toolContext) {
        String ownerName = currentDisplayName(toolContext);
        return createTask(new CreateTaskRequest(title, ownerName));
    }

    @Tool(name = "getTasks", description = "查询当前登录用户的任务列表，可按任务状态过滤")
    public List<Task> getTasksForCurrentUser(
            @ToolParam(required = false, description = "任务状态，可选") String status,
            ToolContext toolContext) {
        return getTasks(currentDisplayName(toolContext), status);
    }

    public Task getTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "任务不存在"));
    }

    public List<Task> getTasks(String ownerName, String status) {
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
                .orElseThrow(() -> new BusinessException(404, "任务不存在"));
        task.setStatus(request.status());
        return taskRepository.save(task);
    }

    @Tool(name = "updateTaskStatus", description = "更新当前登录用户所拥有任务的状态。如果不知道任务 ID，请先调用 getTasks 查询。")
    public Task updateTaskStatusForCurrentUser(
            @ToolParam(description = "任务 ID") Long id,
            @ToolParam(description = "新的任务状态") String status,
            ToolContext toolContext) {
        requireOwnedTask(id, currentDisplayName(toolContext));
        return updateTaskStatus(id, new UpdateTaskStatusRequest(status));
    }

    @Tool(name = "deleteTask", description = "删除当前登录用户所拥有的指定任务。")
    public void deleteTaskForCurrentUser(
            @ToolParam(description = "任务 ID") Long id,
            ToolContext toolContext) {
        Task task = requireOwnedTask(id, currentDisplayName(toolContext));
        taskRepository.delete(task);
    }

    private Task requireOwnedTask(Long id, String displayName) {
        Task task = getTask(id);
        if (!displayName.equals(task.getOwnerName())) {
            throw new BusinessException(403, "无权限操作该任务");
        }
        return task;
    }

    private String currentDisplayName(ToolContext toolContext) {
        Object displayName = toolContext == null || toolContext.getContext() == null
                ? null
                : toolContext.getContext().get("display_name");
        if (displayName == null || displayName.toString().isBlank()) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
        return displayName.toString();
    }
}
