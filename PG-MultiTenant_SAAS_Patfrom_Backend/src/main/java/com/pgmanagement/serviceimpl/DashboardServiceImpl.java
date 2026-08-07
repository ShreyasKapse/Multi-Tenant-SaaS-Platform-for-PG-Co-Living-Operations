package com.pgmanagement.serviceimpl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.pgmanagement.dto.DashboardResponse;
import com.pgmanagement.entity.*;
import com.pgmanagement.repository.*;
import com.pgmanagement.service.DashboardService;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final UserRepository userRepository;
    private final PgRepository pgRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final PaymentRepository paymentRepository;

    public DashboardServiceImpl(UserRepository userRepository,
                                PgRepository pgRepository,
                                RoomRepository roomRepository,
                                TenantRepository tenantRepository,
                                PaymentRepository paymentRepository) {

        this.userRepository = userRepository;
        this.pgRepository = pgRepository;
        this.roomRepository = roomRepository;
        this.tenantRepository = tenantRepository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    public DashboardResponse getDashboard(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Pg> pgs = pgRepository.findByOwner(user);

        List<Room> rooms = roomRepository.findByPgIn(pgs);

        List<Tenant> tenants = rooms.stream()
                .flatMap(room -> tenantRepository.findByRoom(room).stream())
                .toList();

        List<Payment> payments = paymentRepository.findByTenantIn(tenants);

        DashboardResponse response = new DashboardResponse();

        response.setTotalPgs((long) pgs.size());

        response.setTotalRooms((long) rooms.size());

        response.setTotalTenants((long) tenants.size());

        long occupied = rooms.stream()
                .filter(room -> room.getOccupied() > 0)
                .count();

        response.setOccupiedRooms(occupied);

        response.setVacantRooms((long) rooms.size() - occupied);

        double totalRent = payments.stream()
                .mapToDouble(Payment::getAmount)
                .sum();

        response.setTotalRentCollected(totalRent);

        return response;
    }
}