package com.pgmanagement.dto;

import com.pgmanagement.entity.UserRole;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class UserUpdateRequest {

	@NotBlank(message = "Full name is required")
	private String fullName;

	@Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid mobile number")
	private String mobile;

	private UserRole role;

	public UserUpdateRequest() {
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}
}
