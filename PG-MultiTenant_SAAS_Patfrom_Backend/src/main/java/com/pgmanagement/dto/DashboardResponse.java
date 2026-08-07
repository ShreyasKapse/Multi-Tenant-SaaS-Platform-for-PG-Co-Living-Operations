package com.pgmanagement.dto;

public class DashboardResponse {

    private Long totalPgs;

    private Long totalRooms;

    private Long totalTenants;

    private Long occupiedRooms;

    private Long vacantRooms;

    private Double totalRentCollected;

    public DashboardResponse() {
    }

    public Long getTotalPgs() {
        return totalPgs;
    }

    public void setTotalPgs(Long totalPgs) {
        this.totalPgs = totalPgs;
    }

    public Long getTotalRooms() {
        return totalRooms;
    }

    public void setTotalRooms(Long totalRooms) {
        this.totalRooms = totalRooms;
    }

    public Long getTotalTenants() {
        return totalTenants;
    }

    public void setTotalTenants(Long totalTenants) {
        this.totalTenants = totalTenants;
    }

    public Long getOccupiedRooms() {
        return occupiedRooms;
    }

    public void setOccupiedRooms(Long occupiedRooms) {
        this.occupiedRooms = occupiedRooms;
    }

    public Long getVacantRooms() {
        return vacantRooms;
    }

    public void setVacantRooms(Long vacantRooms) {
        this.vacantRooms = vacantRooms;
    }

    public Double getTotalRentCollected() {
        return totalRentCollected;
    }

    public void setTotalRentCollected(Double totalRentCollected) {
        this.totalRentCollected = totalRentCollected;
    }
}