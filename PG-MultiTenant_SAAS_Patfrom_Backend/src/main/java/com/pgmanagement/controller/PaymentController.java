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
import com.pgmanagement.dto.GenerateRentRequest;
import com.pgmanagement.dto.PaymentRequest;
import com.pgmanagement.entity.Payment;
import com.pgmanagement.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping
	public String addPayment(@Valid @RequestBody PaymentRequest request, Principal principal) {
		return paymentService.addPayment(request, principal.getName());
	}

	@GetMapping("/tenant/{tenantId}")
	public List<Payment> getPayments(@PathVariable Long tenantId, Principal principal) {
		return paymentService.getPaymentsByTenant(tenantId, principal.getName());
	}

	/**
	 * GET /api/payments/me — Tenant views their own payment history.
	 */
	@GetMapping("/me")
	public ResponseEntity<ApiResponse<List<Payment>>> getMyPayments(Principal principal) {
		List<Payment> payments = paymentService.getMyPayments(principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Payments fetched successfully", payments));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<Payment>> getPaymentById(
			@PathVariable Long id, Principal principal) {

		Payment payment = paymentService.getPaymentById(id, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Payment fetched successfully", payment));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> updatePayment(
			@PathVariable Long id,
			@Valid @RequestBody PaymentRequest request,
			Principal principal) {

		String message = paymentService.updatePayment(id, request, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> deletePayment(
			@PathVariable Long id, Principal principal) {

		String message = paymentService.deletePayment(id, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	/**
	 * POST /api/payments/generate — Owner generates PENDING rent records for all
	 * active tenants for the given month/year. Skips tenants who already have a
	 * record for that period.
	 */
	@PostMapping("/generate")
	public ResponseEntity<ApiResponse<Object>> generateRent(
			@Valid @RequestBody GenerateRentRequest request, Principal principal) {

		String message = paymentService.generateRent(request, principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	/**
	 * GET /api/payments/pending — Owner sees all outstanding (PENDING) payments
	 * across their PGs.
	 */
	@GetMapping("/pending")
	public ResponseEntity<ApiResponse<List<Payment>>> getPendingPayments(Principal principal) {
		List<Payment> pending = paymentService.getPendingPayments(principal.getName());
		return ResponseEntity.ok(new ApiResponse<>(true, "Pending payments fetched", pending));
	}
}