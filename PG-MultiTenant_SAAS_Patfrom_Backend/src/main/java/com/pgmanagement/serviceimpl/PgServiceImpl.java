package com.pgmanagement.serviceimpl;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.pgmanagement.dto.PgRequest;
import com.pgmanagement.entity.Pg;
import com.pgmanagement.entity.User;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.RoomRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.PgService;

@Service
public class PgServiceImpl implements PgService {

    private final PgRepository pgRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;

    public PgServiceImpl(PgRepository pgRepository,
                         UserRepository userRepository,
                         RoomRepository roomRepository) {

        this.pgRepository = pgRepository;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
    }

    private User getOwnerByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Owner not found"));
    }

    private Pg getOwnedPgOrThrow(Long id, String email) {

        User owner = getOwnerByEmail(email);

        return pgRepository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new ResourceNotFoundException("PG not found or you do not have access to it"));
    }

    @Override
    public String addPg(PgRequest request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Owner not found"));

        Pg pg = new Pg();

        pg.setName(request.getName());
        pg.setAddress(request.getAddress());
        pg.setCity(request.getCity());
        pg.setState(request.getState());
        pg.setPincode(request.getPincode());

        pg.setOwner(owner);

        pgRepository.save(pg);

        return "PG Added Successfully";
    }

    @Override
    public List<Pg> getMyPgs() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Owner not found"));

        return pgRepository.findByOwner(owner);

    }

    @Override
    public Pg getPgById(Long id, String email) {

        return getOwnedPgOrThrow(id, email);
    }

    @Override
    public String updatePg(Long id, PgRequest request, String email) {

        Pg pg = getOwnedPgOrThrow(id, email);

        pg.setName(request.getName());
        pg.setAddress(request.getAddress());
        pg.setCity(request.getCity());
        pg.setState(request.getState());
        pg.setPincode(request.getPincode());

        pgRepository.save(pg);

        return "PG Updated Successfully";
    }

    @Override
    public String deletePg(Long id, String email) {

        Pg pg = getOwnedPgOrThrow(id, email);

        if (!roomRepository.findByPg(pg).isEmpty()) {
            throw new RuntimeException(
                    "Cannot delete a PG that still has rooms. Remove its rooms first.");
        }

        pgRepository.delete(pg);

        return "PG Deleted Successfully";
    }
}