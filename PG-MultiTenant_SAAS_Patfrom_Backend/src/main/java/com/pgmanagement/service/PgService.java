package com.pgmanagement.service;

import java.util.List;

import com.pgmanagement.dto.PgRequest;
import com.pgmanagement.entity.Pg;

public interface PgService {

    String addPg(PgRequest request);

    
    List<Pg> getMyPgs();

    Pg getPgById(Long id, String email);

    String updatePg(Long id, PgRequest request, String email);

    String deletePg(Long id, String email);
}