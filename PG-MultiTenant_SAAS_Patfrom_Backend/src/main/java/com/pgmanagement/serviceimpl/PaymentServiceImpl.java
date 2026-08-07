package com.pgmanagement.serviceimpl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pgmanagement.dto.GenerateRentRequest;
import com.pgmanagement.dto.PaymentRequest;
import com.pgmanagement.entity.Payment;
import com.pgmanagement.entity.PaymentMethod;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;
import com.pgmanagement.exception.ForbiddenException;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.PaymentRepository;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.PaymentService;

@Service
@Transactional
public class PaymentServiceImpl implements PaymentService {

	private final PaymentRepository paymentRepository;
	private final TenantRepository tenantRepository;
	private final UserRepository userRepository;
	private final PgRepository pgRepository;
	private final RoomRepository roomRepository;

	public PaymentServiceImpl(PaymentRepository paymentRepository, TenantRepository tenantRepository,
			UserRepository userRepository, PgRepository pgRepository, RoomRepository roomRepository) {

		this.paymentRepository = paymentRepository;
		this.tenantRepository = tenantRepository;
		this.userRepository = userRepository;
		this.pgRepository = pgRepository;
		this.roomRepository = roomRepository;
	}

	@Override
	public String addPayment(PaymentRequest request, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("User not found"));

		Tenant tenant = tenantRepository.findById(request.getTenantId())
				.orElseThrow(() -> new RuntimeException("Tenant not found"));

		// Only the owner of this tenant's PG can add a manual payment
		if (!tenant.getRoom().getPg().getOwner().getId().equals(user.getId())) {
			throw new ForbiddenException("Unauthorized Access");
		}

		Payment payment = new Payment();
		payment.setMonth(request.getMonth());
		payment.setYear(request.getYear());
		payment.setAmount(request.getAmount());
		payment.setPaymentDate(java.time.LocalDate.now());
		payment.setStatus("PAID");
		payment.setPaymentMethod(PaymentMethod.CASH);
		payment.setTenant(tenant);
		paymentRepository.save(payment);

		return "Payment Added Successfully";
	}

	@Override
	public List<Payment> getPaymentsByTenant(Long tenantId, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("User not found"));

		Tenant tenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new RuntimeException("Tenant not found"));

		// Allow both the owner AND the tenant themselves
		if (user.getRole() == UserRole.TENANT) {
			if (tenant.getUser() == null || !tenant.getUser().getId().equals(user.getId())) {
				throw new ForbiddenException("Access denied: you can only view your own payments.");
			}
		} else {
			// Owner access check
			if (!tenant.getRoom().getPg().getOwner().getId().equals(user.getId())) {
				throw new ForbiddenException("Unauthorized Access");
			}
		}

		return paymentRepository.findByTenant(tenant);
	}

	@Override
	public List<Payment> getMyPayments(String tenantEmail) {

		User tenantUser = userRepository.findByEmail(tenantEmail)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (tenantUser.getRole() != UserRole.TENANT) {
			throw new ForbiddenException("This endpoint is only for tenants.");
		}

		Tenant tenant = tenantRepository.findByUser(tenantUser)
				.orElseThrow(() -> new ResourceNotFoundException("No tenant profile found for your account."));

		return paymentRepository.findByTenant(tenant);
	}

	private Payment getOwnedPaymentOrThrow(Long id, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		Payment payment = paymentRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

		if (!payment.getTenant().getRoom().getPg().getOwner().getId().equals(user.getId())) {
			throw new ResourceNotFoundException("Payment not found");
		}

		return payment;
	}

	@Override
	public Payment getPaymentById(Long id, String email) {

		return getOwnedPaymentOrThrow(id, email);
	}

	@Override
	public String updatePayment(Long id, PaymentRequest request, String email) {

		Payment payment = getOwnedPaymentOrThrow(id, email);

		// tenantId in the request must match the payment's existing tenant —
		// moving a payment to a different tenant isn't a supported operation.
		if (!payment.getTenant().getId().equals(request.getTenantId())) {
			throw new RuntimeException("Cannot reassign a payment to a different tenant");
		}

		payment.setMonth(request.getMonth());
		payment.setYear(request.getYear());
		payment.setAmount(request.getAmount());

		paymentRepository.save(payment);

		return "Payment Updated Successfully";
	}

	@Override
	public String deletePayment(Long id, String email) {

		Payment payment = getOwnedPaymentOrThrow(id, email);

		paymentRepository.delete(payment);

		return "Payment Deleted Successfully";
	}

	@Override
	public String generateRent(GenerateRentRequest request, String ownerEmail) {

		User owner = userRepository.findByEmail(ownerEmail)
				.orElseThrow(() -> new ResourceNotFoundException("Owner not found"));

		List<Pg> pgs = pgRepository.findByOwner(owner);
		List<Room> rooms = roomRepository.findByPgIn(pgs);
		List<Tenant> activeTenants = tenantRepository.findByRoomInAndStatus(rooms, "ACTIVE");

		int generated = 0;
		int skipped = 0;

		List<Payment> toSave = new ArrayList<>();

		for (Tenant tenant : activeTenants) {
			// Skip if payment already exists for this month/year
			boolean exists = paymentRepository
					.findByTenantAndMonthAndYear(tenant, request.getMonth(), request.getYear())
					.isPresent();
			if (exists) {
				skipped++;
				continue;
			}

			Payment payment = new Payment();
			payment.setTenant(tenant);
			payment.setMonth(request.getMonth());
			payment.setYear(request.getYear());
			payment.setAmount(tenant.getMonthlyRent() != null ? tenant.getMonthlyRent() : 0.0);
			payment.setStatus("PENDING");
			payment.setPaymentMethod(PaymentMethod.CASH);
			toSave.add(payment);
			generated++;
		}

		paymentRepository.saveAll(toSave);

		return "Rent generated for " + generated + " tenants. Skipped " + skipped + " (already exists).";
	}

	@Override
	public List<Payment> getPendingPayments(String ownerEmail) {

		User owner = userRepository.findByEmail(ownerEmail)
				.orElseThrow(() -> new ResourceNotFoundException("Owner not found"));

		List<Pg> pgs = pgRepository.findByOwner(owner);
		List<Room> rooms = roomRepository.findByPgIn(pgs);
		List<Tenant> tenants = tenantRepository.findByRoomInAndStatus(rooms, "ACTIVE");

		return paymentRepository.findByTenantInAndStatus(tenants, "PENDING");
	}
}
