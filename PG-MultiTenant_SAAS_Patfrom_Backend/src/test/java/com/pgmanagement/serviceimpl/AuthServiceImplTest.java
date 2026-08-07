package com.pgmanagement.serviceimpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.LoginRequest;
import com.pgmanagement.dto.LoginResponse;
import com.pgmanagement.dto.RegisterRequest;
import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;
import com.pgmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@Mock
	private TokenBlacklistService tokenBlacklistService;

	@InjectMocks
	private AuthServiceImpl authService;

	private RegisterRequest registerRequest;

	@BeforeEach
	void setUp() {
		registerRequest = new RegisterRequest();
		registerRequest.setFullName("Asha Rao");
		registerRequest.setEmail("asha@example.com");
		registerRequest.setMobile("9876543210");
		registerRequest.setPassword("Secret@123");
		registerRequest.setRole(UserRole.OWNER);
	}

	@Test
	void register_savesUser_whenRoleIsSelfRegisterableAndEmailIsFree() {

		when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.empty());
		when(passwordEncoder.encode("Secret@123")).thenReturn("hashed");

		ResponseEntity<ApiResponse> response = authService.register(registerRequest);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		verify(userRepository).save(any(User.class));
	}

	@Test
	void register_rejects_whenEmailAlreadyExists() {

		when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(new User()));

		ResponseEntity<ApiResponse> response = authService.register(registerRequest);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void register_rejects_whenRoleIsSuperAdmin() {
		// This is the regression test for the privilege-escalation fix: public
		// self-registration must never be able to create a SUPER_ADMIN account.

		registerRequest.setRole(UserRole.SUPER_ADMIN);
		when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.empty());

		ResponseEntity<ApiResponse> response = authService.register(registerRequest);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void register_rejects_whenRoleIsSecurityOrHousekeeping() {

		for (UserRole role : new UserRole[] { UserRole.SECURITY, UserRole.HOUSEKEEPING }) {

			registerRequest.setRole(role);
			when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.empty());

			ResponseEntity<ApiResponse> response = authService.register(registerRequest);

			assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		}

		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void login_succeeds_withCorrectCredentials() {

		User user = new User();
		user.setEmail("asha@example.com");
		user.setPassword("hashed");

		LoginRequest request = new LoginRequest();
		request.setEmail("asha@example.com");
		request.setPassword("Secret@123");

		when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("Secret@123", "hashed")).thenReturn(true);
		when(jwtService.generateToken("asha@example.com")).thenReturn("jwt-token");

		ResponseEntity<LoginResponse> response = authService.login(request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody().getToken()).isEqualTo("jwt-token");
	}

	@Test
	void login_rejects_wrongPassword() {

		User user = new User();
		user.setEmail("asha@example.com");
		user.setPassword("hashed");

		LoginRequest request = new LoginRequest();
		request.setEmail("asha@example.com");
		request.setPassword("wrong-password");

		when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong-password", "hashed")).thenReturn(false);

		ResponseEntity<LoginResponse> response = authService.login(request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(response.getBody().getToken()).isNull();
	}

	@Test
	void login_rejects_unknownEmail() {

		LoginRequest request = new LoginRequest();
		request.setEmail("nobody@example.com");
		request.setPassword("whatever");

		when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

		ResponseEntity<LoginResponse> response = authService.login(request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void logout_blacklistsTheTokenId() {

		String bearerToken = "Bearer jwt-token";

		when(jwtService.extractTokenId("jwt-token")).thenReturn("jti-123");
		when(jwtService.extractExpirationInstant("jwt-token")).thenReturn(Instant.now().plusSeconds(3600));

		ResponseEntity<ApiResponse> response = authService.logout(bearerToken);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(tokenBlacklistService).blacklist(eq("jti-123"), any(Instant.class));
	}

	@Test
	void logout_isIdempotent_onAlreadyInvalidToken() {
		// A malformed/expired token has nothing to blacklist — logout should still
		// respond success rather than propagate the parsing exception to the caller.

		when(jwtService.extractTokenId(anyString())).thenThrow(new RuntimeException("malformed token"));

		ResponseEntity<ApiResponse> response = authService.logout("Bearer garbage");

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		verify(tokenBlacklistService, never()).blacklist(anyString(), any(Instant.class));
	}

	@Test
	void logout_rejects_missingBearerPrefix() {

		ResponseEntity<ApiResponse> response = authService.logout(null);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		verify(tokenBlacklistService, never()).blacklist(anyString(), any(Instant.class));
	}
}
