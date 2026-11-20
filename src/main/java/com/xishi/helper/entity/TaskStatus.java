package com.xishi.helper.entity;

import java.util.Locale;

public enum TaskStatus {
    TODO,
    DOING,
    DONE;

    public static TaskStatus from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("任务状态不能为空");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("任务状态必须为 TODO、DOING 或 DONE");
        }
    }
}
