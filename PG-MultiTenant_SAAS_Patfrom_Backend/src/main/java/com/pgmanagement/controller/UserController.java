package com.pgmanagement.controller;

import java.security.Principal;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.UserResponse;
import com.pgmanagement.dto.UserUpdateRequest;
import com.pgmanagement.service.UserService;

import jakarta.validation.Valid;

/**
 * User management is admin-only. Regular users manage their own identity
 * through /api/auth (register/login/logout) — this controller is for a
 * SUPER_ADMIN to view/update/deactivate accounts across the platform.
 */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasAuthority('SUPER_ADMIN')")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public Page<UserResponse> getAllUsers(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {

		return userService.getAllUsers(page, size);
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {

		UserResponse user = userService.getUserById(id);

		return ResponseEntity.ok(new ApiResponse<>(true, "User fetched successfully", user));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> updateUser(
			@PathVariable Long id,
			@Valid @RequestBody UserUpdateRequest request) {

		String message = userService.updateUser(id, request);

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> deleteUser(
			@PathVariable Long id, Principal principal) {

		String message = userService.deleteUser(id, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}
}
