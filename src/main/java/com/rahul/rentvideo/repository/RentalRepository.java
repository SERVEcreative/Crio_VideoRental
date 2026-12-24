package com.rahul.rentvideo.repository;

import com.rahul.rentvideo.entity.Rental;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RentalRepository extends JpaRepository<Rental, Long> {

    Optional<Rental> findByVideoIdAndReturnedAtIsNull(Long videoId);

    List<Rental> findByUserEmailOrderByRentedAtDesc(String email);

    List<Rental> findAllByOrderByRentedAtDesc();

    boolean existsByVideoId(Long videoId);

    long countByUserIdAndReturnedAtIsNull(Long userId);
}
