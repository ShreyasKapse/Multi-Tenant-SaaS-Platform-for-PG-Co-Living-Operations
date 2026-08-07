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

import com.pgmanagement.dto.RoomRequest;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class RoomServiceImplTest {

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private PgRepository pgRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private TenantRepository tenantRepository;

	@InjectMocks
	private RoomServiceImpl roomService;

	private User owner;
	private Pg pg;
	private Room room;

	@BeforeEach
	void setUp() {
		owner = new User();
		owner.setId(1L);
		owner.setEmail("owner@example.com");

		pg = new Pg();
		pg.setId(50L);
		pg.setOwner(owner);

		room = new Room();
		room.setId(500L);
		room.setPg(pg);
		room.setCapacity(4);
		room.setOccupied(3);

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(owner));
	}

	@Test
	void updateRoom_rejects_whenNewCapacityIsBelowCurrentOccupancy() {

		when(roomRepository.findById(500L)).thenReturn(Optional.of(room));

		RoomRequest request = new RoomRequest();
		request.setPgId(50L);
		request.setRoomNumber("101");
		request.setCapacity(2); // below the 3 already occupied
		request.setRent(5000.0);

		assertThatThrownBy(() -> roomService.updateRoom(500L, request, "owner@example.com"))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("less than currently occupied");

		verify(roomRepository, never()).save(any(Room.class));
	}

	@Test
	void updateRoom_succeeds_whenNewCapacityIsAtOrAboveOccupancy() {

		when(roomRepository.findById(500L)).thenReturn(Optional.of(room));

		RoomRequest request = new RoomRequest();
		request.setPgId(50L);
		request.setRoomNumber("101");
		request.setCapacity(3); // exactly the occupied count — allowed
		request.setRent(5000.0);

		String result = roomService.updateRoom(500L, request, "owner@example.com");

		assertThat(result).isEqualTo("Room Updated Successfully");
		assertThat(room.getCapacity()).isEqualTo(3);
		verify(roomRepository).save(room);
	}

	@Test
	void deleteRoom_isBlocked_whenTenantsStillExist() {

		when(roomRepository.findById(500L)).thenReturn(Optional.of(room));
		when(tenantRepository.findByRoom(room)).thenReturn(List.of(new Tenant()));

		assertThatThrownBy(() -> roomService.deleteRoom(500L, "owner@example.com"))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("still has tenants");

		verify(roomRepository, never()).delete(any(Room.class));
	}

	@Test
	void deleteRoom_succeeds_whenNoTenantsExist() {

		when(roomRepository.findById(500L)).thenReturn(Optional.of(room));
		when(tenantRepository.findByRoom(room)).thenReturn(List.of());

		String result = roomService.deleteRoom(500L, "owner@example.com");

		assertThat(result).isEqualTo("Room Deleted Successfully");
		verify(roomRepository).delete(room);
	}
}
