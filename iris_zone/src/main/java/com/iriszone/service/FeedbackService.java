package com.iriszone.service;

import com.iriszone.entity.Feedback;
import com.iriszone.exception.AppException;
import com.iriszone.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedbackService {
    private final FeedbackRepository feedbacks;

    public FeedbackService(FeedbackRepository feedbacks) {
        this.feedbacks = feedbacks;
    }

    @Transactional
    public void toggleReviewed(Long id) {
        Feedback feedback = feedbacks.findById(id)
                .orElseThrow(() -> new AppException("feedback.notFound", "Feedback not found"));
        feedback.setReviewed(!feedback.isReviewed());
        feedbacks.save(feedback);
    }
}