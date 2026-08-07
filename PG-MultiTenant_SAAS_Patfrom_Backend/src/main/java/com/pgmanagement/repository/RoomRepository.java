package com.pgmanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.User;

public interface RoomRepository extends JpaRepository<Room, Long> {

	List<Room> findByPg(Pg pg);

	Optional<Room> findByIdAndPg(Long id, Pg pg);

	Long countByPgIn(List<Pg> pgs);

	List<Room> findByPgIn(List<Pg> pgs);

//	Page<Pg> findByOwner(User owner, Pageable pageable);

//	List<Pg> findByNameContainingIgnoreCase(String roomNumber);
	Page<Room> findByPg(Pg pg, Pageable pageable);

	List<Room> findByRoomNumberContainingIgnoreCase(String roomNumber);
}