package com.pgmanagement.service;

import org.springframework.data.domain.Page;

import com.pgmanagement.dto.UserResponse;
import com.pgmanagement.dto.UserUpdateRequest;

public interface UserService {

	Page<UserResponse> getAllUsers(int page, int size);

	UserResponse getUserById(Long id);

	String updateUser(Long id, UserUpdateRequest request);

	String deleteUser(Long id, String requesterEmail);
}
