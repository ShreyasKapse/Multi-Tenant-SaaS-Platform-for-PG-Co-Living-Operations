package com.pgmanagement.serviceimpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.User;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PgRepository pgRepository;

	@InjectMocks
	private UserServiceImpl userService;

	@Test
	void deleteUser_isBlocked_whenTargetIsTheRequesterThemself() {

		User self = new User();
		self.setId(1L);
		self.setEmail("me@example.com");

		when(userRepository.findById(1L)).thenReturn(Optional.of(self));

		assertThatThrownBy(() -> userService.deleteUser(1L, "me@example.com"))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("cannot delete your own account");

		verify(userRepository, never()).delete(any(User.class));
	}

	@Test
	void deleteUser_selfCheck_isCaseInsensitiveOnEmail() {

		User self = new User();
		self.setId(1L);
		self.setEmail("Me@Example.com");

		when(userRepository.findById(1L)).thenReturn(Optional.of(self));

		assertThatThrownBy(() -> userService.deleteUser(1L, "me@example.com"))
				.isInstanceOf(RuntimeException.class);
	}

	@Test
	void deleteUser_isBlocked_whenTargetStillOwnsPgs() {

		User owner = new User();
		owner.setId(2L);
		owner.setEmail("owner@example.com");

		when(userRepository.findById(2L)).thenReturn(Optional.of(owner));
		when(pgRepository.findByOwner(owner)).thenReturn(List.of(new Pg()));

		assertThatThrownBy(() -> userService.deleteUser(2L, "admin@example.com"))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("still owns PGs");

		verify(userRepository, never()).delete(any(User.class));
	}

	@Test
	void deleteUser_succeeds_forSomeoneElseWithNoPgs() {

		User target = new User();
		target.setId(3L);
		target.setEmail("tenant@example.com");

		when(userRepository.findById(3L)).thenReturn(Optional.of(target));
		when(pgRepository.findByOwner(target)).thenReturn(List.of());

		String result = userService.deleteUser(3L, "admin@example.com");

		assertThat(result).isEqualTo("User Deleted Successfully");
		verify(userRepository).delete(target);
	}
}
