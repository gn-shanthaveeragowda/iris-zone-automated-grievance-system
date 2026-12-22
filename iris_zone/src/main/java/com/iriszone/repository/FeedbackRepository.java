package com.iriszone.repository;

import com.iriszone.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findAllByOrderByCreatedAtDesc();

    @Query("select avg(f.rating) from Feedback f")
    Double averageRating();

    long countByCategory(String category);

    long countByReviewedTrue();

    long countByReviewedFalse();
}
