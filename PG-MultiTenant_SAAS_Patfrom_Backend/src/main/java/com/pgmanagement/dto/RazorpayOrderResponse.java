package com.pgmanagement.dto;

public class RazorpayOrderResponse {

	private Long paymentId;
	private String razorpayOrderId;
	private String razorpayKeyId;
	private Long amountInPaise;
	private String currency;

	public RazorpayOrderResponse() {
	}

	public RazorpayOrderResponse(Long paymentId, String razorpayOrderId, String razorpayKeyId,
			Long amountInPaise, String currency) {
		this.paymentId = paymentId;
		this.razorpayOrderId = razorpayOrderId;
		this.razorpayKeyId = razorpayKeyId;
		this.amountInPaise = amountInPaise;
		this.currency = currency;
	}

	public Long getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(Long paymentId) {
		this.paymentId = paymentId;
	}

	public String getRazorpayOrderId() {
		return razorpayOrderId;
	}

	public void setRazorpayOrderId(String razorpayOrderId) {
		this.razorpayOrderId = razorpayOrderId;
	}

	public String getRazorpayKeyId() {
		return razorpayKeyId;
	}

	public void setRazorpayKeyId(String razorpayKeyId) {
		this.razorpayKeyId = razorpayKeyId;
	}

	public Long getAmountInPaise() {
		return amountInPaise;
	}

	public void setAmountInPaise(Long amountInPaise) {
		this.amountInPaise = amountInPaise;
	}

	public String getCurrency() {
		return currency;
	}

	public void setCurrency(String currency) {
		this.currency = currency;
	}
}
