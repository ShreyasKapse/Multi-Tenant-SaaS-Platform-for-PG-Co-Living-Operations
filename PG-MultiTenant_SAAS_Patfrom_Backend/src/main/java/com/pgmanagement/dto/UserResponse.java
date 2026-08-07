package com.pgmanagement.dto;

import com.pgmanagement.entity.UserRole;

public class UserResponse {

	private Long id;
	private String fullName;
	private String email;
	private String mobile;
	private UserRole role;

	public UserResponse() {
	}

	public UserResponse(Long id, String fullName, String email, String mobile, UserRole role) {
		this.id = id;
		this.fullName = fullName;
		this.email = email;
		this.mobile = mobile;
		this.role = role;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getName() {
		return fullName;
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

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}
}
