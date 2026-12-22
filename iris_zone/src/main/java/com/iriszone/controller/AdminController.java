package com.iriszone.controller;

import com.iriszone.dto.CouncillorCreateRequest;
import com.iriszone.entity.*;
import com.iriszone.exception.AppException;
import com.iriszone.repository.*;
import com.iriszone.service.CsvImportService;
import com.iriszone.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final ComplaintRepository complaints;
    private final CouncillorRepository councillors;
    private final WardRepository wards;
    private final FeedbackRepository feedbacks;
    private final FeedbackService feedbackService;
    private final PasswordEncoder encoder;
    private final CsvImportService csv;

    public AdminController(ComplaintRepository c, CouncillorRepository co, WardRepository w,
                           FeedbackRepository f, FeedbackService feedbackService,
                           PasswordEncoder e, CsvImportService csv) {
        complaints = c;
        councillors = co;
        wards = w;
        feedbacks = f;
        this.feedbackService = feedbackService;
        encoder = e;
        this.csv = csv;
    }

    @GetMapping("/dashboard")
    String dashboard(Model m) {
        m.addAttribute("total", complaints.count());
        m.addAttribute("councillors", councillors.count());
        m.addAttribute("wards", wards.count());
        for (ComplaintStatus s : ComplaintStatus.values()) {
            m.addAttribute(s.name().toLowerCase(), complaints.countByStatus(s));
        }
        m.addAttribute("recent", complaints.findAll(PageRequest.of(0, 8,
                Sort.by("createdAt").descending())).getContent());
        return "admin/dashboard";
    }

    // ---------------------------------------------------------------- councillors

    @GetMapping("/councillors")
    String councillors(Model m) {
        m.addAttribute("councillors", councillors.findAll());
        return "admin/councillors";
    }

    @GetMapping("/councillors/add")
    String add(Model m) {
        m.addAttribute("request", new CouncillorCreateRequest());
        m.addAttribute("wards", wards.findAll());
        return "admin/councillor-form";
    }

    @PostMapping("/councillors/add")
    @Transactional
    String save(@Valid @ModelAttribute("request") CouncillorCreateRequest r,
                BindingResult b, Model m) {
        if (r.getEmail() != null && councillors.existsByEmailIgnoreCase(r.getEmail())) {
            b.rejectValue("email", "admin.councillor.emailExists", "Email already exists");
        }
        if (r.getPassword() == null || r.getPassword().isBlank()) {
            b.rejectValue("password", "admin.councillor.passwordRequired", "Password is required");
        }
        checkWardFree(r, null, b);
        if (b.hasErrors()) {
            m.addAttribute("wards", wards.findAll());
            return "admin/councillor-form";
        }
        Councillor c = new Councillor();
        copy(r, c, true);
        councillors.save(c);
        assignExistingComplaints(c);
        return "redirect:/admin/councillors";
    }

    @GetMapping("/councillors/edit/{id}")
    String edit(@PathVariable Long id, Model m) {
        Councillor c = councillors.findById(id)
                .orElseThrow(() -> new AppException("admin.councillor.notFound", "Councillor not found"));
        CouncillorCreateRequest r = new CouncillorCreateRequest();
        r.setName(c.getName());
        r.setEmail(c.getEmail());
        r.setPhone(c.getPhone());
        r.setWardId(c.getWard() == null ? null : c.getWard().getId());
        r.setActive(c.isActive());
        m.addAttribute("request", r);
        m.addAttribute("editId", id);
        m.addAttribute("wards", wards.findAll());
        return "admin/councillor-form";
    }

    @PostMapping("/councillors/edit/{id}")
    @Transactional
    String editSave(@PathVariable Long id, @Valid @ModelAttribute("request") CouncillorCreateRequest r,
                    BindingResult b, Model m) {
        Councillor c = councillors.findById(id)
                .orElseThrow(() -> new AppException("admin.councillor.notFound", "Councillor not found"));
        if (r.getEmail() != null && !c.getEmail().equalsIgnoreCase(r.getEmail())
                && councillors.existsByEmailIgnoreCase(r.getEmail())) {
            b.rejectValue("email", "admin.councillor.emailExists", "Email already exists");
        }
        checkWardFree(r, id, b);
        if (b.hasErrors()) {
            m.addAttribute("editId", id);
            m.addAttribute("wards", wards.findAll());
            return "admin/councillor-form";
        }
        copy(r, c, false);
        councillors.save(c);
        assignExistingComplaints(c);
        return "redirect:/admin/councillors";
    }

    private void checkWardFree(CouncillorCreateRequest r, Long selfId, BindingResult b) {
        if (r.getWardId() == null || b.hasFieldErrors("wardId")) {
            return;
        }
        Ward ward = wards.findById(r.getWardId()).orElse(null);
        if (ward == null) {
            b.rejectValue("wardId", "admin.councillor.wardMissing", "Selected ward does not exist");
            return;
        }
        councillors.findByWard(ward).ifPresent(existing -> {
            if (selfId == null || !existing.getId().equals(selfId)) {
                b.rejectValue("wardId", "admin.councillor.wardTaken", new Object[]{existing.getName()}, "This ward already has a councillor (" + existing.getName() + ")");
            }
        });
    }

    private void copy(CouncillorCreateRequest r, Councillor c, boolean password) {
        c.setName(r.getName().trim());
        c.setEmail(r.getEmail().trim());
        c.setPhone(r.getPhone());
        c.setActive(r.isActive());
        c.setWard(wards.findById(r.getWardId())
                .orElseThrow(() -> new AppException("admin.ward.notFound", "Ward not found")));
        if (password || r.getPassword() != null && !r.getPassword().isBlank()) {
            c.setPassword(encoder.encode(r.getPassword()));
        }
    }

    @PostMapping("/councillors/{id}/toggle")
    @Transactional
    String toggle(@PathVariable Long id) {
        Councillor c = councillors.findById(id)
                .orElseThrow(() -> new AppException("admin.councillor.notFound", "Councillor not found"));
        c.setActive(!c.isActive());
        councillors.save(c);
        assignExistingComplaints(c);
        return "redirect:/admin/councillors";
    }

    private void assignExistingComplaints(Councillor councillor) {
        if (!councillor.isActive() || councillor.getWard() == null) {
            return;
        }
        List<Complaint> wardComplaints = complaints.findByWardOrderByCreatedAtDesc(councillor.getWard());
        wardComplaints.forEach(complaint -> complaint.setCouncillor(councillor));
        complaints.saveAll(wardComplaints);
    }

    @GetMapping("/councillors/import")
    String importPage() {
        return "admin/import";
    }

    @PostMapping("/councillors/import")
    String importCsv(@RequestParam MultipartFile file, Model m) {
        if (file == null || file.isEmpty()) {
            throw new AppException("admin.csv.choose", "Choose a CSV file to import.");
        }
        m.addAttribute("result", csv.run(file));
        return "admin/import";
    }

    // ---------------------------------------------------------------- wards

    @GetMapping("/wards")
    String wardList(Model m) {
        m.addAttribute("wards", wards.findAll());
        return "admin/wards";
    }

    @GetMapping("/wards/add")
    String wardAdd(Model m) {
        m.addAttribute("ward", new Ward());
        return "admin/ward-form";
    }

    @PostMapping("/wards/add")
    String wardSave(@Valid @ModelAttribute("ward") Ward ward, BindingResult b) {
        if (ward.getWardNumber() != null && wards.existsByWardNumberIgnoreCase(ward.getWardNumber().trim())) {
            b.rejectValue("wardNumber", "admin.ward.numberExists", "Ward number already exists");
        }
        if (b.hasErrors()) {
            return "admin/ward-form";
        }
        ward.setId(null);
        ward.setWardNumber(ward.getWardNumber().trim());
        ward.setWardName(ward.getWardName().trim());
        wards.save(ward);
        return "redirect:/admin/wards";
    }

    @GetMapping("/wards/import")
    String wardImportPage() {
        return "admin/ward-import";
    }

    @PostMapping("/wards/import")
    String wardImportCsv(@RequestParam MultipartFile file, Model m) {
        if (file == null || file.isEmpty()) {
            throw new AppException("admin.csv.choose", "Choose a CSV file to import.");
        }
        m.addAttribute("result", csv.runWards(file));
        return "admin/ward-import";
    }

    // ---------------------------------------------------------------- complaints

    @GetMapping("/complaints")
    String all(@RequestParam(required = false) ComplaintStatus status,
               @RequestParam(required = false) Long wardId,
               @RequestParam(required = false) Long councillorId,
               @RequestParam(defaultValue = "") String q,
               @RequestParam(defaultValue = "0") int page, Model m) {
        Ward w = wardId == null ? null : wards.findById(wardId).orElse(null);
        Councillor c = councillorId == null ? null : councillors.findById(councillorId).orElse(null);
        m.addAttribute("page", complaints.filter(status, w, c, q.trim(),
                PageRequest.of(Math.max(page, 0), 15, Sort.by("createdAt").descending())));
        m.addAttribute("wards", wards.findAll());
        m.addAttribute("councillors", councillors.findAll());
        m.addAttribute("statuses", ComplaintStatus.values());
        m.addAttribute("selStatus", status);
        m.addAttribute("selWard", wardId);
        m.addAttribute("selCouncillor", councillorId);
        m.addAttribute("q", q);
        return "admin/complaints";
    }

    // ---------------------------------------------------------------- feedback

    @GetMapping("/feedbacks")
    String feedbackList(Model m) {
        List<Feedback> all = feedbacks.findAllByOrderByCreatedAtDesc();
        Double avg = feedbacks.averageRating();
        m.addAttribute("feedbacks", all);
        m.addAttribute("totalFeedbacks", all.size());
        m.addAttribute("avgRating", avg == null ? "–" : String.format("%.1f", avg));
        m.addAttribute("suggestionsCount", feedbacks.countByCategory("PORTAL_SUGGESTION"));
        m.addAttribute("reviewedCount", feedbacks.countByReviewedTrue());
        m.addAttribute("notReviewedCount", feedbacks.countByReviewedFalse());
        return "admin/feedbacks";
    }

    @PostMapping("/feedbacks/{id}/toggle-reviewed")
    String toggleFeedbackReviewed(@PathVariable Long id) {
        feedbackService.toggleReviewed(id);
        return "redirect:/admin/feedbacks";
    }
}
