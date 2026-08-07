package com.pgmanagement.service;

import java.util.List;

import com.pgmanagement.dto.ComplaintRequest;
import com.pgmanagement.dto.ComplaintResponse;

public interface ComplaintService {

    ComplaintResponse raiseComplaint(ComplaintRequest request, String tenantEmail);

    List<ComplaintResponse> getMyComplaints(String tenantEmail);

    List<ComplaintResponse> getComplaintsForOwner(String ownerEmail);

    ComplaintResponse resolveComplaint(Long complaintId, String ownerEmail);
}
