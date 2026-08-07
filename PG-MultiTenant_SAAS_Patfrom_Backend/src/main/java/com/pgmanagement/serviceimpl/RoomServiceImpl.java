package com.pgmanagement.serviceimpl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.pgmanagement.dto.RoomRequest;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.Room;
import com.pgmanagement.entity.User;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.RoomService;

@Service
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final PgRepository pgRepository;
    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;

    public RoomServiceImpl(RoomRepository roomRepository,
                           PgRepository pgRepository, UserRepository userRepository,
                           TenantRepository tenantRepository) {

        this.roomRepository = roomRepository;
        this.pgRepository = pgRepository;
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
    }

    private User getUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Room getOwnedRoomOrThrow(Long id, String email) {

        User user = getUserByEmail(email);

        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        if (!room.getPg().getOwner().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Room not found");
        }

        return room;
    }

    @Override
    public String addRoom(RoomRequest request , String email) {
    	User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Owner not found"));

        Pg pg = pgRepository.findByIdAndOwner(request.getPgId(), user)
                .orElseThrow(() -> new RuntimeException("PG not found"));

        Room room = new Room();

        room.setRoomNumber(request.getRoomNumber());
        room.setCapacity(request.getCapacity());
        room.setOccupied(0);
        room.setRent(request.getRent());
        room.setPg(pg);

        roomRepository.save(room);

        return "Room Added Successfully";
    }

    @Override
    public List<Room> getRoomsByPg(Long pgId, String email) {

        User user = getUserByEmail(email);

        Pg pg = pgRepository.findByIdAndOwner(pgId, user)
                .orElseThrow(() -> new ResourceNotFoundException("PG not found or you do not have access to it"));

        return roomRepository.findByPg(pg);
    }

    @Override
    public Room getRoomById(Long id, String email) {

        return getOwnedRoomOrThrow(id, email);
    }

    @Override
    public String updateRoom(Long id, RoomRequest request, String email) {

        Room room = getOwnedRoomOrThrow(id, email);

        User user = getUserByEmail(email);

        // Allow moving the room to a different PG owned by the same user
        if (!room.getPg().getId().equals(request.getPgId())) {

            Pg newPg = pgRepository.findByIdAndOwner(request.getPgId(), user)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Target PG not found or you do not have access to it"));

            room.setPg(newPg);
        }

        if (request.getCapacity() < room.getOccupied()) {
            throw new RuntimeException(
                    "New capacity (" + request.getCapacity() + ") is less than currently occupied beds ("
                            + room.getOccupied() + ")");
        }

        room.setRoomNumber(request.getRoomNumber());
        room.setCapacity(request.getCapacity());
        room.setRent(request.getRent());

        roomRepository.save(room);

        return "Room Updated Successfully";
    }

    @Override
    public String deleteRoom(Long id, String email) {

        Room room = getOwnedRoomOrThrow(id, email);

        if (!tenantRepository.findByRoom(room).isEmpty()) {
            throw new RuntimeException(
                    "Cannot delete a room that still has tenants. Remove its tenants first.");
        }

        roomRepository.delete(room);

        return "Room Deleted Successfully";
    }
}