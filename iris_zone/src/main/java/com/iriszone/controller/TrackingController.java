package com.iriszone.controller;

import com.iriszone.entity.Complaint;
import com.iriszone.exception.AppException;
import com.iriszone.service.ComplaintService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class TrackingController {
	private final ComplaintService service;

	public TrackingController(ComplaintService service) {
		this.service = service;
	}

	@GetMapping("/track")
	String form() {
		return "track";
	}

	@GetMapping("/track/result")
	String result(@RequestParam(required = false) String complaintId,
				  @RequestParam(required = false) String phone,
				  Model model) {
		List<Complaint> complaints;
		if (complaintId != null && !complaintId.isBlank()) {
			try {
				complaints = List.of(service.byCode(complaintId.trim()));
			} catch (AppException ignored) {
				complaints = List.of();
			}
		} else if (phone != null && phone.matches("^[6-9]\\d{9}$")) {
			complaints = service.byPhone(phone);
		} else {
			model.addAttribute("error", "Enter a valid complaint ID or 10-digit mobile number.");
			return "track";
		}
		model.addAttribute("complaints", complaints);
		if (complaints.size() == 1) {
			model.addAttribute("timeline", service.timeline(complaints.get(0)));
		}
		return "track-result";
	}
}
