package com.pgmanagement.service;

import java.util.List;

import org.springframework.data.domain.Page;

import com.pgmanagement.dto.TenantDashboardResponse;
import com.pgmanagement.dto.TenantRequest;
import com.pgmanagement.dto.TenantResponse;
import com.pgmanagement.entity.Tenant;

public interface TenantService {

    String addTenant(TenantRequest request, String ownerEmail);

    List<Tenant> getTenants(Long roomId, String email);

    String removeTenant(Long tenantId, String email);

    Page<Tenant> getAllTenants(int page, int size, String sort, String email);

    List<Tenant> searchTenant(String fullname, String email);

    List<TenantResponse> getTenantsByRoom(Long roomId, String email);

    Tenant getTenantById(Long tenantId, String email);

    String updateTenant(Long tenantId, TenantRequest request, String email);

    // For logged-in tenant to get their own dashboard data
    TenantDashboardResponse getMyDashboard(String tenantEmail);
}