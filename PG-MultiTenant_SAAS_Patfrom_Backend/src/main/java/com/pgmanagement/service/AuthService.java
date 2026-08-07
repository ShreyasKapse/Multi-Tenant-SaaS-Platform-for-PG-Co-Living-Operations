package com.pgmanagement.service;

import org.springframework.http.ResponseEntity;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.LoginRequest;
import com.pgmanagement.dto.LoginResponse;
import com.pgmanagement.dto.RegisterRequest;
import com.pgmanagement.dto.UserResponse;

public interface AuthService {

//	String register(RegisterRequest request);
//	
//	String login(LoginRequest request);

	ResponseEntity<ApiResponse> register(RegisterRequest request);

//	ResponseEntity<ApiResponse> login(LoginRequest request);
	//Without Token 
	

    ResponseEntity<LoginResponse> login(LoginRequest request);
    //With Token for JWT

    ResponseEntity<ApiResponse> logout(String bearerToken);

    ResponseEntity<ApiResponse<UserResponse>> me(String email);
}
