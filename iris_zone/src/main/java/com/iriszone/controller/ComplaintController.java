package com.iriszone.controller;

import com.iriszone.dto.ComplaintSubmissionRequest;
import com.iriszone.entity.Complaint;
import com.iriszone.entity.ComplaintSource;
import com.iriszone.i18n.I18n;
import com.iriszone.i18n.IrisLocaleResolver;
import com.iriszone.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class ComplaintController {
    private final ComplaintService service;
    private final I18n i18n;

    public ComplaintController(ComplaintService service, I18n i18n) {
        this.service = service;
        this.i18n = i18n;
    }

    @GetMapping("/complaint")
    String form(Model model) {
        model.addAttribute("request", new ComplaintSubmissionRequest());
        model.addAttribute("wardOptions", service.listWardOptions());
        return "complaint";
    }

    @PostMapping("/complaint")
    String submit(@Valid @ModelAttribute("request") ComplaintSubmissionRequest request,
                  BindingResult errors, Model model) {
        if (request.getComplaintSource() == null) {
            request.setComplaintSource(ComplaintSource.CAMERA_CAPTURE);
        }
        boolean upload = request.getComplaintSource() == ComplaintSource.FILE_UPLOAD;

        if (request.getEvidence() == null || request.getEvidence().isEmpty()) {
            if (!errors.hasFieldErrors("evidence")) {
                errors.rejectValue("evidence", "complaint.evidence.required", "Capture or upload photo evidence before submitting");
            }
        }
        if (upload) {
            if (request.getWardId() == null || request.getWardId() <= 0) {
                errors.rejectValue("wardId", "complaint.ward.select", "Please select the ward to which this complaint belongs.");
            }
        }
        if (!upload && (request.getLatitude() == null || request.getLongitude() == null)) {
            errors.rejectValue("latitude", "complaint.gps.required", "Capture your GPS location before submitting.");
        }
        if (errors.hasErrors()) {
            model.addAttribute("wardOptions", service.listWardOptions());
            return "complaint";
        }
        // Language for the AI-generated text: the form's hidden field if present, otherwise the
        // visitor's saved language. Anything other than "kn" is treated as English.
        request.setLanguage(IrisLocaleResolver.normalize(
                request.getLanguage() == null || request.getLanguage().isBlank() ? i18n.language() : request.getLanguage()));
        Complaint complaint = service.submit(request);
        return "redirect:/complaint/success?id=" + complaint.getComplaintId();
    }

    @GetMapping("/complaint/success")
    String success(@RequestParam String id, Model model) {
        model.addAttribute("complaint", service.byCode(id));
        return "complaint-success";
    }
}
