package com.pgmanagement.controller;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.LoginRequest;
import com.pgmanagement.dto.LoginResponse;
import com.pgmanagement.dto.RegisterRequest;
import com.pgmanagement.dto.UserResponse;
import com.pgmanagement.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private AuthService authService;

	public AuthController(AuthService authService) {

		this.authService = authService;

	}
//
//	    @PostMapping("/register")
//	    public String register(@RequestBody RegisterRequest request) {
//
//	        return authService.register(request);
//
//	    }

	@PostMapping("/register")
	public ResponseEntity<ApiResponse> register(@Valid @RequestBody RegisterRequest request) {

		return authService.register(request);

	}

	@PostMapping("/login")
	public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {

		return authService.login(request);

	}

	@PostMapping("/logout")
	public ResponseEntity<ApiResponse> logout(@RequestHeader("Authorization") String authHeader) {

		return authService.logout(authHeader);

	}

	@GetMapping("/me")
	public ResponseEntity<ApiResponse<UserResponse>> me(Principal principal) {

		return authService.me(principal.getName());

	}

}
