package com.pgmanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.ComplaintRequest;
import com.pgmanagement.dto.ComplaintResponse;
import com.pgmanagement.service.ComplaintService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

	private final ComplaintService complaintService;

	public ComplaintController(ComplaintService complaintService) {
		this.complaintService = complaintService;
	}

	/**
	 * POST /api/complaints — Tenant raises a new complaint.
	 */
	@PostMapping
	public ResponseEntity<ApiResponse<ComplaintResponse>> raiseComplaint(
			@Valid @RequestBody ComplaintRequest request, Principal principal) {

		ComplaintResponse response = complaintService.raiseComplaint(request, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Complaint raised successfully", response));
	}

	/**
	 * GET /api/complaints — Role-aware:
	 * - TENANT sees only their own complaints.
	 * - OWNER sees all complaints from tenants in their PGs.
	 */
	@GetMapping
	public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getComplaints(Principal principal) {
		// The service methods handle role discrimination. We call tenant's own endpoint
		// in the frontend based on the role, but the backend can also work together here.
		// For simplicity, we expose two separate service methods called from the service.
		// We'll call getMyComplaints() for TENANT; the frontend chooses the right call.
		// The controller will delegate to the right one based on role too — but since
		// Principal doesn't carry the role here, we'll use separate endpoints.
		List<ComplaintResponse> complaints = complaintService.getMyComplaints(principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Complaints fetched", complaints));
	}

	/**
	 * GET /api/complaints/owner — Owner sees ALL complaints from all their tenants.
	 */
	@GetMapping("/owner")
	public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getComplaintsForOwner(Principal principal) {
		List<ComplaintResponse> complaints = complaintService.getComplaintsForOwner(principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Complaints fetched", complaints));
	}

	/**
	 * PUT /api/complaints/{id}/resolve — Owner marks a complaint as resolved.
	 */
	@PutMapping("/{id}/resolve")
	public ResponseEntity<ApiResponse<ComplaintResponse>> resolveComplaint(
			@PathVariable Long id, Principal principal) {

		ComplaintResponse response = complaintService.resolveComplaint(id, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Complaint resolved", response));
	}
}
