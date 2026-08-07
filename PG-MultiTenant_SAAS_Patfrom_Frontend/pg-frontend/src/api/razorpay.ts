import api from "./axios";

export interface RazorpayOrderRequest {
  tenantId: number;
  month: string;
  year: number;
  amount: number;
}

export interface RazorpayOrderResponse {
  paymentId: number;
  razorpayOrderId: string;
  razorpayKeyId: string;
  amountInPaise: number;
  currency: string;
}

export interface RazorpayVerifyRequest {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export const razorpayApi = {
  createOrder: (data: RazorpayOrderRequest) =>
    api.post("/payments/razorpay/order", data).then((r) => r.data.data as RazorpayOrderResponse),

  verify: (data: RazorpayVerifyRequest) => api.post("/payments/razorpay/verify", data).then((r) => r.data),
};
