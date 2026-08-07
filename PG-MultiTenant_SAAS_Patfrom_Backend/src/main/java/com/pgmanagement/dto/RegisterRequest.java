package com.pgmanagement.dto;

import com.pgmanagement.entity.UserRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterRequest {
	@NotBlank(message = "Full name is required")
	private String fullName;

	@Email(message = "Invalid email")
	@NotBlank(message = "Email is required")
	private String email;
	
	@Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid mobile number")
	private String mobile;
	
	@Size(min = 6, message = "Password must contain at least 6 characters")
	private String password;

	private UserRole role;

	public RegisterRequest() {
		super();
	}

	public RegisterRequest(String fullName, String email, String mobile, String password, UserRole role) {
		super();
		this.fullName = fullName;
		this.email = email;
		this.mobile = mobile;
		this.password = password;
		this.role = role;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	@Override
	public String toString() {
		return "RegisterRequest [fullName=" + fullName + ", email=" + email + ", mobile=" + mobile + ", password="
				+ password + ", role=" + role + "]";
	}

}
