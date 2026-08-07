package com.pgmanagement.serviceimpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

	@Mock
	private TenantRepository tenantRepository;

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private PgRepository pgRepository;

	@InjectMocks
	private TenantServiceImpl tenantService;

	private User requestingOwner;
	private List<Pg> ownersPgs;
	private List<Room> ownersRooms;

	@BeforeEach
	void setUp() {
		requestingOwner = new User();
		requestingOwner.setId(1L);
		requestingOwner.setEmail("owner@example.com");

		Pg ownPg = new Pg();
		ownPg.setId(100L);
		ownPg.setOwner(requestingOwner);
		ownersPgs = List.of(ownPg);

		Room ownRoom = new Room();
		ownRoom.setId(200L);
		ownRoom.setPg(ownPg);
		ownersRooms = List.of(ownRoom);
	}

	@Test
	void getAllTenants_onlyQueriesRoomsBelongingToTheRequester() {
		// This is the regression test for the cross-tenant leak: getAllTenants used to
		// call tenantRepository.findAll(pageable) with no scoping at all, returning
		// every tenant across every PG owner on the platform. It must now be scoped
		// through the requester's own PGs -> rooms before hitting the repository.

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(requestingOwner));
		when(pgRepository.findByOwner(requestingOwner)).thenReturn(ownersPgs);
		when(roomRepository.findByPgIn(ownersPgs)).thenReturn(ownersRooms);

		Tenant tenantInOwnRoom = new Tenant();
		tenantInOwnRoom.setId(300L);
		tenantInOwnRoom.setRoom(ownersRooms.get(0));

		Page<Tenant> scopedPage = new PageImpl<>(List.of(tenantInOwnRoom));

		when(tenantRepository.findByRoomIn(eq(ownersRooms), any(Pageable.class))).thenReturn(scopedPage);

		Page<Tenant> result = tenantService.getAllTenants(0, 10, "fullName", "owner@example.com");

		assertThat(result.getContent()).containsExactly(tenantInOwnRoom);

		// The critical assertion: the unscoped findAll(Pageable) must never be called.
		verify(tenantRepository, org.mockito.Mockito.never()).findAll(any(Pageable.class));
		verify(tenantRepository).findByRoomIn(eq(ownersRooms), any(Pageable.class));
	}

	@Test
	void getAllTenants_passesOnlyTheRequestersRooms_notAnyoneElses() {
		// Belt-and-braces: capture exactly what room list was scoped against, and
		// confirm it's derived from *this* owner's PGs, not a global list.

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(requestingOwner));
		when(pgRepository.findByOwner(requestingOwner)).thenReturn(ownersPgs);
		when(roomRepository.findByPgIn(ownersPgs)).thenReturn(ownersRooms);
		when(tenantRepository.findByRoomIn(any(), any(Pageable.class))).thenReturn(Page.empty());

		tenantService.getAllTenants(0, 10, "fullName", "owner@example.com");

		ArgumentCaptor<List<Room>> roomsCaptor = ArgumentCaptor.forClass(List.class);
		verify(tenantRepository).findByRoomIn(roomsCaptor.capture(), any(Pageable.class));

		assertThat(roomsCaptor.getValue()).isEqualTo(ownersRooms);
	}

	@Test
	void searchTenant_onlyQueriesRoomsBelongingToTheRequester() {
		// Same class of bug, same fix, for the search endpoint.

		when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(requestingOwner));
		when(pgRepository.findByOwner(requestingOwner)).thenReturn(ownersPgs);
		when(roomRepository.findByPgIn(ownersPgs)).thenReturn(ownersRooms);
		when(tenantRepository.findByFullNameContainingIgnoreCaseAndRoomIn("Asha", ownersRooms))
				.thenReturn(List.of());

		tenantService.searchTenant("Asha", "owner@example.com");

		verify(tenantRepository).findByFullNameContainingIgnoreCaseAndRoomIn("Asha", ownersRooms);
		verify(tenantRepository, org.mockito.Mockito.never()).findByFullNameContainingIgnoreCase(any());
	}
}
