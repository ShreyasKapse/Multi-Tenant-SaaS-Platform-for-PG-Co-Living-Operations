package com.pgmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class RoomRequest {
	@NotNull(message = "PG Id is required")
	private Long pgId;
	@NotBlank(message = "Room number is required")
	private String roomNumber;
	@Positive(message = "Capacity must be greater than zero")
	private Integer capacity;
	@Positive(message = "Rent must be greater than zero")
	private Double rent;

	public RoomRequest() {
	}

	public Long getPgId() {
		return pgId;
	}

	public void setPgId(Long pgId) {
		this.pgId = pgId;
	}

	public String getRoomNumber() {
		return roomNumber;
	}

	public void setRoomNumber(String roomNumber) {
		this.roomNumber = roomNumber;
	}

	public Integer getCapacity() {
		return capacity;
	}

	public void setCapacity(Integer capacity) {
		this.capacity = capacity;
	}

	public Double getRent() {
		return rent;
	}

	public void setRent(Double rent) {
		this.rent = rent;
	}
}