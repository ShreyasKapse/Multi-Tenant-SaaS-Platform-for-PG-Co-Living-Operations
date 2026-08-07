package com.pgmanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.TenantDashboardResponse;
import com.pgmanagement.dto.TenantRequest;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.service.TenantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

	private final TenantService tenantService;

	public TenantController(TenantService tenantService) {
		this.tenantService = tenantService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<String>> addTenant(@Valid @RequestBody TenantRequest request, Principal principal) {
		String result = tenantService.addTenant(request, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, result, result));
	}

	@GetMapping("/room/{roomId}")
	public List<Tenant> getTenants(@PathVariable Long roomId, Principal principal) {
		return tenantService.getTenants(roomId, principal.getName());
	}

	@GetMapping("/{tenantId}")
	public ResponseEntity<ApiResponse<Tenant>> getTenantById(
			@PathVariable Long tenantId, Principal principal) {

		Tenant tenant = tenantService.getTenantById(tenantId, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Tenant fetched successfully", tenant));
	}

	@PutMapping("/{tenantId}")
	public ResponseEntity<ApiResponse<Object>> updateTenant(
			@PathVariable Long tenantId,
			@Valid @RequestBody TenantRequest request,
			Principal principal) {

		String message = tenantService.updateTenant(tenantId, request, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	@DeleteMapping("/{tenantId}")
	public ResponseEntity<ApiResponse<Object>> removeTenant(@PathVariable Long tenantId, Principal principal) {
		String message = tenantService.removeTenant(tenantId, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	@GetMapping
	public Page<Tenant> getAllTenants(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "fullName") String sort,
			Principal principal) {

		return tenantService.getAllTenants(page, size, sort, principal.getName());
	}

	@GetMapping("/search")
	public List<Tenant> searchTenant(
			@RequestParam String keyword,
			Principal principal) {

		return tenantService.searchTenant(keyword, principal.getName());
	}

	/**
	 * GET /api/tenants/me — Returns the tenant dashboard for the currently
	 * logged-in TENANT user.
	 */
	@GetMapping("/me")
	public ResponseEntity<ApiResponse<TenantDashboardResponse>> getMyDashboard(Principal principal) {
		TenantDashboardResponse response = tenantService.getMyDashboard(principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Tenant dashboard fetched", response));
	}
}