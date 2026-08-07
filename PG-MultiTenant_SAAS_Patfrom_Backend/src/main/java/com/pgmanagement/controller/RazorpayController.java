package com.pgmanagement.controller;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.RazorpayOrderRequest;
import com.pgmanagement.dto.RazorpayOrderResponse;
import com.pgmanagement.dto.RazorpayVerifyRequest;
import com.pgmanagement.service.RazorpayService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments/razorpay")
public class RazorpayController {

	private final RazorpayService razorpayService;

	public RazorpayController(RazorpayService razorpayService) {
		this.razorpayService = razorpayService;
	}

	@PostMapping("/order")
	public ResponseEntity<ApiResponse<RazorpayOrderResponse>> createOrder(
			@Valid @RequestBody RazorpayOrderRequest request, Principal principal) {

		RazorpayOrderResponse response = razorpayService.createOrder(request, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, "Order created successfully", response));
	}

	@PostMapping("/verify")
	public ResponseEntity<ApiResponse<Object>> verifyPayment(
			@Valid @RequestBody RazorpayVerifyRequest request, Principal principal) {

		String message = razorpayService.verifyPayment(request, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	/**
	 * Called directly by Razorpay's servers, not by the frontend — there is no
	 * JWT here. Authenticity is instead established by verifying the payload
	 * signature against the configured webhook secret (see SecurityConfig,
	 * which permits this path, and RazorpayServiceImpl.handleWebhook).
	 */
	@PostMapping("/webhook")
	public ResponseEntity<String> webhook(
			@RequestBody String payload,
			@RequestHeader("X-Razorpay-Signature") String signature) {

		razorpayService.handleWebhook(payload, signature);

		return ResponseEntity.ok("OK");
	}
}
