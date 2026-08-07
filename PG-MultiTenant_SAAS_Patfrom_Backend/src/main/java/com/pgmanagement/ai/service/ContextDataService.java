package com.pgmanagement.ai.service;

import java.util.List;
import java.util.StringJoiner;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.pgmanagement.entity.Complaint;
import com.pgmanagement.entity.Payment;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;
import com.pgmanagement.repository.ComplaintRepository;
import com.pgmanagement.repository.PaymentRepository;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;

/**
 * Fetches role-aware application data and formats it as a compact, human
 * readable context string that is handed to the {@link PromptBuilder}.
 *
 * <p>
 * It enforces the same ownership scoping rules as the rest of the
 * application so a user can only ever inject their own data into the prompt —
 * never another tenant's or owner's data.
 */
@Service
@Transactional(readOnly = true)
public class ContextDataService {

    private final PgRepository pgRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final PaymentRepository paymentRepository;
    private final ComplaintRepository complaintRepository;

    public ContextDataService(PgRepository pgRepository,
            RoomRepository roomRepository,
            TenantRepository tenantRepository,
            PaymentRepository paymentRepository,
            ComplaintRepository complaintRepository) {
        this.pgRepository = pgRepository;
        this.roomRepository = roomRepository;
        this.tenantRepository = tenantRepository;
        this.paymentRepository = paymentRepository;
        this.complaintRepository = complaintRepository;
    }

    /**
     * Builds the role-specific context string for the given user.
     */
    public String buildContext(User user) {
        return switch (user.getRole()) {
            case TENANT -> tenantContext(user);
            case OWNER, SUPER_ADMIN, PROPERTY_MANAGER, WARDEN -> ownerContext(user);
            case SECURITY, HOUSEKEEPING -> staffContext(user);
            default -> "No specific application data available for this role.";
        };
    }

    // ---------------------------------------------------------------
    // TENANT context
    // ---------------------------------------------------------------
    private String tenantContext(User user) {
        Tenant tenant = tenantRepository.findByUser(user).orElse(null);
        if (tenant == null) {
            return "No tenant profile is linked to this account.";
        }

        StringJoiner sj = new StringJoiner("\n");
        sj.add("Tenant: " + safe(tenant.getFullName()));
        sj.add("Phone: " + safe(tenant.getPhone()));
        sj.add("Status: " + safe(tenant.getStatus()));
        sj.add("Monthly Rent: " + money(tenant.getMonthlyRent()));
        sj.add("Security Deposit: " + money(tenant.getSecurityDeposit()));
        sj.add("Joining Date: " + safe(tenant.getJoiningDate()));

        if (tenant.getPg() != null) {
            sj.add("PG Name: " + safe(tenant.getPg().getName()));
            sj.add("PG Address: " + safe(tenant.getPg().getAddress()));
        }
        if (tenant.getRoom() != null) {
            sj.add("Room Number: " + safe(tenant.getRoom().getRoomNumber()));
            sj.add("Bed: " + safe(tenant.getBed()));
            sj.add("Room Rent: " + money(tenant.getRoom().getRent()));
        }
        if (tenant.getOwner() != null) {
            sj.add("Owner Name: " + safe(tenant.getOwner().getFullName()));
            sj.add("Owner Contact: " + safe(tenant.getOwner().getMobile()));
        }

        // Payments
        List<Payment> payments = paymentRepository.findByTenant(tenant);
        if (payments.isEmpty()) {
            sj.add("Payment History: No payments recorded yet.");
        } else {
            sj.add("Payment History:");
            for (Payment p : payments) {
                sj.add("  - " + safe(p.getMonth()) + " " + safe(p.getYear())
                        + " | Amount: " + money(p.getAmount())
                        + " | Status: " + safe(p.getStatus())
                        + " | Date: " + safe(p.getPaymentDate()));
            }
        }

        // Complaints
        List<Complaint> complaints = complaintRepository.findByTenantOrderByCreatedAtDesc(tenant);
        if (complaints.isEmpty()) {
            sj.add("Complaints: None raised.");
        } else {
            sj.add("Complaints:");
            for (Complaint c : complaints) {
                sj.add("  - " + safe(c.getTitle()) + " | Status: " + safe(c.getStatus())
                        + " | Raised: " + safe(c.getCreatedAt()));
            }
        }

        return sj.toString();
    }

    // ---------------------------------------------------------------
    // OWNER / manager context
    // ---------------------------------------------------------------
    private String ownerContext(User user) {
        List<Pg> pgs = pgRepository.findByOwner(user);
        if (pgs.isEmpty()) {
            return "This account does not own any PG yet.";
        }

        StringJoiner sj = new StringJoiner("\n");
        sj.add("Owner: " + safe(user.getFullName()));
        sj.add("Number of PGs: " + pgs.size());

        int totalRooms = 0;
        int totalTenants = 0;
        int occupiedRooms = 0;
        long pendingComplaints = 0;
        double totalCollected = 0.0;

        for (Pg pg : pgs) {
            sj.add("");
            sj.add("PG: " + safe(pg.getName()) + " | " + safe(pg.getAddress()));

            List<Room> rooms = roomRepository.findByPg(pg);
            totalRooms += rooms.size();
            for (Room room : rooms) {
                occupiedRooms += (room.getOccupied() != null && room.getOccupied() > 0) ? 1 : 0;
                List<Tenant> tenantsInRoom = tenantRepository.findByRoom(room);
                totalTenants += tenantsInRoom.size();
                sj.add("  Room " + safe(room.getRoomNumber()) + ": capacity " + room.getCapacity()
                        + ", occupied " + room.getOccupied() + ", rent " + money(room.getRent()));
            }

            // Pending complaints for this PG's tenants
            List<Room> pgRooms = roomRepository.findByPg(pg);
            List<Tenant> pgTenants = tenantRepository.findByRoomIn(pgRooms);
            List<Complaint> pgComplaints = complaintRepository.findByTenantInOrderByCreatedAtDesc(pgTenants);
            long pgPending = pgComplaints.stream().filter(c -> "PENDING".equalsIgnoreCase(c.getStatus())).count();
            pendingComplaints += pgPending;
            if (pgPending > 0) {
                sj.add("  Pending complaints: " + pgPending);
            }

            // Payments for this PG's tenants
            List<Payment> pgPayments = paymentRepository.findByTenantIn(pgTenants);
            long pendingRents = pgPayments.stream().filter(p -> "PENDING".equalsIgnoreCase(p.getStatus())).count();
            if (pendingRents > 0) {
                sj.add("  Pending rent records: " + pendingRents);
            }
            totalCollected += pgPayments.stream()
                    .filter(p -> "PAID".equalsIgnoreCase(p.getStatus()))
                    .mapToDouble(Payment::getAmount).sum();
        }

        // Summary block
        sj.add("");
        sj.add("Summary:");
        sj.add("  Total rooms: " + totalRooms);
        sj.add("  Occupied rooms: " + occupiedRooms);
        sj.add("  Vacant rooms: " + (totalRooms - occupiedRooms));
        sj.add("  Total tenants: " + totalTenants);
        sj.add("  Pending complaints: " + pendingComplaints);
        sj.add("  Total rent collected (PAID): " + money(totalCollected));

        return sj.toString();
    }

    // ---------------------------------------------------------------
    // STAFF context (SECURITY / HOUSEKEEPING)
    // ---------------------------------------------------------------
    private String staffContext(User user) {
        // The current data model doesn't have a direct "assigned work" table for
        // staff. We provide a best-effort summary of the complaints across the PGs
        // the staff user is associated with (via their owner link if any). If none
        // is found, we say so honestly rather than inventing data.
        List<Pg> pgs = pgRepository.findByOwner(user);
        if (pgs.isEmpty()) {
            return "No PGs are currently associated with this staff account. "
                    + "Assigned work and complaint summaries are not available.";
        }

        StringJoiner sj = new StringJoiner("\n");
        sj.add("Staff: " + safe(user.getFullName()));
        sj.add("Role: " + safe(user.getRole()));

        for (Pg pg : pgs) {
            List<Room> rooms = roomRepository.findByPg(pg);
            List<Tenant> tenants = tenantRepository.findByRoomIn(rooms);
            List<Complaint> complaints = complaintRepository.findByTenantInOrderByCreatedAtDesc(tenants);
            long pending = complaints.stream().filter(c -> "PENDING".equalsIgnoreCase(c.getStatus())).count();

            sj.add("");
            sj.add("PG: " + safe(pg.getName()));
            sj.add("  Total complaints: " + complaints.size());
            sj.add("  Pending complaints: " + pending);
            for (Complaint c : complaints) {
                sj.add("    - " + safe(c.getTitle()) + " | Status: " + safe(c.getStatus())
                        + " | Raised: " + safe(c.getCreatedAt()));
            }
        }

        return sj.toString();
    }

    private String safe(Object value) {
        return value == null ? "N/A" : String.valueOf(value);
    }

    private String money(Double amount) {
        if (amount == null) {
            return "N/A";
        }
        return "₹" + String.format("%.2f", amount);
    }
}
