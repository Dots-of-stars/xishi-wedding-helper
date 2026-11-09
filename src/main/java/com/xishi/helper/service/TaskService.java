package com.xishi.helper.service;

import com.xishi.helper.dto.CreateTaskRequest;
import com.xishi.helper.dto.UpdateTaskStatusRequest;
import com.xishi.helper.entity.Task;
import com.xishi.helper.repository.TaskRepository;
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
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        task.setStatus(request.status());
        return taskRepository.save(task);
    }
}