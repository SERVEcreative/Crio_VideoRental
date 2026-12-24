package com.rahul.rentvideo.service;

import com.rahul.rentvideo.dto.RentalResponse;
import com.rahul.rentvideo.entity.Rental;
import com.rahul.rentvideo.entity.Role;
import com.rahul.rentvideo.entity.User;
import com.rahul.rentvideo.entity.Video;
import com.rahul.rentvideo.exception.ConflictException;
import com.rahul.rentvideo.exception.ResourceNotFoundException;
import com.rahul.rentvideo.repository.RentalRepository;
import com.rahul.rentvideo.repository.UserRepository;
import com.rahul.rentvideo.repository.VideoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class RentalService {

    private static final int MAX_ACTIVE_RENTALS = 2;

    private final RentalRepository rentalRepository;
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;

    public RentalService(RentalRepository rentalRepository,
                         VideoRepository videoRepository,
                         UserRepository userRepository) {
        this.rentalRepository = rentalRepository;
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public RentalResponse rentVideo(Long videoId, String userEmail) {
        User user = findUserByEmail(userEmail);
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("No video found for id " + videoId));

        long activeRentals = rentalRepository.countByUserIdAndReturnedAtIsNull(user.getId());
        if (activeRentals >= MAX_ACTIVE_RENTALS) {
            throw new ConflictException("You can have at most " + MAX_ACTIVE_RENTALS + " active rentals at a time");
        }

        if (!video.isAvailable()) {
            throw new ConflictException("Video with id " + videoId + " is currently not available for rent");
        }

        if (rentalRepository.findByVideoIdAndReturnedAtIsNull(videoId).isPresent()) {
            throw new ConflictException("Video with id " + videoId + " is already rented");
        }

        video.setAvailable(false);
        videoRepository.save(video);

        Rental rental = new Rental(user, video, Instant.now());
        return RentalResponse.from(rentalRepository.save(rental));
    }

    @Transactional
    public RentalResponse returnVideo(Long videoId, String userEmail) {
        User user = findUserByEmail(userEmail);
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("No video found for id " + videoId));

        Rental activeRental = rentalRepository.findByVideoIdAndReturnedAtIsNull(videoId)
                .orElseThrow(() -> new ConflictException("No active rental found for video id " + videoId));

        boolean isOwner = activeRental.getUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only return videos that you have rented");
        }

        activeRental.setReturnedAt(Instant.now());
        video.setAvailable(true);
        videoRepository.save(video);

        return RentalResponse.from(rentalRepository.save(activeRental));
    }

    @Transactional(readOnly = true)
    public List<RentalResponse> getMyRentals(String userEmail) {
        String normalizedEmail = normalizeEmail(userEmail);
        return rentalRepository.findByUserEmailOrderByRentedAtDesc(normalizedEmail)
                .stream()
                .map(RentalResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RentalResponse> getAllRentals() {
        return rentalRepository.findAllByOrderByRentedAtDesc()
                .stream()
                .map(RentalResponse::from)
                .toList();
    }

    private User findUserByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);
        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
