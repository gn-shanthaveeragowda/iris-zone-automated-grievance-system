package com.iriszone.service;

import com.iriszone.entity.Feedback;
import com.iriszone.repository.FeedbackRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedbackServiceTest {

    @Test
    void toggleReviewed_persistsBothReviewedStates() {
        FeedbackRepository feedbacks = mock(FeedbackRepository.class);
        FeedbackService service = new FeedbackService(feedbacks);
        Feedback feedback = new Feedback();
        feedback.setId(17L);
        when(feedbacks.findById(17L)).thenReturn(Optional.of(feedback));

        service.toggleReviewed(17L);
        assertThat(feedback.isReviewed()).isTrue();
        verify(feedbacks).save(feedback);

        service.toggleReviewed(17L);
        assertThat(feedback.isReviewed()).isFalse();
        verify(feedbacks, org.mockito.Mockito.times(2)).save(feedback);
    }
}