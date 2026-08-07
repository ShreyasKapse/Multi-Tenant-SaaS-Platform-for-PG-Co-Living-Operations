package com.pgmanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.PgRequest;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.service.PgService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pg")
public class PgController {

	private final PgService pgService;

	public PgController(PgService pgService) {
		this.pgService = pgService;
	}

	@PostMapping
	public String addPg(@Valid @RequestBody PgRequest request) {

		return pgService.addPg(request);

	}

	@GetMapping
	public List<Pg> getMyPgs() {

		return pgService.getMyPgs();

	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<Pg>> getPgById(
			@PathVariable Long id, Principal principal) {

		Pg pg = pgService.getPgById(id, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, "PG fetched successfully", pg));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> updatePg(
			@PathVariable Long id,
			@Valid @RequestBody PgRequest request,
			Principal principal) {

		String message = pgService.updatePg(id, request, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> deletePg(
			@PathVariable Long id, Principal principal) {

		String message = pgService.deletePg(id, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}
}