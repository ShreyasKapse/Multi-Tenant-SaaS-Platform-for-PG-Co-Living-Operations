package com.pgmanagement.service;

import com.pgmanagement.dto.DashboardResponse;

public interface DashboardService {

    DashboardResponse getDashboard(String email);

}