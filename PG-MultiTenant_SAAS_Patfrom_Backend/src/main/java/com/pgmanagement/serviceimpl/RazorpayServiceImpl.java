package com.pgmanagement.serviceimpl;

import java.time.LocalDate;
import java.util.Optional;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;

import com.pgmanagement.dto.RazorpayOrderRequest;
import com.pgmanagement.dto.RazorpayOrderResponse;
import com.pgmanagement.dto.RazorpayVerifyRequest;
import com.pgmanagement.entity.Payment;
import com.pgmanagement.entity.PaymentMethod;
import com.pgmanagement.entity.Tenant;
import com.pgmanagement.entity.User;
import com.pgmanagement.entity.UserRole;
import com.pgmanagement.exception.ForbiddenException;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.exception.UnauthorizedException;
import com.pgmanagement.repository.PaymentRepository;
import com.pgmanagement.repository.TenantRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.RazorpayService;

@Service
public class RazorpayServiceImpl implements RazorpayService {

	private final TenantRepository tenantRepository;
	private final UserRepository userRepository;
	private final PaymentRepository paymentRepository;

	@Value("${razorpay.key.id}")
	private String keyId;

	@Value("${razorpay.key.secret}")
	private String keySecret;

	@Value("${razorpay.webhook.secret}")
	private String webhookSecret;

	// Built lazily on first real use, not at application startup — a missing
	// key shouldn't crash the whole backend for people not touching payments yet.
	private volatile RazorpayClient razorpayClient;

	public RazorpayServiceImpl(TenantRepository tenantRepository, UserRepository userRepository,
			PaymentRepository paymentRepository) {

		this.tenantRepository = tenantRepository;
		this.userRepository = userRepository;
		this.paymentRepository = paymentRepository;
	}

	private RazorpayClient getClient() {

		if (razorpayClient == null) {

			synchronized (this) {

				if (razorpayClient == null) {

					if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
						throw new IllegalStateException(
								"Razorpay is not configured — set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET environment variables.");
					}

					try {
						razorpayClient = new RazorpayClient(keyId, keySecret);
					} catch (RazorpayException e) {
						throw new RuntimeException("Unable to initialize Razorpay client: " + e.getMessage(), e);
					}
				}
			}
		}

		return razorpayClient;
	}

	private User getUserByEmail(String email) {

		return userRepository.findByEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
	}

	@Override
	public RazorpayOrderResponse createOrder(RazorpayOrderRequest request, String email) {

		User user = getUserByEmail(email);

		Tenant tenant = tenantRepository.findById(request.getTenantId())
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));

		// Allow both the owner and the tenant themselves
		boolean isOwner = tenant.getRoom().getPg().getOwner().getId().equals(user.getId());
		boolean isTenant = user.getRole() == UserRole.TENANT
				&& tenant.getUser() != null
				&& tenant.getUser().getId().equals(user.getId());

		if (!isOwner && !isTenant) {
			throw new ForbiddenException("Access denied: you can only pay your own rent.");
		}

		long amountInPaise = Math.round(request.getAmount() * 100);

		try {
			JSONObject orderRequest = new JSONObject();
			orderRequest.put("amount", amountInPaise);
			orderRequest.put("currency", "INR");
			orderRequest.put("receipt", "tenant-" + tenant.getId() + "-" + request.getMonth() + "-" + request.getYear());

			Order order = getClient().orders.create(orderRequest);
			String razorpayOrderId = order.get("id");

			// Reuse existing PENDING record for this month/year if one exists,
			// to avoid duplicate payment rows.
			Optional<Payment> existing = paymentRepository
					.findByTenantAndMonthAndYear(tenant, request.getMonth(), request.getYear());

			Payment payment = existing.orElseGet(Payment::new);
			payment.setTenant(tenant);
			payment.setMonth(request.getMonth());
			payment.setYear(request.getYear());
			payment.setAmount(request.getAmount());
			payment.setStatus("PENDING");
			payment.setPaymentMethod(PaymentMethod.ONLINE);
			payment.setRazorpayOrderId(razorpayOrderId);

			paymentRepository.save(payment);

			return new RazorpayOrderResponse(
					payment.getId(), razorpayOrderId, keyId, amountInPaise, "INR");

		} catch (RazorpayException e) {
			throw new RuntimeException("Failed to create Razorpay order: " + e.getMessage(), e);
		}
	}

	@Override
	public String verifyPayment(RazorpayVerifyRequest request, String email) {

		User user = getUserByEmail(email);

		Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
				.orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));

		Tenant tenant = payment.getTenant();
		boolean isOwner = tenant.getRoom().getPg().getOwner().getId().equals(user.getId());
		boolean isTenant = user.getRole() == UserRole.TENANT
				&& tenant.getUser() != null
				&& tenant.getUser().getId().equals(user.getId());

		if (!isOwner && !isTenant) {
			throw new ForbiddenException("Access denied: you cannot verify this payment.");
		}

		if ("PAID".equals(payment.getStatus())) {
			// Already confirmed, likely by the webhook — verifying again is a no-op.
			return "Payment Already Verified";
		}

		try {
			JSONObject options = new JSONObject();
			options.put("razorpay_order_id", request.getRazorpayOrderId());
			options.put("razorpay_payment_id", request.getRazorpayPaymentId());
			options.put("razorpay_signature", request.getRazorpaySignature());

			boolean valid = Utils.verifyPaymentSignature(options, keySecret);

			if (!valid) {
				payment.setStatus("FAILED");
				paymentRepository.save(payment);
				throw new RuntimeException("Payment signature verification failed");
			}

		} catch (RazorpayException e) {
			throw new RuntimeException("Signature verification error: " + e.getMessage(), e);
		}

		payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
		payment.setStatus("PAID");
		payment.setPaymentDate(LocalDate.now());

		paymentRepository.save(payment);

		return "Payment Verified Successfully";
	}

	@Override
	public void handleWebhook(String payload, String signatureHeader) {

		if (webhookSecret == null || webhookSecret.isBlank()) {
			throw new IllegalStateException(
					"Razorpay webhook secret is not configured — set RAZORPAY_WEBHOOK_SECRET.");
		}

		try {
			boolean valid = Utils.verifyWebhookSignature(payload, signatureHeader, webhookSecret);

			if (!valid) {
				throw new UnauthorizedException("Invalid webhook signature");
			}

		} catch (RazorpayException e) {
			throw new RuntimeException("Webhook signature verification error: " + e.getMessage(), e);
		}

		JSONObject event = new JSONObject(payload);
		String eventType = event.optString("event", "");

		if (!"payment.captured".equals(eventType) && !"order.paid".equals(eventType)) {
			// Not an event we act on (e.g. payment.failed) — acknowledge and ignore.
			return;
		}

		JSONObject paymentEntity = event
				.getJSONObject("payload")
				.getJSONObject("payment")
				.getJSONObject("entity");

		String razorpayOrderId = paymentEntity.optString("order_id", null);
		String razorpayPaymentId = paymentEntity.optString("id", null);

		if (razorpayOrderId == null) {
			return;
		}

		paymentRepository.findByRazorpayOrderId(razorpayOrderId).ifPresent(payment -> {

			if ("PAID".equals(payment.getStatus())) {
				return; // already confirmed via the verify endpoint — idempotent no-op
			}

			payment.setRazorpayPaymentId(razorpayPaymentId);
			payment.setStatus("PAID");
			payment.setPaymentDate(LocalDate.now());

			paymentRepository.save(payment);
		});
	}
}
