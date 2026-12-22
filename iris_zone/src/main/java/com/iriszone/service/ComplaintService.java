package com.iriszone.service;

import com.iriszone.dto.*;
import com.iriszone.entity.*;
import com.iriszone.exception.AppException;
import com.iriszone.repository.*;
import com.iriszone.util.ComplaintIdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ComplaintService {
    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);
    private final ComplaintRepository complaints;
    private final ComplaintStatusHistoryRepository history;
    private final CouncillorRepository councillors;
    private final AIService ai;
    private final WardService wards;
    private final FileStorageService files;
    private final ComplaintIdGenerator ids;
    // Fail-closed by default: unverified evidence is never accepted. Replaceable via ai.verification.* config.
    private VerificationPolicy policy = VerificationPolicy.defaults();

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setVerificationPolicy(VerificationPolicy policy) {
        this.policy = policy;
    }

    public ComplaintService(ComplaintRepository c, ComplaintStatusHistoryRepository h,
                            CouncillorRepository cr, AIService a, WardService w,
                            FileStorageService f, ComplaintIdGenerator i) {
        complaints = c;
        history = h;
        councillors = cr;
        ai = a;
        wards = w;
        files = f;
        ids = i;
    }

    public List<WardOption> listWardOptions() {
        List<Ward> wardList = wards.findAll();
        List<WardOption> options = new ArrayList<>();
        for (Ward w : wardList) {
            String councillorName = councillors.findFirstByWardAndActiveTrue(w)
                    .map(Councillor::getName)
                    .orElse("Unassigned");
            options.add(new WardOption(w.getId(), w.getWardNumber(), w.getWardName(), councillorName));
        }
        return options;
    }

    @Transactional
    public Complaint submit(ComplaintSubmissionRequest r) {
        boolean kn = "kn".equals(r.getLanguage());
        // Validate the real image bytes (type, size, dimensions) BEFORE spending an AI call or storing anything.
        files.validateImage(r.getEvidence());
        boolean aiVerified = false;
        AIResult result;
        if (ai.isConfigured()) {
            try {
                result = kn ? ai.verify(r.getEvidence(), "kn") : ai.verify(r.getEvidence());
                aiVerified = true;
            } catch (AppException exception) {
                if (policy.isFailClosed()) {
                    // Outage, timeout, quota or unreadable AI reply: do NOT accept unverified evidence.
                    log.warn("AI verification failed; complaint rejected (fail-closed): {}", exception.getMessage());
                    throw exception;
                }
                // Legacy manual-review mode (ai.verification.fail-closed=false): route for councillor review.
                log.warn("AI verification unavailable, complaint routed for manual review: {}", exception.getMessage());
                result = new AIResult(true, "PENDING_REVIEW", kn ? "AI ಪರಿಶೀಲನೆ ಲಭ್ಯವಿರಲಿಲ್ಲ; ಕೌನ್ಸಿಲರ್ ಪರಿಶೀಲನೆ ಅಗತ್ಯ." : "AI verification was unavailable; councillor review is required.", "UNASSESSED");
            }
        } else {
            if (policy.isFailClosed()) {
                throw new AppException("ai.verification.notConfigured",
                        "Image verification is not configured on this server. Please contact the administrator.");
            }
            result = new AIResult(true, "PENDING_REVIEW", kn ? "AI ಪರಿಶೀಲನೆ ಲಭ್ಯವಿಲ್ಲ; ಕೌನ್ಸಿಲರ್ ಪರಿಶೀಲನೆ ಅಗತ್ಯ." : "AI verification is unavailable; councillor review is required.", "UNASSESSED");
        }

        if (!result.isValid()) {
            String invalidReason = result.getReason() != null ? result.getReason()
                    : (result.getDescription() == null ? "" : result.getDescription());
            if (VerificationPolicy.REJECTED_UNVERIFIED.equals(result.getOutcome())) {
                throw new AppException("complaint.image.unverified",
                        "We could not clearly verify a civic issue in this photo. Please retake a clear, close photo that shows the problem. " + invalidReason, invalidReason);
            }
            throw new AppException("complaint.image.unsupported",
                    "The submitted image does not show a supported civic issue. " + invalidReason, invalidReason);
        }

        String path = files.saveComplaint(r.getEvidence());
        Complaint c = new Complaint();
        c.setCitizenName(r.getCitizenName().trim());
        c.setCitizenPhone(r.getCitizenPhone());
        c.setCitizenEmail(r.getCitizenEmail());
        c.setLatitude(r.getLatitude());
        c.setLongitude(r.getLongitude());
        c.setImagePath(path);
        c.setAiVerified(aiVerified);
        String aiDescription = result.getDescription();
        if (aiDescription != null && aiDescription.length() > 3000) {
            aiDescription = aiDescription.substring(0, 3000);
        }
        c.setAiDescription(aiDescription);
        c.setAiCategory(result.getCategory());
        c.setSeverity(result.getSeverity());

        String originalDescription = r.getOriginalDescription() == null ? "" : r.getOriginalDescription().trim();
        c.setOriginalDescription(originalDescription);

        ComplaintSource complaintSource = r.getComplaintSource() != null ? r.getComplaintSource() : ComplaintSource.CAMERA_CAPTURE;
        c.setComplaintSource(complaintSource);

        RoutingMethod routingMethod = r.getRoutingMethod() != null ? r.getRoutingMethod()
                : (complaintSource == ComplaintSource.FILE_UPLOAD ? RoutingMethod.MANUAL_WARD_SELECTION : RoutingMethod.ON_SITE_GPS);
        c.setRoutingMethod(routingMethod);

        Ward ward = null;
        String aiLocation = null;
        if (complaintSource == ComplaintSource.FILE_UPLOAD) {
            if (r.getWardId() == null) {
                throw new AppException("complaint.ward.select", "Please select the ward to which this complaint belongs.");
            }
            ward = wards.findById(r.getWardId()).orElseThrow(() -> new AppException("complaint.ward.notFound", "Selected ward not found."));
            aiLocation = "Ward " + ward.getWardNumber() + " - " + ward.getWardName();
        } else {
            ward = wards.nearest(r.getLatitude(), r.getLongitude()).orElse(null);
            aiLocation = r.getLatitude() + ", " + r.getLongitude();
        }

        c.setLatitude(r.getLatitude());
        c.setLongitude(r.getLongitude());
        c.setWard(ward);
        if (ward != null) {
            councillors.findFirstByWardAndActiveTrue(ward).ifPresent(c::setCouncillor);
        }

        String wardName = ward != null ? ward.getWardName() : null;
        String aiGeneratedComplaint = kn
            ? ai.generateProfessionalComplaint(originalDescription, result.getCategory(), aiLocation,
                c.getCitizenName(), wardName, c.getCitizenPhone(), "kn")
            : ai.generateProfessionalComplaint(
            originalDescription,
            result.getCategory(),
            aiLocation,
            c.getCitizenName(),
            wardName,
            c.getCitizenPhone()
        );
        if (aiGeneratedComplaint == null || aiGeneratedComplaint.isBlank()) {
            aiGeneratedComplaint = kn
                ? ai.buildFormalComplaintLetter(result.getCategory(), originalDescription, result.getSeverity(),
                    c.getCitizenName(), wardName, c.getCitizenPhone(), "kn")
                : ai.buildFormalComplaintLetter(
                result.getCategory(),
                originalDescription,
                result.getSeverity(),
                c.getCitizenName(),
                wardName,
                c.getCitizenPhone()
            );
        }
        c.setAiGeneratedComplaint(aiGeneratedComplaint);

        c.setComplaintId(ids.generate());
        complaints.save(c);
        record(c, ComplaintStatus.PENDING, ComplaintStatus.PENDING, "Submitted");
        return c;
    }

    public Complaint byCode(String id) {
        return complaints.findByComplaintIdIgnoreCase(id)
                .orElseThrow(() -> new AppException("complaint.notFound", "Complaint not found"));
    }

    public List<Complaint> byPhone(String phone) {
        return complaints.findByCitizenPhoneOrderByCreatedAtDesc(phone);
    }

    public List<ComplaintStatusHistory> timeline(Complaint complaint) {
        return history.findByComplaintOrderByChangedAtAsc(complaint);
    }

    @Transactional
    public void markInProgress(Complaint complaint, String remarks) {
        ComplaintStatus oldStatus = complaint.getStatus();
        if (oldStatus == ComplaintStatus.RESOLVED || oldStatus == ComplaintStatus.REJECTED) {
            throw new AppException("complaint.alreadyClosed", "This complaint is already closed.");
        }
        complaint.setStatus(ComplaintStatus.IN_PROGRESS);
        complaint.setUpdatedAt(LocalDateTime.now());
        complaints.save(complaint);
        record(complaint, oldStatus, ComplaintStatus.IN_PROGRESS,
                remarks == null || remarks.isBlank() ? "Work started" : remarks);
    }

    @Transactional
    public void resolve(Complaint complaint, MultipartFile resolutionImage, String remarks) {
        ComplaintStatus oldStatus = complaint.getStatus();
        if (oldStatus == ComplaintStatus.RESOLVED) {
            throw new AppException("complaint.alreadyResolved", "This complaint is already resolved.");
        }
        if (resolutionImage == null || resolutionImage.isEmpty()) {
            throw new AppException("complaint.resolution.proofRequired", "Resolution proof image is mandatory to close a complaint.");
        }
        if (remarks == null || remarks.isBlank()) {
            throw new AppException("complaint.resolution.remarksRequired", "Resolution remarks are required.");
        }
        complaint.setStatus(ComplaintStatus.RESOLVED);
        complaint.setUpdatedAt(LocalDateTime.now());
        complaint.setResolvedAt(LocalDateTime.now());
        if (resolutionImage != null && !resolutionImage.isEmpty()) {
            complaint.setResolutionImagePath(files.saveResolution(resolutionImage));
        }
        if (remarks != null && !remarks.isBlank()) {
            complaint.setResolutionRemarks(remarks);
        }
        complaints.save(complaint);
        record(complaint, oldStatus, ComplaintStatus.RESOLVED,
                remarks == null || remarks.isBlank() ? "Resolved" : remarks);
    }

    private void record(Complaint c, ComplaintStatus oldStatus, ComplaintStatus newStatus, String remarks) {
        ComplaintStatusHistory h = new ComplaintStatusHistory();
        h.setComplaint(c);
        h.setOldStatus(oldStatus);
        h.setNewStatus(newStatus);
        h.setRemarks(remarks);
        history.save(h);
    }
}
