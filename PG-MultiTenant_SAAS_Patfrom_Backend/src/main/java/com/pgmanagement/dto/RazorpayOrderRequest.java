package com.pgmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class RazorpayOrderRequest {

	@NotNull(message = "Tenant Id is required")
	private Long tenantId;

	@NotBlank(message = "Month is required")
	private String month;

	@NotNull(message = "Year is required")
	private Integer year;

	@Positive(message = "Amount must be greater than zero")
	private Double amount;

	public RazorpayOrderRequest() {
	}

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}

	public String getMonth() {
		return month;
	}

	public void setMonth(String month) {
		this.month = month;
	}

	public Integer getYear() {
		return year;
	}

	public void setYear(Integer year) {
		this.year = year;
	}

	public Double getAmount() {
		return amount;
	}

	public void setAmount(Double amount) {
		this.amount = amount;
	}
}
