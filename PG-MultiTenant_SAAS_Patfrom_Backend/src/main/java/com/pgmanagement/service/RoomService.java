package com.pgmanagement.service;

import java.util.List;

import com.pgmanagement.dto.RoomRequest;
import com.pgmanagement.entity.Room;
import com.pgmanagement.repository.UserRepository;

public interface RoomService {

    String addRoom(RoomRequest request,String email);

    List<Room> getRoomsByPg(Long pgId,String email);

    Room getRoomById(Long id, String email);

    String updateRoom(Long id, RoomRequest request, String email);

    String deleteRoom(Long id, String email);
}