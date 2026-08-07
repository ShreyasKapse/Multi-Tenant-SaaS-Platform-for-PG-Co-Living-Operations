package com.pgmanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.pgmanagement.entity.Payment;
import com.pgmanagement.entity.Tenant;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	List<Payment> findByTenant(Tenant tenant);

	List<Payment> findByTenantIn(List<Tenant> tenants);

	Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

	// Used to check if rent for a month/year was already generated for a tenant
	Optional<Payment> findByTenantAndMonthAndYear(Tenant tenant, String month, Integer year);

	// Used to get all pending payments for a set of tenants (owner view)
	List<Payment> findByTenantInAndStatus(List<Tenant> tenants, String status);
}