package com.pgmanagement.service;

import com.pgmanagement.dto.RazorpayOrderRequest;
import com.pgmanagement.dto.RazorpayOrderResponse;
import com.pgmanagement.dto.RazorpayVerifyRequest;

public interface RazorpayService {

	RazorpayOrderResponse createOrder(RazorpayOrderRequest request, String email);

	String verifyPayment(RazorpayVerifyRequest request, String email);

	void handleWebhook(String payload, String signatureHeader);
}
