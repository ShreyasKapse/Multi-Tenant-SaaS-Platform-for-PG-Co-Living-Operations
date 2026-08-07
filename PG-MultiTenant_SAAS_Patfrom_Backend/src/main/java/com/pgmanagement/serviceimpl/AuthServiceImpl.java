package com.pgmanagement.serviceimpl;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.LoginRequest;
import com.pgmanagement.dto.LoginResponse;
import com.pgmanagement.dto.RegisterRequest;
import com.pgmanagement.dto.UserResponse;
import com.pgmanagement.entity.User;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.AuthService;

@Service
public class AuthServiceImpl implements AuthService {

	private UserRepository userRepository;

	private PasswordEncoder passwordEncoder;
	private JwtService jwtService;
	private TokenBlacklistService tokenBlacklistService;

	public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
			TokenBlacklistService tokenBlacklistService) {

		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.tokenBlacklistService = tokenBlacklistService;

	}

	@Override
//	    public String register(RegisterRequest request) {

//	    
//	    	if(userRepository.findByEmail(request.getEmail()).isPresent()) {
//
//	            return "Email already exists";
//
//	        }

	public ResponseEntity<ApiResponse> register(RegisterRequest request) {

		if (userRepository.findByEmail(request.getEmail()).isPresent()) {

			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, "Email already exists", null));

		}

		if (!isSelfRegisterableRole(request.getRole())) {

			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false,
					"This role cannot be self-registered. Ask an existing admin to grant it via user management.",
					null));
		}

		User user = new User();

		user.setFullName(request.getFullName());

		user.setEmail(request.getEmail());

		user.setMobile(request.getMobile());

		user.setPassword(passwordEncoder.encode(request.getPassword()));

		user.setRole(request.getRole());

		userRepository.save(user);

		// return "Registration Successful";

		
		//Third parameter is for
		return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, "Registration Successful",null));

	}



	
	private boolean isSelfRegisterableRole(com.pgmanagement.entity.UserRole role) {

		if (role == null) {
			return false;
		}

		switch (role) {
			case OWNER:
			case PROPERTY_MANAGER:
			case WARDEN:
			case TENANT:
				return true;
			default:
				// SUPER_ADMIN, SECURITY, HOUSEKEEPING must be granted by an existing
				// admin via /api/users, not self-assigned through public registration.
				return false;
		}
	}

	@Override
	public ResponseEntity<LoginResponse> login(LoginRequest request) {

	    User user = userRepository.findByEmail(request.getEmail()).orElse(null);

	    if (user == null) {
	        return ResponseEntity.status(HttpStatus.NOT_FOUND)
	                .body(new LoginResponse(false, "User not found", null));
	    }

	    boolean passwordMatched =
	            passwordEncoder.matches(request.getPassword(), user.getPassword());

	    if (!passwordMatched) {
	        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
	                .body(new LoginResponse(false, "Invalid Password", null));
	    }

	    String token = jwtService.generateToken(user.getEmail());

	    return ResponseEntity.ok(
	            new LoginResponse(true, "Login Successful", token));
	}

	@Override
	public ResponseEntity<ApiResponse> logout(String bearerToken) {

		if (bearerToken == null || !bearerToken.startsWith("Bearer ")) {

			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(new ApiResponse<>(false, "No token provided", null));
		}

		String token = bearerToken.substring(7);

		try {

			String tokenId = jwtService.extractTokenId(token);
			java.time.Instant expiresAt = jwtService.extractExpirationInstant(token);

			tokenBlacklistService.blacklist(tokenId, expiresAt);

		} catch (RuntimeException ex) {

			// Token was already malformed/expired — nothing to blacklist,
			// it's already unusable. Logout is idempotent either way.
		}

		return ResponseEntity.ok(new ApiResponse<>(true, "Logout Successful", null));
	}

	@Override
	public ResponseEntity<ApiResponse<UserResponse>> me(String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		UserResponse response = new UserResponse(
				user.getId(), user.getFullName(), user.getEmail(), user.getMobile(), user.getRole());

		return ResponseEntity.ok(new ApiResponse<>(true, "User fetched successfully", response));
	}
	
	
}

