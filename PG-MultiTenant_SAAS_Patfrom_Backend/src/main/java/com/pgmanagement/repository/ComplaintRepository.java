package com.pgmanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.pgmanagement.entity.Complaint;
import com.pgmanagement.entity.Tenant;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

	// Tenant sees only their own complaints
	List<Complaint> findByTenantOrderByCreatedAtDesc(Tenant tenant);

	// Owner sees all complaints from tenants in their PGs
	List<Complaint> findByTenantInOrderByCreatedAtDesc(List<Tenant> tenants);
}
