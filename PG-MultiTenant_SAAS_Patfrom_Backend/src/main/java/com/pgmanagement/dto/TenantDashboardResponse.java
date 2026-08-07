package com.pgmanagement.dto;

public class TenantDashboardResponse {

    private Long tenantId;
    private String fullName;
    private String email;
    private String phone;
    private String bed;

    // PG info
    private Long pgId;
    private String pgName;
    private String pgAddress;

    // Room info
    private Long roomId;
    private String roomNumber;

    // Rent info
    private Double monthlyRent;
    private Double securityDeposit;
    private String joiningDate;
    private String status;

    // Latest payment status
    private String lastPaymentMonth;
    private Integer lastPaymentYear;
    private String paymentStatus; // "PAID", "PENDING", "NOT_GENERATED"

    // Owner info
    private String ownerName;
    private String ownerContact;

    public TenantDashboardResponse() {
    }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getBed() { return bed; }
    public void setBed(String bed) { this.bed = bed; }

    public Long getPgId() { return pgId; }
    public void setPgId(Long pgId) { this.pgId = pgId; }

    public String getPgName() { return pgName; }
    public void setPgName(String pgName) { this.pgName = pgName; }

    public String getPgAddress() { return pgAddress; }
    public void setPgAddress(String pgAddress) { this.pgAddress = pgAddress; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public Double getMonthlyRent() { return monthlyRent; }
    public void setMonthlyRent(Double monthlyRent) { this.monthlyRent = monthlyRent; }

    public Double getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(Double securityDeposit) { this.securityDeposit = securityDeposit; }

    public String getJoiningDate() { return joiningDate; }
    public void setJoiningDate(String joiningDate) { this.joiningDate = joiningDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLastPaymentMonth() { return lastPaymentMonth; }
    public void setLastPaymentMonth(String lastPaymentMonth) { this.lastPaymentMonth = lastPaymentMonth; }

    public Integer getLastPaymentYear() { return lastPaymentYear; }
    public void setLastPaymentYear(Integer lastPaymentYear) { this.lastPaymentYear = lastPaymentYear; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getOwnerContact() { return ownerContact; }
    public void setOwnerContact(String ownerContact) { this.ownerContact = ownerContact; }
}
