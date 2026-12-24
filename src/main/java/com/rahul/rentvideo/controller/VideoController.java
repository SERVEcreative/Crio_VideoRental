package com.rahul.rentvideo.controller;

import com.rahul.rentvideo.dto.VideoRequest;
import com.rahul.rentvideo.dto.VideoResponse;
import com.rahul.rentvideo.service.VideoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @GetMapping
    public ResponseEntity<List<VideoResponse>> getAvailableVideos() {
        return ResponseEntity.ok(videoService.listAvailable());
    }

    @GetMapping("/all")
    public ResponseEntity<List<VideoResponse>> getAllVideos() {
        return ResponseEntity.ok(videoService.listAll());
    }

    @GetMapping("/{videoId}")
    public ResponseEntity<VideoResponse> getVideoById(@PathVariable Long videoId) {
        return ResponseEntity.ok(videoService.fetchOne(videoId));
    }

    @PostMapping
    public ResponseEntity<VideoResponse> createVideo(@Valid @RequestBody VideoRequest request) {
        VideoResponse created = videoService.addVideo(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{videoId}")
    public ResponseEntity<VideoResponse> updateVideo(@PathVariable Long videoId,
                                                     @Valid @RequestBody VideoRequest request) {
        return ResponseEntity.ok(videoService.modifyVideo(videoId, request));
    }

    @DeleteMapping("/{videoId}")
    public ResponseEntity<Void> deleteVideo(@PathVariable Long videoId) {
        videoService.removeVideo(videoId);
        return ResponseEntity.noContent().build();
    }
}
