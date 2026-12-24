package com.rahul.rentvideo.service;

import com.rahul.rentvideo.dto.VideoRequest;
import com.rahul.rentvideo.dto.VideoResponse;
import com.rahul.rentvideo.entity.Video;
import com.rahul.rentvideo.exception.ConflictException;
import com.rahul.rentvideo.exception.ResourceNotFoundException;
import com.rahul.rentvideo.repository.RentalRepository;
import com.rahul.rentvideo.repository.VideoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VideoService {

    private final VideoRepository repo;
    private final RentalRepository rentalRepository;

    public VideoService(VideoRepository repo, RentalRepository rentalRepository) {
        this.repo = repo;
        this.rentalRepository = rentalRepository;
    }

    @Transactional(readOnly = true)
    public List<VideoResponse> listAvailable() {
        return repo.findByAvailableTrue().stream().map(VideoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<VideoResponse> listAll() {
        return repo.findAll().stream().map(VideoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public VideoResponse fetchOne(Long videoId) {
        return VideoResponse.from(loadOrFail(videoId));
    }

    @Transactional
    public VideoResponse addVideo(VideoRequest input) {
        boolean isAvailable = input.availabilityStatus() == null || input.availabilityStatus();
        Video entity = new Video(
                input.title().trim(),
                input.director().trim(),
                input.genre().trim(),
                isAvailable
        );
        return VideoResponse.from(repo.save(entity));
    }

    @Transactional
    public VideoResponse modifyVideo(Long videoId, VideoRequest input) {
        Video existing = loadOrFail(videoId);
        existing.setTitle(input.title().trim());
        existing.setDirector(input.director().trim());
        existing.setGenre(input.genre().trim());
        if (input.availabilityStatus() != null) {
            existing.setAvailable(input.availabilityStatus());
        }
        return VideoResponse.from(repo.save(existing));
    }

    @Transactional
    public void removeVideo(Long videoId) {
        Video existing = loadOrFail(videoId);
        if (rentalRepository.existsByVideoId(videoId)) {
            throw new ConflictException("Cannot delete video with id " + videoId + " because it has rental records");
        }
        repo.delete(existing);
    }

    private Video loadOrFail(Long videoId) {
        return repo.findById(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("No video found for id " + videoId));
    }
}
