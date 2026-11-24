package com.xishi.helper.service;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.TaskPageResponse;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.dto.UpdateTaskRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.entity.TaskStatus;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.TaskRepository;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final FamilyActivityService activityService;

    public TaskService(
            TaskRepository taskRepository,
            FamilyActivityService activityService) {
        this.taskRepository = taskRepository;
        this.activityService = activityService;
    }

    @Transactional
    public Task createTask(Long ownerMemberId, String ownerName, CreateTaskRequest request) {
        if (ownerMemberId == null) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
        if (ownerName == null || ownerName.isBlank()) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
        String title = normalizeTitle(request == null ? null : request.title());
        Task task = new Task();
        task.setTitle(title);
        task.setOwnerMemberId(ownerMemberId);
        task.setOwnerName(ownerName.trim());
        task.setStatus(TaskStatus.TODO.name());
        task.setCreatedAt(LocalDateTime.now());
        task.setDueTime(request == null ? null : request.dueTime());
        Task saved = taskRepository.save(task);
        activityService.record(
                ownerMemberId,
                ownerName,
                "TASK_CREATED",
                "创建任务「" + saved.getTitle() + "」");
        return saved;
    }

    @Tool(name = "createTask", description = "为当前登录用户创建一个新任务，需要任务标题")
    public Task createTask(
            @ToolParam(description = "任务标题") String title,
            ToolContext toolContext) {
        return createTask(
                currentMemberId(toolContext),
                currentDisplayName(toolContext),
                new CreateTaskRequest(title, currentDisplayName(toolContext)));
    }

    @Tool(name = "getTasks", description = "查询当前登录用户的任务列表，可按任务状态过滤")
    public List<Task> getTasksForCurrentUser(
            @ToolParam(required = false, description = "任务状态，可选") String status,
            ToolContext toolContext) {
        return getTasks(currentMemberId(toolContext), status);
    }

    public List<Task> getTasks(Long ownerMemberId, String status) {
        if (ownerMemberId == null) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
        if (status != null && !status.isBlank()) {
            return taskRepository.findByOwnerMemberIdAndStatus(
                    ownerMemberId,
                    normalizeStatus(status));
        }
        return taskRepository.findByOwnerMemberId(ownerMemberId);
    }

    public long countTasks(Long ownerMemberId) {
        if (ownerMemberId == null) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
        return taskRepository.countByOwnerMemberId(ownerMemberId);
    }

    public TaskPageResponse getTasksPage(
            Long ownerMemberId,
            String status,
            Integer page,
            Integer size) {
        if (ownerMemberId == null) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? 20 : size;
        if (pageNumber < 0) {
            throw new BusinessException(400, "页码不能小于 0");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw new BusinessException(400, "每页数量必须在 1 到 100 之间");
        }

        PageRequest pageRequest = PageRequest.of(pageNumber, pageSize);
        Page<Task> tasks = status == null || status.isBlank()
                ? taskRepository.findByOwnerMemberId(ownerMemberId, pageRequest)
                : taskRepository.findByOwnerMemberIdAndStatus(
                        ownerMemberId,
                        normalizeStatus(status),
                        pageRequest);
        return new TaskPageResponse(
                tasks.getContent(),
                tasks.getTotalElements(),
                tasks.getNumber(),
                tasks.getSize(),
                tasks.getTotalPages(),
                tasks.hasNext());
    }

    @Transactional
    public Task updateTask(Long id, Long ownerMemberId, UpdateTaskRequest request) {
        Task task = requireOwnedTask(id, ownerMemberId);
        task.setTitle(normalizeTitle(request == null ? null : request.title()));
        task.setDueTime(request == null ? null : request.dueTime());
        Task saved = taskRepository.save(task);
        activityService.record(
                ownerMemberId,
                saved.getOwnerName(),
                "TASK_UPDATED",
                "更新了任务「" + saved.getTitle() + "」");
        return saved;
    }

    @Transactional
    public Task updateTaskStatus(Long id, Long ownerMemberId, UpdateTaskStatusRequest request) {
        Task task = requireOwnedTask(id, ownerMemberId);
        String previousStatus = task.getStatus();
        String nextStatus = normalizeStatus(request == null ? null : request.status());
        task.setStatus(nextStatus);
        Task saved = taskRepository.save(task);
        if (!nextStatus.equals(previousStatus)) {
            String action = "DONE".equals(nextStatus) ? "TASK_COMPLETED" : "TASK_STATUS_UPDATED";
            String summary = "DONE".equals(nextStatus)
                    ? "完成了任务「" + saved.getTitle() + "」"
                    : "将任务「" + saved.getTitle() + "」更新为 " + nextStatus;
            activityService.record(ownerMemberId, saved.getOwnerName(), action, summary);
        }
        return saved;
    }

    @Transactional
    public void deleteTask(Long id, Long ownerMemberId) {
        Task task = requireOwnedTask(id, ownerMemberId);
        activityService.record(
                ownerMemberId,
                task.getOwnerName(),
                "TASK_DELETED",
                "删除了任务「" + task.getTitle() + "」");
        taskRepository.delete(task);
    }

    @Tool(name = "updateTaskStatus", description = "更新当前登录用户所拥有任务的状态。如果不知道任务 ID，请先调用 getTasks 查询。")
    public Task updateTaskStatusForCurrentUser(
            @ToolParam(description = "任务 ID") Long id,
            @ToolParam(description = "新的任务状态") String status,
            ToolContext toolContext) {
        return updateTaskStatus(
                id,
                currentMemberId(toolContext),
                new UpdateTaskStatusRequest(status));
    }

    @Tool(name = "deleteTask", description = "删除当前登录用户所拥有的指定任务。")
    public void deleteTaskForCurrentUser(
            @ToolParam(description = "任务 ID") Long id,
            ToolContext toolContext) {
        deleteTask(id, currentMemberId(toolContext));
    }

    private Task requireOwnedTask(Long id, Long ownerMemberId) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "任务不存在"));
        if (ownerMemberId == null || !ownerMemberId.equals(task.getOwnerMemberId())) {
            throw new BusinessException(403, "无权限操作该任务");
        }
        return task;
    }

    private String normalizeTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new BusinessException(400, "任务标题不能为空");
        }
        String normalized = title.trim();
        if (normalized.length() > 255) {
            throw new BusinessException(400, "任务标题不能超过 255 个字符");
        }
        return normalized;
    }

    private String normalizeStatus(String status) {
        try {
            return TaskStatus.from(status).name();
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(400, exception.getMessage());
        }
    }

    private Long currentMemberId(ToolContext toolContext) {
        Object memberId = toolContext == null || toolContext.getContext() == null
                ? null
                : toolContext.getContext().get("member_id");
        if (memberId instanceof Number number) {
            return number.longValue();
        }
        throw new BusinessException(401, "无法确认当前用户身份");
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
