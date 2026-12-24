package com.rahul.rentvideo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VideoRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Director is required")
        @Size(max = 150, message = "Director must be at most 150 characters")
        String director,

        @NotBlank(message = "Genre is required")
        @Size(max = 100, message = "Genre must be at most 100 characters")
        String genre,

        Boolean availabilityStatus
) {
}
