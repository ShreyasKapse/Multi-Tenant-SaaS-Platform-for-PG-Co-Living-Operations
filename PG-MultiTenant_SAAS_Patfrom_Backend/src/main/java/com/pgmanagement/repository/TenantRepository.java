package com.pgmanagement.repository;


import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;

public interface TenantRepository extends JpaRepository<Tenant, Long> {

	List<Tenant> findByRoom(Room room);

	Long countByRoomIn(List<Room> rooms);

	Page<Tenant> findAll(Pageable pageable);

	List<Tenant> findByFullNameContainingIgnoreCase(String fullName);

	List<Tenant> findByFullNameContainingIgnoreCaseAndRoomIn(String fullName, List<Room> rooms);

	Page<Tenant> findByRoomIn(List<Room> rooms, Pageable pageable);

	Optional<Tenant> findByIdAndRoomIn(Long id, List<Room> rooms);

	// Find the tenant account linked to a given user account
	Optional<Tenant> findByUser(User user);

	// For owner: find all active tenants in specific rooms
	List<Tenant> findByRoomInAndStatus(List<Room> rooms, String status);

	// List all tenants in rooms
	List<Tenant> findByRoomIn(List<Room> rooms);
}
