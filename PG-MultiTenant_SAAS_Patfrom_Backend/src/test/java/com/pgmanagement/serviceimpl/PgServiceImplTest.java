package com.pgmanagement.serviceimpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.pgmanagement.dto.PgRequest;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.User;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PgServiceImplTest {

	@Mock
	private PgRepository pgRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private RoomRepository roomRepository;

	@InjectMocks
	private PgServiceImpl pgService;

	private User owner;
	private Pg pg;

	@BeforeEach
	void setUp() {
		owner = new User();
		owner.setId(1L);
		owner.setEmail("owner@example.com");

		pg = new Pg();
		pg.setId(10L);
		pg.setName("Sunrise PG");
		pg.setOwner(owner);
	}

	@Test
	void getPgById_returnsPg_whenCallerOwnsIt() {

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));
		when(pgRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.of(pg));

		Pg result = pgService.getPgById(10L, "owner@example.com");

		assertThat(result.getName()).isEqualTo("Sunrise PG");
	}

	@Test
	void getPgById_throwsNotFound_whenPgBelongsToSomeoneElse() {
		// findByIdAndOwner returns empty for a PG that exists but isn't this user's —
		// deliberately indistinguishable from "doesn't exist" to avoid leaking existence.

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));
		when(pgRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> pgService.getPgById(10L, "owner@example.com"))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void updatePg_savesChanges_whenOwned() {

		PgRequest request = new PgRequest();
		request.setName("Renamed PG");
		request.setAddress("123 Main St");
		request.setCity("Pune");
		request.setState("Maharashtra");
		request.setPincode("411001");

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));
		when(pgRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.of(pg));

		String result = pgService.updatePg(10L, request, "owner@example.com");

		assertThat(result).isEqualTo("PG Updated Successfully");
		assertThat(pg.getName()).isEqualTo("Renamed PG");
		verify(pgRepository).save(pg);
	}

	@Test
	void deletePg_succeeds_whenNoRoomsExist() {

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));
		when(pgRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.of(pg));
		when(roomRepository.findByPg(pg)).thenReturn(List.of());

		String result = pgService.deletePg(10L, "owner@example.com");

		assertThat(result).isEqualTo("PG Deleted Successfully");
		verify(pgRepository).delete(pg);
	}

	@Test
	void deletePg_isBlocked_whenRoomsStillExist() {

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));
		when(pgRepository.findByIdAndOwner(10L, owner)).thenReturn(Optional.of(pg));
		when(roomRepository.findByPg(pg)).thenReturn(List.of(new Room()));

		assertThatThrownBy(() -> pgService.deletePg(10L, "owner@example.com"))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("still has rooms");

		verify(pgRepository, never()).delete(any(Pg.class));
	}
}
