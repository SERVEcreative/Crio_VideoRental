package com.rahul.rentvideo.dto;

public record LoginResponse(
        String message,
        UserResponse user
) {
}
