package com.example.demo.repository;

import com.example.demo.model.MovieReelReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovieReelReviewRepository extends JpaRepository<MovieReelReview, Long> {
    List<MovieReelReview> findByCompanyIdAndMovieIdOrderByCreatedAtDescIdDesc(Long companyId, String movieId);
    List<MovieReelReview> findByCompanyIdOrderByCreatedAtDescIdDesc(Long companyId);
}
