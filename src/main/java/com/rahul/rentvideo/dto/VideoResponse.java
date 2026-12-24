package com.rahul.rentvideo.dto;

import com.rahul.rentvideo.entity.Video;

public record VideoResponse(
        Long id,
        String title,
        String director,
        String genre,
        boolean availabilityStatus
) {
    public static VideoResponse from(Video video) {
        return new VideoResponse(
                video.getId(),
                video.getTitle(),
                video.getDirector(),
                video.getGenre(),
                video.isAvailable()
        );
    }
}
