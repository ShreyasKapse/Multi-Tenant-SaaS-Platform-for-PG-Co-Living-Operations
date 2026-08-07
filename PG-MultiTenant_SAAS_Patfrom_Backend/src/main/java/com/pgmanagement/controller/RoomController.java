package com.pgmanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pgmanagement.dto.ApiResponse;
import com.pgmanagement.dto.RoomRequest;
import com.pgmanagement.entity.Room;
import com.pgmanagement.service.RoomService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

	private final RoomService roomService;

	public RoomController(RoomService roomService) {
		this.roomService = roomService;
	}

	@PostMapping
	public String addRoom(@Valid @RequestBody RoomRequest request, Principal principal) {

		return roomService.addRoom(request, principal.getName());
	}

	@GetMapping("/pg/{pgId}")
	public List<Room> getRooms( @PathVariable Long pgId, Principal principal) {

		return roomService.getRoomsByPg(pgId, principal.getName());
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<Room>> getRoomById(
			@PathVariable Long id, Principal principal) {

		Room room = roomService.getRoomById(id, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, "Room fetched successfully", room));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> updateRoom(
			@PathVariable Long id,
			@Valid @RequestBody RoomRequest request,
			Principal principal) {

		String message = roomService.updateRoom(id, request, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Object>> deleteRoom(
			@PathVariable Long id, Principal principal) {

		String message = roomService.deleteRoom(id, principal.getName());

		return ResponseEntity.ok(new ApiResponse<>(true, message, null));
	}
}