package com.rahul.rentvideo.dto;

import com.rahul.rentvideo.entity.Rental;

import java.time.Instant;

public record RentalResponse(
        Long id,
        Long videoId,
        String videoTitle,
        Long userId,
        String userEmail,
        Instant rentedAt,
        Instant returnedAt,
        boolean active
) {
    public static RentalResponse from(Rental rental) {
        return new RentalResponse(
                rental.getId(),
                rental.getVideo().getId(),
                rental.getVideo().getTitle(),
                rental.getUser().getId(),
                rental.getUser().getEmail(),
                rental.getRentedAt(),
                rental.getReturnedAt(),
                rental.isActive()
        );
    }
}
