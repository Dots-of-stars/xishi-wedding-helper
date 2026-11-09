package com.xishi.helper.dto;

public record CreateTaskRequest(
        String title,
        String ownerName
) {}