package com.pgmanagement.serviceimpl;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pgmanagement.dto.ComplaintRequest;
import com.pgmanagement.dto.ComplaintResponse;
import com.pgmanagement.entity.Complaint;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;
import com.pgmanagement.exception.ForbiddenException;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.ComplaintRepository;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.ComplaintService;

@Service
@Transactional
public class ComplaintServiceImpl implements ComplaintService {

	private final ComplaintRepository complaintRepository;
	private final TenantRepository tenantRepository;
	private final UserRepository userRepository;
	private final PgRepository pgRepository;
	private final RoomRepository roomRepository;

	public ComplaintServiceImpl(ComplaintRepository complaintRepository, TenantRepository tenantRepository,
			UserRepository userRepository, PgRepository pgRepository, RoomRepository roomRepository) {
		this.complaintRepository = complaintRepository;
		this.tenantRepository = tenantRepository;
		this.userRepository = userRepository;
		this.pgRepository = pgRepository;
		this.roomRepository = roomRepository;
	}

	@Override
	public ComplaintResponse raiseComplaint(ComplaintRequest request, String tenantEmail) {

		User tenantUser = userRepository.findByEmail(tenantEmail)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (tenantUser.getRole() != UserRole.TENANT) {
			throw new ForbiddenException("Only tenants can raise complaints.");
		}

		Tenant tenant = tenantRepository.findByUser(tenantUser)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant profile not found."));

		Complaint complaint = new Complaint();
		complaint.setTitle(request.getTitle());
		complaint.setDescription(request.getDescription());
		complaint.setStatus("PENDING");
		complaint.setCreatedAt(LocalDate.now());
		complaint.setTenant(tenant);

		complaintRepository.save(complaint);

		return toResponse(complaint);
	}

	@Override
	public List<ComplaintResponse> getMyComplaints(String tenantEmail) {

		User tenantUser = userRepository.findByEmail(tenantEmail)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (tenantUser.getRole() != UserRole.TENANT) {
			throw new ForbiddenException("Only tenants can access this endpoint.");
		}

		Tenant tenant = tenantRepository.findByUser(tenantUser)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant profile not found."));

		return complaintRepository.findByTenantOrderByCreatedAtDesc(tenant)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public List<ComplaintResponse> getComplaintsForOwner(String ownerEmail) {

		User owner = userRepository.findByEmail(ownerEmail)
				.orElseThrow(() -> new ResourceNotFoundException("Owner not found"));

		List<Pg> pgs = pgRepository.findByOwner(owner);
		List<Room> rooms = roomRepository.findByPgIn(pgs);
		List<Tenant> tenants = tenantRepository.findByRoomIn(rooms);

		return complaintRepository.findByTenantInOrderByCreatedAtDesc(tenants)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	@Override
	public ComplaintResponse resolveComplaint(Long complaintId, String ownerEmail) {

		User owner = userRepository.findByEmail(ownerEmail)
				.orElseThrow(() -> new ResourceNotFoundException("Owner not found"));

		Complaint complaint = complaintRepository.findById(complaintId)
				.orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));

		// Verify the complaint belongs to a tenant in this owner's PG
		Tenant tenant = complaint.getTenant();
		if (!tenant.getRoom().getPg().getOwner().getId().equals(owner.getId())) {
			throw new ForbiddenException("Unauthorized: this complaint does not belong to your PG.");
		}

		complaint.setStatus("RESOLVED");
		complaintRepository.save(complaint);

		return toResponse(complaint);
	}

	private ComplaintResponse toResponse(Complaint complaint) {
		ComplaintResponse response = new ComplaintResponse();
		response.setId(complaint.getId());
		response.setTitle(complaint.getTitle());
		response.setDescription(complaint.getDescription());
		response.setStatus(complaint.getStatus());
		response.setCreatedAt(complaint.getCreatedAt() != null ? complaint.getCreatedAt().toString() : null);

		Tenant tenant = complaint.getTenant();
		if (tenant != null) {
			response.setTenantId(tenant.getId());
			response.setTenantName(tenant.getFullName());
			response.setTenantPhone(tenant.getPhone());

			if (tenant.getPg() != null) {
				response.setPgName(tenant.getPg().getName());
			}
			if (tenant.getRoom() != null) {
				response.setRoomNumber(tenant.getRoom().getRoomNumber());
			}
		}

		return response;
	}
}
