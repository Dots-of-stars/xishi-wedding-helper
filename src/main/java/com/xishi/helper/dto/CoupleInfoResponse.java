package com.xishi.helper.dto;

public record CoupleInfoResponse(
        String groomName,
        String brideName,
        long groomCount,
        long brideCount
) {
}
