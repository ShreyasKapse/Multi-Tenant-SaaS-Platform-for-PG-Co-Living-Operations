package com.pgmanagement.serviceimpl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pgmanagement.dto.TenantDashboardResponse;
import com.pgmanagement.dto.TenantRequest;
import com.pgmanagement.dto.TenantResponse;
import com.pgmanagement.entity.Payment;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;
import com.pgmanagement.exception.ForbiddenException;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.exception.UnauthorizedException;
import com.pgmanagement.repository.PaymentRepository;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.TenantService;

@Service
@Transactional
public class TenantServiceImpl implements TenantService {

	private final TenantRepository tenantRepository;
	private final RoomRepository roomRepository;
	private final UserRepository userRepository;
	private final PgRepository pgRepository;
	private final PasswordEncoder passwordEncoder;
	private final PaymentRepository paymentRepository;

	public TenantServiceImpl(TenantRepository tenantRepository, RoomRepository roomRepository,
			UserRepository userRepository, PgRepository pgRepository, PasswordEncoder passwordEncoder,
			PaymentRepository paymentRepository) {

		this.tenantRepository = tenantRepository;
		this.roomRepository = roomRepository;
		this.userRepository = userRepository;
		this.pgRepository = pgRepository;
		this.passwordEncoder = passwordEncoder;
		this.paymentRepository = paymentRepository;
	}

	@Override
	public String addTenant(TenantRequest request, String ownerEmail) {

		User owner = userRepository.findByEmail(ownerEmail)
				.orElseThrow(() -> new RuntimeException("Owner not found"));

		Room room = roomRepository.findById(request.getRoomId())
				.orElseThrow(() -> new RuntimeException("Room not found"));

		Pg pg = room.getPg();

		if (!pg.getOwner().getId().equals(owner.getId())) {
			throw new UnauthorizedException("Unauthorized Access");
		}

		if (room.getOccupied() >= room.getCapacity()) {
			throw new RuntimeException("Room is Full");
		}

		// Check if email is already in use
		if (userRepository.findByEmail(request.getEmail()).isPresent()) {
			throw new RuntimeException("Email already in use. A user account with this email already exists.");
		}

		// Determine password (owner-specified or default)
		String rawPassword = (request.getPassword() != null && !request.getPassword().isBlank())
				? request.getPassword()
				: "Temp@123";

		// Automatically create a User account for the tenant
		User tenantUser = new User();
		tenantUser.setFullName(request.getFullName());
		tenantUser.setEmail(request.getEmail());
		tenantUser.setMobile(request.getPhone());
		tenantUser.setPassword(passwordEncoder.encode(rawPassword));
		tenantUser.setRole(UserRole.TENANT);
		userRepository.save(tenantUser);

		// Create the tenant profile
		Tenant tenant = new Tenant();
		tenant.setFullName(request.getFullName());
		tenant.setPhone(request.getPhone());
		tenant.setEmail(request.getEmail());
		tenant.setAadharNumber(request.getAadharNumber());
		tenant.setBed(request.getBed());
		tenant.setMonthlyRent(request.getMonthlyRent());
		tenant.setSecurityDeposit(request.getSecurityDeposit());
		tenant.setJoiningDate(request.getJoiningDate());
		tenant.setStatus("ACTIVE");
		tenant.setRoom(room);
		tenant.setPg(pg);
		tenant.setOwner(owner);
		tenant.setUser(tenantUser);

		tenantRepository.save(tenant);

		room.setOccupied(room.getOccupied() + 1);
		roomRepository.save(room);

		return "Tenant Added Successfully. Login Email: " + request.getEmail() + " | Password: " + rawPassword;
	}

	@Override
	public List<Tenant> getTenants(Long roomId, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("Owner not found"));

		Room room = roomRepository.findById(roomId)
				.orElseThrow(() -> new RuntimeException("Room not found"));

		if (!room.getPg().getOwner().getId().equals(user.getId())) {
			throw new UnauthorizedException("Unauthorized access");
		}

		return tenantRepository.findByRoom(room);
	}

	@Override
	public String removeTenant(Long tenantId, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("User not found"));

		Tenant tenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new RuntimeException("Tenant not found"));

		Room room = tenant.getRoom();

		// Verify ownership
		if (!room.getPg().getOwner().getId().equals(user.getId())) {
			throw new UnauthorizedException("Unauthorized Access");
		}

		// Decrease occupied count safely
		if ("ACTIVE".equals(tenant.getStatus()) && room.getOccupied() > 0) {
			room.setOccupied(room.getOccupied() - 1);
			roomRepository.save(room);
		}

		tenantRepository.delete(tenant);

		return "Tenant Removed Successfully";
	}

	@Override
	public Page<Tenant> getAllTenants(int page, int size, String sort, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		List<Pg> pgs = pgRepository.findByOwner(user);
		List<Room> rooms = roomRepository.findByPgIn(pgs);

		Pageable pageable = PageRequest.of(page, size, Sort.by(sort));

		return tenantRepository.findByRoomIn(rooms, pageable);
	}

	@Override
	public List<Tenant> searchTenant(String fullname, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		List<Pg> pgs = pgRepository.findByOwner(user);
		List<Room> rooms = roomRepository.findByPgIn(pgs);

		return tenantRepository.findByFullNameContainingIgnoreCaseAndRoomIn(fullname, rooms);
	}

	@Override
	public List<TenantResponse> getTenantsByRoom(Long roomId, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("User not found"));

		Room room = roomRepository.findById(roomId)
				.orElseThrow(() -> new RuntimeException("Room not found"));

		if (!room.getPg().getOwner().getId().equals(user.getId())) {
			throw new UnauthorizedException("Unauthorized Access");
		}

		return tenantRepository.findByRoom(room)
				.stream()
				.map(this::convertToResponse)
				.toList();
	}

	@Override
	public Tenant getTenantById(Long tenantId, String requestingEmail) {

		User requestingUser = userRepository.findByEmail(requestingEmail)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		Tenant tenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

		// TENANT role: can only see themselves
		if (requestingUser.getRole() == UserRole.TENANT) {
			if (tenant.getUser() == null || !tenant.getUser().getId().equals(requestingUser.getId())) {
				throw new ForbiddenException("Access denied: you can only view your own profile.");
			}
			return tenant;
		}

		// OWNER role: can only see tenants in their own PGs
		if (!tenant.getRoom().getPg().getOwner().getId().equals(requestingUser.getId())) {
			throw new ResourceNotFoundException("Tenant not found");
		}

		return tenant;
	}

	@Override
	public String updateTenant(Long tenantId, TenantRequest request, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		Tenant tenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

		Room currentRoom = tenant.getRoom();

		if (!currentRoom.getPg().getOwner().getId().equals(user.getId())) {
			throw new ResourceNotFoundException("Tenant not found");
		}

		// Handle room change
		if (!currentRoom.getId().equals(request.getRoomId())) {

			Room newRoom = roomRepository.findById(request.getRoomId())
					.orElseThrow(() -> new ResourceNotFoundException("Target room not found"));

			if (!newRoom.getPg().getOwner().getId().equals(user.getId())) {
				throw new UnauthorizedException("Unauthorized Access to target room");
			}

			if (newRoom.getOccupied() >= newRoom.getCapacity()) {
				throw new RuntimeException("Target room is full");
			}

			// Adjust occupancy on old room only if tenant was active
			if ("ACTIVE".equals(tenant.getStatus())) {
				currentRoom.setOccupied(Math.max(0, currentRoom.getOccupied() - 1));
				roomRepository.save(currentRoom);
				newRoom.setOccupied(newRoom.getOccupied() + 1);
				roomRepository.save(newRoom);
			}

			tenant.setRoom(newRoom);
			tenant.setPg(newRoom.getPg());
		}

		// Handle status change (ACTIVE -> INACTIVE)
		String oldStatus = tenant.getStatus();
		String newStatus = request.getStatus() != null ? request.getStatus() : oldStatus;

		if ("ACTIVE".equals(oldStatus) && "INACTIVE".equals(newStatus)) {
			// Deactivating: free up the bed
			Room r = tenant.getRoom();
			r.setOccupied(Math.max(0, r.getOccupied() - 1));
			roomRepository.save(r);
		} else if ("INACTIVE".equals(oldStatus) && "ACTIVE".equals(newStatus)) {
			// Re-activating: check capacity
			Room r = tenant.getRoom();
			if (r.getOccupied() >= r.getCapacity()) {
				throw new RuntimeException("Room is full, cannot reactivate tenant.");
			}
			r.setOccupied(r.getOccupied() + 1);
			roomRepository.save(r);
		}

		tenant.setFullName(request.getFullName());
		tenant.setPhone(request.getPhone());
		tenant.setEmail(request.getEmail());
		tenant.setAadharNumber(request.getAadharNumber());
		tenant.setBed(request.getBed());
		tenant.setMonthlyRent(request.getMonthlyRent());
		tenant.setSecurityDeposit(request.getSecurityDeposit());
		if (request.getJoiningDate() != null) {
			tenant.setJoiningDate(request.getJoiningDate());
		}
		tenant.setStatus(newStatus);

		// Sync User account name/mobile if linked
		if (tenant.getUser() != null) {
			User tenantUser = tenant.getUser();
			tenantUser.setFullName(request.getFullName());
			tenantUser.setMobile(request.getPhone());
			userRepository.save(tenantUser);
		}

		tenantRepository.save(tenant);

		return "Tenant Updated Successfully";
	}

	@Override
	public TenantDashboardResponse getMyDashboard(String tenantEmail) {

		User tenantUser = userRepository.findByEmail(tenantEmail)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (tenantUser.getRole() != UserRole.TENANT) {
			throw new ForbiddenException("This endpoint is for tenants only.");
		}

		Tenant tenant = tenantRepository.findByUser(tenantUser)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No tenant profile found for your account. Please contact your PG owner."));

		TenantDashboardResponse response = new TenantDashboardResponse();
		response.setTenantId(tenant.getId());
		response.setFullName(tenant.getFullName());
		response.setEmail(tenant.getEmail());
		response.setPhone(tenant.getPhone());
		response.setBed(tenant.getBed());
		response.setMonthlyRent(tenant.getMonthlyRent());
		response.setSecurityDeposit(tenant.getSecurityDeposit());
		response.setStatus(tenant.getStatus());

		if (tenant.getJoiningDate() != null) {
			response.setJoiningDate(tenant.getJoiningDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
		}

		if (tenant.getPg() != null) {
			response.setPgId(tenant.getPg().getId());
			response.setPgName(tenant.getPg().getName());
			response.setPgAddress(tenant.getPg().getAddress());
		}

		if (tenant.getRoom() != null) {
			response.setRoomId(tenant.getRoom().getId());
			response.setRoomNumber(tenant.getRoom().getRoomNumber());
		}

		if (tenant.getOwner() != null) {
			response.setOwnerName(tenant.getOwner().getFullName());
			response.setOwnerContact(tenant.getOwner().getMobile());
		}

		// Find most recent payment
		List<Payment> payments = paymentRepository.findByTenant(tenant);
		if (!payments.isEmpty()) {
			Payment latest = payments.get(payments.size() - 1);
			response.setLastPaymentMonth(latest.getMonth());
			response.setLastPaymentYear(latest.getYear());
			response.setPaymentStatus(latest.getStatus());
		} else {
			response.setPaymentStatus("NOT_GENERATED");
		}

		return response;
	}

	private TenantResponse convertToResponse(Tenant tenant) {

		TenantResponse response = new TenantResponse();

		response.setId(tenant.getId());
		response.setName(tenant.getFullName());
		response.setPhone(tenant.getPhone());
		response.setEmail(tenant.getEmail());

		response.setRoomNumber(tenant.getRoom().getRoomNumber());

		return response;
	}

}