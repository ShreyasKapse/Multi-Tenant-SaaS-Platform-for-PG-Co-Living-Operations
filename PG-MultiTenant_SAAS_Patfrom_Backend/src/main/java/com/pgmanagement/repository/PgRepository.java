package com.pgmanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.User;

public interface PgRepository extends JpaRepository<Pg, Long> {

	List<Pg> findByOwner(User owner);

	Optional<Pg> findByIdAndOwner(Long id, User owner);

	Long countByOwner(User owner);

	Page<Pg> findByOwner(User owner, Pageable pageable);

	List<Pg> findByNameContainingIgnoreCase(String keyword);
}