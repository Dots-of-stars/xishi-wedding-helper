package com.xishi.helper.dto;

import com.xishi.helper.entity.Task;

import java.util.List;

public record TaskPageResponse(
        List<Task> content,
        long total,
        int page,
        int size,
        int totalPages,
        boolean hasNext
) {
}
