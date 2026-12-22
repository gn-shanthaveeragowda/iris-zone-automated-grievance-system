package com.iriszone.service;

import com.iriszone.dto.ComplaintSubmissionRequest;
import com.iriszone.entity.Complaint;
import com.iriszone.entity.ComplaintSource;
import com.iriszone.entity.Ward;
import com.iriszone.repository.ComplaintRepository;
import com.iriszone.repository.ComplaintStatusHistoryRepository;
import com.iriszone.repository.CouncillorRepository;
import com.iriszone.util.ComplaintIdGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ComplaintServiceTest {

        @Test
        void submit_fileUpload_withoutGps_keepsCoordinatesEmptyAndAssignsSelectedWard() {
                ComplaintRepository complaints = mock(ComplaintRepository.class);
                ComplaintStatusHistoryRepository history = mock(ComplaintStatusHistoryRepository.class);
                CouncillorRepository councillors = mock(CouncillorRepository.class);
                AIService ai = mock(AIService.class);
                WardService wards = mock(WardService.class);
                FileStorageService files = mock(FileStorageService.class);
                ComplaintIdGenerator ids = mock(ComplaintIdGenerator.class);
                ComplaintService service = new ComplaintService(complaints, history, councillors, ai, wards, files, ids);
        service.setVerificationPolicy(VerificationPolicy.manualReviewFallback()); // these tests cover routing, not AI policy

                ComplaintSubmissionRequest request = new ComplaintSubmissionRequest();
                request.setCitizenName("Ravi Kumar");
                request.setCitizenPhone("9876543210");
                request.setComplaintSource(ComplaintSource.FILE_UPLOAD);
                request.setWardId(1L);
                request.setEvidence(mock(MultipartFile.class));

                Ward ward = new Ward();
                ward.setWardNumber("12");
                ward.setWardName("Central");
                ward.setLatitude(13.0);
                ward.setLongitude(77.7);
                when(ai.isConfigured()).thenReturn(false);
                when(wards.findById(1L)).thenReturn(Optional.of(ward));
                when(files.saveComplaint(any())).thenReturn("/uploads/complaints/evidence.jpg");
                when(ai.buildFormalComplaintLetter(any(), any(), any(), any(), any(), any()))
                                .thenReturn("Fallback formal complaint");
                when(ids.generate()).thenReturn("IRIS-123456");

                service.submit(request);

                var savedComplaint = org.mockito.ArgumentCaptor.forClass(Complaint.class);
                verify(complaints).save(savedComplaint.capture());
                assertThat(savedComplaint.getValue().getLatitude()).isNull();
                assertThat(savedComplaint.getValue().getLongitude()).isNull();
                assertThat(savedComplaint.getValue().getWard()).isSameAs(ward);
        }

    @Test
    void submit_generatesLetterWhenWardAndCouncillorAreUnassigned() {
        ComplaintRepository complaints = mock(ComplaintRepository.class);
        ComplaintStatusHistoryRepository history = mock(ComplaintStatusHistoryRepository.class);
        CouncillorRepository councillors = mock(CouncillorRepository.class);
        AIService ai = mock(AIService.class);
        WardService wards = mock(WardService.class);
        FileStorageService files = mock(FileStorageService.class);
        ComplaintIdGenerator ids = mock(ComplaintIdGenerator.class);
        ComplaintService service = new ComplaintService(complaints, history, councillors, ai, wards, files, ids);
        service.setVerificationPolicy(VerificationPolicy.manualReviewFallback()); // these tests cover routing, not AI policy

        ComplaintSubmissionRequest request = new ComplaintSubmissionRequest();
        request.setCitizenName("Ravi Kumar");
        request.setCitizenPhone("9876543210");
        request.setLatitude(12.9);
        request.setLongitude(77.6);
        request.setEvidence(mock(MultipartFile.class));

        when(ai.isConfigured()).thenReturn(false);
        when(wards.nearest(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(files.saveComplaint(any())).thenReturn("/uploads/complaints/evidence.jpg");
        when(ai.buildFormalComplaintLetter(any(), any(), any(), any(), any(), any()))
                .thenReturn("Fallback formal complaint");
        when(ids.generate()).thenReturn("IRIS-123456");

        service.submit(request);

        verify(ai).generateProfessionalComplaint(
                "", "PENDING_REVIEW", "12.9, 77.6", "Ravi Kumar", null, "9876543210");
        verify(ai).buildFormalComplaintLetter(
                "PENDING_REVIEW", "", "UNASSESSED", "Ravi Kumar", null, "9876543210");
        var savedComplaint = org.mockito.ArgumentCaptor.forClass(Complaint.class);
        verify(complaints).save(savedComplaint.capture());
        assertThat(savedComplaint.getValue().getCouncillor()).isNull();
        assertThat(savedComplaint.getValue().getWard()).isNull();
        assertThat(savedComplaint.getValue().getLatitude()).isEqualTo(12.9);
        assertThat(savedComplaint.getValue().getLongitude()).isEqualTo(77.6);
        assertThat(savedComplaint.getValue().getAiGeneratedComplaint()).isEqualTo("Fallback formal complaint");
    }
}
