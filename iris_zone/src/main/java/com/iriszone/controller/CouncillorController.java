package com.iriszone.controller;

import com.iriszone.entity.*;
import com.iriszone.exception.AppException;
import com.iriszone.repository.*;
import com.iriszone.service.ComplaintService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/councillor")
public class CouncillorController {
    private final CouncillorRepository cr;
    private final ComplaintRepository repo;
    private final ComplaintService service;

    public CouncillorController(CouncillorRepository c, ComplaintRepository r, ComplaintService s) {
        cr = c;
        repo = r;
        service = s;
    }

    private Councillor me(Authentication a) {
        return cr.findByEmailIgnoreCase(a.getName())
                .orElseThrow(() -> new AppException("councillor.accountNotFound", "Councillor account not found"));
    }

    private Complaint owned(Long id, Authentication a) {
        Councillor councillor = me(a);
        Complaint complaint = repo.findById(id)
                .orElseThrow(() -> new AppException("complaint.notFound", "Complaint not found"));
        if (complaint.getWard() == null || councillor.getWard() == null
                || !complaint.getWard().getId().equals(councillor.getWard().getId())) {
            throw new AppException("councillor.noAccess", "You cannot access this complaint");
        }
        return complaint;
    }

    @GetMapping("/dashboard")
    String dash(Authentication a, Model m) {
        Ward ward = me(a).getWard();
        m.addAttribute("total", repo.countByWard(ward));
        for (ComplaintStatus s : ComplaintStatus.values()) {
            m.addAttribute(s.name().toLowerCase(), repo.countByWardAndStatus(ward, s));
        }
        m.addAttribute("complaints", repo.findByWardOrderByCreatedAtDesc(ward));
        return "councillor/dashboard";
    }

    @GetMapping("/complaints")
    String complaints(Authentication a, Model m) {
        m.addAttribute("complaints", repo.findByWardOrderByCreatedAtDesc(me(a).getWard()));
        return "councillor/complaints";
    }

    @GetMapping("/complaint/{id}")
    String detail(@PathVariable Long id, Authentication a, Model m) {
        Complaint complaint = owned(id, a);
        m.addAttribute("complaint", complaint);
        m.addAttribute("timeline", service.timeline(complaint));
        return "councillor/detail";
    }

    @PostMapping("/complaint/{id}/progress")
    String progress(@PathVariable Long id, @RequestParam(defaultValue = "Work started") String remarks,
                    Authentication a) {
        service.markInProgress(owned(id, a), remarks);
        return "redirect:/councillor/complaint/" + id;
    }

    @PostMapping("/complaint/{id}/resolve")
    String resolve(@PathVariable Long id, @RequestParam(required = false) MultipartFile proof,
                   @RequestParam(required = false) String remarks, Authentication a) {
        service.resolve(owned(id, a), proof, remarks);
        return "redirect:/councillor/complaint/" + id;
    }

    @GetMapping("/profile")
    String profile(Authentication a, Model m) {
        m.addAttribute("councillor", me(a));
        return "councillor/profile";
    }
}