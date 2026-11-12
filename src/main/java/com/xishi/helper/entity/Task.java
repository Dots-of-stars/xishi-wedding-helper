package com.xishi.helper.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 婚礼筹备任务实体，映射数据库表 {@code task}。
 *
 * <p>字段与建表语句 {@code V1__init.sql} 一一对应，长度约束保持一致，并通过 Bean Validation 注解做基础校验。</p>
 */
@Entity
@Table(name = "task")
public class Task {

    /** 主键，数据库自增生成 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 任务标题，必填，最长 255 个字符 */
    @NotBlank(message = "任务标题不能为空")
    @Size(max = 255, message = "任务标题不能超过 255 个字符")
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    /** 任务负责人姓名，必填，最长 50 个字符 */
    @NotBlank(message = "负责人姓名不能为空")
    @Size(max = 50, message = "负责人姓名不能超过 50 个字符")
    @Column(name = "owner_name", nullable = false, length = 50)
    private String ownerName;

    /** 任务归属成员 ID，权限判断只使用该字段 */
    @Column(name = "owner_member_id")
    private Long ownerMemberId;

    /** 任务状态，自由文本，最长 20 个字符；创建时默认 {@code TODO} */
    @Size(max = 20, message = "任务状态不能超过 20 个字符")
    @Column(name = "status", length = 20)
    private String status;

    /** 创建时间，创建任务时由服务端填充 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 任务截止时间，用于个人倒计时提醒 */
    @Column(name = "due_time")
    private LocalDateTime dueTime;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public Long getOwnerMemberId() { return ownerMemberId; }
    public void setOwnerMemberId(Long ownerMemberId) { this.ownerMemberId = ownerMemberId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getDueTime() { return dueTime; }
    public void setDueTime(LocalDateTime dueTime) { this.dueTime = dueTime; }
}
