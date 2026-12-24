package com.rahul.rentvideo.controller;

import com.rahul.rentvideo.dto.RentalResponse;
import com.rahul.rentvideo.service.RentalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RentalController {

    private final RentalService rentalService;

    public RentalController(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @PostMapping("/videos/{videoId}/rent")
    public ResponseEntity<RentalResponse> rentVideo(@PathVariable Long videoId, Authentication authentication) {
        RentalResponse rental = rentalService.rentVideo(videoId, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(rental);
    }

    @PostMapping("/videos/{videoId}/return")
    public ResponseEntity<RentalResponse> returnVideo(@PathVariable Long videoId, Authentication authentication) {
        return ResponseEntity.ok(rentalService.returnVideo(videoId, authentication.getName()));
    }

    @GetMapping("/rentals/my")
    public ResponseEntity<List<RentalResponse>> getMyRentals(Authentication authentication) {
        return ResponseEntity.ok(rentalService.getMyRentals(authentication.getName()));
    }

    @GetMapping("/rentals")
    public ResponseEntity<List<RentalResponse>> getAllRentals() {
        return ResponseEntity.ok(rentalService.getAllRentals());
    }
}
