package com.iriszone.controller;

import com.iriszone.dto.FeedbackRequest;
import com.iriszone.entity.Feedback;
import com.iriszone.repository.FeedbackRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PublicController {
    private final FeedbackRepository feedbacks;

    public PublicController(FeedbackRepository feedbacks) {
        this.feedbacks = feedbacks;
    }

    @GetMapping("/aboutus")
    String about() {
        return "aboutus";
    }

    @GetMapping("/feedback")
    String feedbackForm(@RequestParam(required = false) String complaintId, Model model) {
        if (!model.containsAttribute("request")) {
            FeedbackRequest request = new FeedbackRequest();
            if (complaintId != null && complaintId.length() <= 40) {
                request.setComplaintId(complaintId);
            }
            model.addAttribute("request", request);
        }
        return "feedback";
    }

    @PostMapping("/feedback")
    String submitFeedback(@Valid @ModelAttribute("request") FeedbackRequest request,
                          BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "feedback";
        }
        Feedback f = new Feedback();
        f.setCitizenName(blankToNull(request.getCitizenName()));
        f.setContactInfo(blankToNull(request.getContactInfo()));
        f.setCategory(request.getCategory());
        f.setComplaintId(blankToNull(request.getComplaintId()));
        f.setRating(request.getRating());
        f.setComments(request.getComments().trim());
        f.setReviewed(false);
        feedbacks.save(f);
        redirect.addFlashAttribute("submitted", true);
        return "redirect:/feedback";
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
