package com.iriszone.service;

import com.iriszone.dto.AIResult;
import com.iriszone.dto.ComplaintSubmissionRequest;
import com.iriszone.entity.Complaint;
import com.iriszone.entity.ComplaintSource;
import com.iriszone.entity.Ward;
import com.iriszone.exception.AppException;
import com.iriszone.repository.ComplaintRepository;
import com.iriszone.repository.ComplaintStatusHistoryRepository;
import com.iriszone.repository.CouncillorRepository;
import com.iriszone.util.ComplaintIdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;

/** Verifies that rejected / unverified evidence can never become a stored complaint. */
class ComplaintVerificationFlowTest {
    ComplaintRepository complaints = mock(ComplaintRepository.class);
    ComplaintStatusHistoryRepository history = mock(ComplaintStatusHistoryRepository.class);
    CouncillorRepository councillors = mock(CouncillorRepository.class);
    AIService ai = mock(AIService.class);
    WardService wards = mock(WardService.class);
    FileStorageService files = mock(FileStorageService.class);
    ComplaintIdGenerator ids = mock(ComplaintIdGenerator.class);
    ComplaintService service;

    @BeforeEach
    void setUp() {
        service = new ComplaintService(complaints, history, councillors, ai, wards, files, ids); // default policy = fail-closed
        when(ai.isConfigured()).thenReturn(true);
        when(files.saveComplaint(any())).thenReturn("/uploads/complaints/e.jpg");
        when(ids.generate()).thenReturn("IRIS-1");
        when(wards.nearest(anyDouble(), anyDouble())).thenReturn(Optional.empty());
    }

    private ComplaintSubmissionRequest cameraRequest() {
        ComplaintSubmissionRequest r = new ComplaintSubmissionRequest();
        r.setCitizenName("Ravi Kumar");
        r.setCitizenPhone("9876543210");
        r.setLatitude(12.9);
        r.setLongitude(77.6);
        r.setEvidence(mock(MultipartFile.class));
        return r;
    }

    private void assertNothingStored() {
        verify(files, never()).saveComplaint(any());
        verify(complaints, never()).save(any());
        verify(history, never()).save(any());
    }

    @Test
    void notCivicImage_isRejected_andNothingIsStored() {
        AIResult rejected = new AIResult(false, null, "selfie", null, 0.97, "Selfie.", VerificationPolicy.REJECTED_NOT_CIVIC);
        when(ai.verify(any(MultipartFile.class))).thenReturn(rejected);

        assertThatThrownBy(() -> service.submit(cameraRequest())).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("complaint.image.unsupported"));
        assertNothingStored();
        verify(ai, never()).generateProfessionalComplaint(any(), any(), any(), any(), any(), any());
    }

    @Test
    void unverifiedImage_isRejectedWithRetryMessage_andNothingIsStored() {
        when(ai.verify(any(MultipartFile.class)))
                .thenReturn(new AIResult(false, null, "blurry", null, 0.4, "Blurry.", VerificationPolicy.REJECTED_UNVERIFIED));
        assertThatThrownBy(() -> service.submit(cameraRequest())).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("complaint.image.unverified"));
        assertNothingStored();
    }

    @Test
    void aiFailure_failsClosed_insteadOfRoutingToManualReview() {
        when(ai.verify(any(MultipartFile.class))).thenThrow(new AppException("ai.verification.unavailable", "down"));
        assertThatThrownBy(() -> service.submit(cameraRequest())).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("ai.verification.unavailable"));
        assertNothingStored();
    }

    @Test
    void aiNotConfigured_failsClosed() {
        when(ai.isConfigured()).thenReturn(false);
        assertThatThrownBy(() -> service.submit(cameraRequest())).isInstanceOf(AppException.class)
                .satisfies(e -> assertThat(((AppException) e).getMessageKey()).isEqualTo("ai.verification.notConfigured"));
        assertNothingStored();
    }

    @Test
    void invalidFile_isRejectedBeforeAnyAiCall() {
        doThrow(new AppException("upload.invalidType", "bad")).when(files).validateImage(any());
        assertThatThrownBy(() -> service.submit(cameraRequest())).isInstanceOf(AppException.class);
        verify(ai, never()).verify(any(MultipartFile.class));
        assertNothingStored();
    }

    @Test
    void acceptedImage_createsComplaint_withVerifiedFlagAndCategory() {
        when(ai.verify(any(MultipartFile.class)))
                .thenReturn(new AIResult(true, "Pothole", "A pothole.", "MEDIUM", 0.94, "Clear.", VerificationPolicy.ACCEPTED));
        when(ai.generateProfessionalComplaint(any(), any(), any(), any(), any(), any())).thenReturn("Letter");

        service.submit(cameraRequest());

        ArgumentCaptor<Complaint> saved = ArgumentCaptor.forClass(Complaint.class);
        verify(complaints).save(saved.capture());
        assertThat(saved.getValue().isAiVerified()).isTrue();
        assertThat(saved.getValue().getAiCategory()).isEqualTo("Pothole");
        assertThat(saved.getValue().getSeverity()).isEqualTo("MEDIUM");
    }

    @Test
    void fileUpload_withoutGps_isStillAccepted_whenAiAccepts() {
        ComplaintSubmissionRequest r = new ComplaintSubmissionRequest();
        r.setCitizenName("Ravi Kumar");
        r.setCitizenPhone("9876543210");
        r.setComplaintSource(ComplaintSource.FILE_UPLOAD);
        r.setWardId(1L);
        r.setEvidence(mock(MultipartFile.class));
        Ward ward = new Ward();
        ward.setWardNumber("12");
        ward.setWardName("Central");
        when(wards.findById(1L)).thenReturn(Optional.of(ward));
        when(ai.verify(any(MultipartFile.class)))
                .thenReturn(new AIResult(true, "Garbage Accumulation", "Waste.", "HIGH", 0.9, "Clear.", VerificationPolicy.ACCEPTED));
        when(ai.generateProfessionalComplaint(any(), any(), any(), any(), any(), any())).thenReturn("Letter");

        service.submit(r);

        ArgumentCaptor<Complaint> saved = ArgumentCaptor.forClass(Complaint.class);
        verify(complaints).save(saved.capture());
        assertThat(saved.getValue().getLatitude()).isNull();
        assertThat(saved.getValue().getWard()).isSameAs(ward);
    }
}
