// Centralized API calls
export const API_BASE = "http://localhost:8080/api";
// When you deploy the backend, change the line above to your live backend URL, e.g.:
// export const API_BASE = "https://your-backend-domain.com/api";

async function handle(res) {
  if (!res.ok) {
    const errorText = await res.text();
    throw new Error(errorText || `Request failed (${res.status})`);
  }
  return res.json();
}

export async function postOrder(payload) {
  const res = await fetch(`${API_BASE}/orders`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handle(res);
}

export async function registerUser(payload) {
  const res = await fetch(`${API_BASE}/users/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handle(res);
}

export async function getUserByDevice(deviceId) {
  const res = await fetch(`${API_BASE}/users/by-device/${encodeURIComponent(deviceId)}`);
  if (res.status === 404) {
    return null;
  }
  return handle(res);
}

export async function verifyPayment(orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature) {
  const res = await fetch(`${API_BASE}/orders/verify-payment`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature }),
  });
  return handle(res);
}

export async function cancelOrder(orderId, deviceId) {
  const res = await fetch(`${API_BASE}/orders/cancel/${orderId}?deviceId=${encodeURIComponent(deviceId)}`, {
    method: "POST",
  });
  return handle(res);
}

// ---------------- Customer page: order history / transaction history ----------------
export async function getMyOrders(deviceId) {
  const res = await fetch(`${API_BASE}/orders/user/${encodeURIComponent(deviceId)}`);
  return handle(res);
}

// ---------------- Public stock visibility ----------------
export async function getPublicStock() {
  const res = await fetch(`${API_BASE}/stock/public`);
  return handle(res);
}
