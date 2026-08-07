package com.pgmanagement.service;

import java.util.List;

import com.pgmanagement.dto.GenerateRentRequest;
import com.pgmanagement.dto.PaymentRequest;
import com.pgmanagement.entity.Payment;

public interface PaymentService {

    String addPayment(PaymentRequest request, String email);

    List<Payment> getPaymentsByTenant(Long tenantId, String email);

    // Tenant can get their own payments using this - email is loggedInUser's email
    List<Payment> getMyPayments(String tenantEmail);

    Payment getPaymentById(Long id, String email);

    String updatePayment(Long id, PaymentRequest request, String email);

    String deletePayment(Long id, String email);

    // Owner bulk-generates PENDING payment records for all active tenants
    String generateRent(GenerateRentRequest request, String ownerEmail);

    // Owner sees all pending payments across their PGs
    List<Payment> getPendingPayments(String ownerEmail);
}