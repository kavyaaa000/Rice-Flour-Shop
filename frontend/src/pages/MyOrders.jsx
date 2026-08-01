import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getMyOrders, cancelOrder } from "../api";
import "../styles/myorders.css";

const STATUS_LABELS = {
  PENDING: { label: "⏳ ஏற்றுக்கொள்ளப்பட்டது", color: "#dd6b20" },
  PROCESSING: { label: "👨‍🍳 தயார் செய்யப்படுகிறது", color: "#3182ce" },
  OUT_FOR_DELIVERY: { label: "🚚 டெலிவரிக்கு புறப்பட்டது", color: "#805ad5" },
  DELIVERED: { label: "✅ டெலிவரி முடிந்தது", color: "#2c5f2d" },
  CANCELLED: { label: "❌ ரத்து செய்யப்பட்டது", color: "#e53e3e" },
};

const PAYMENT_LABELS = {
  PENDING: "⏳ Online - Pending",
  PAID: "✅ Online - Paid",
  COD_PENDING: "💵 Cash on Delivery",
  FAILED: "❌ Payment Failed",
  REFUNDED: "↩️ Refunded",
};

export default function MyOrders({ deviceId, registered }) {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [cancellingId, setCancellingId] = useState(null);
  const navigate = useNavigate?.() ?? null;

  async function loadOrders() {
    setLoading(true);
    setError("");
    try {
      const data = await getMyOrders(deviceId);
      setOrders(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || "ஆர்டர்களை பெற முடியவில்லை");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    if (deviceId) loadOrders();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [deviceId]);

  async function handleCancel(orderId) {
    if (!window.confirm("இந்த ஆர்டரை ரத்து செய்ய விரும்புகிறீர்களா?")) return;
    setCancellingId(orderId);
    try {
      await cancelOrder(orderId, deviceId);
      await loadOrders();
    } catch (err) {
      alert(err.message || "ரத்து செய்ய முடியவில்லை");
    } finally {
      setCancellingId(null);
    }
  }

  function goItem() {
    if (navigate) navigate("/item");
    else window.location.hash = "#/item";
  }

  function goBack() {
    if (navigate) navigate(-1);
    else window.location.hash = "#/";
  }

  const totalSpent = orders
    .filter((o) => o.status !== "CANCELLED")
    .reduce((sum, o) => sum + (o.totalPrice || 0), 0);

  return (
    <div className="myorders-page">
      <div className="page-header">
        <button className="back-btn" onClick={goBack}>← Back</button>
        <h1>எனது ஆர்டர்கள்</h1>
      </div>

      {!registered && (
        <div className="myorders-empty-card">
          <p>ஆர்டர்களை பார்க்க முதலில் பதிவு செய்யவும்.</p>
          <button className="btn-primary" onClick={() => (navigate ? navigate("/home") : (window.location.hash = "#/home"))}>
            முகப்புக்குச் செல்ல
          </button>
        </div>
      )}

      {registered && (
        <>
          <div className="myorders-summary">
            <div className="summary-card">
              <span className="summary-label">மொத்த ஆர்டர்கள்</span>
              <strong className="summary-value">{orders.length}</strong>
            </div>
            <div className="summary-card">
              <span className="summary-label">மொத்த செலவு</span>
              <strong className="summary-value">₹{totalSpent.toFixed(0)}</strong>
            </div>
          </div>

          {loading && <p className="myorders-loading">ஏற்றுகிறது...</p>}
          {error && <div className="error-message">{error}</div>}

          {!loading && orders.length === 0 && !error && (
            <div className="myorders-empty-card">
              <p>நீங்கள் இதுவரை ஆர்டர் செய்யவில்லை.</p>
              <button className="btn-primary" onClick={goItem}>இப்போது ஆர்டர் செய்ய</button>
            </div>
          )}

          <div className="orders-list">
            {orders.map((order) => {
              const statusInfo = STATUS_LABELS[order.status] || { label: order.status, color: "#666" };
              const paymentLabel = PAYMENT_LABELS[order.paymentStatus] || order.paymentStatus;
              const canCancel = order.status === "PENDING";

              return (
                <div className="order-card" key={order.id}>
                  <div className="order-card-header">
                    <span className="order-id">ஆர்டர் #{order.id}</span>
                    <span className="order-status" style={{ color: statusInfo.color }}>{statusInfo.label}</span>
                  </div>

                  <div className="order-card-body">
                    <div className="order-row">
                      <span>அளவு</span>
                      <span>{order.quantity} பாக்கெட்</span>
                    </div>
                    <div className="order-row">
                      <span>மொத்த விலை</span>
                      <span>₹{order.totalPrice}</span>
                    </div>
                    {order.discountApplied > 0 && (
                      <div className="order-row discount">
                        <span>தள்ளுபடி</span>
                        <span>-₹{order.discountApplied}</span>
                      </div>
                    )}
                    <div className="order-row">
                      <span>டெலிவரி</span>
                      <span>{order.date === "today" ? "இன்று" : "நாளை"} - {order.slot === "morning" ? "காலை" : "மாலை"}</span>
                    </div>
                    <div className="order-row">
                      <span>பணம் செலுத்தும் நிலை</span>
                      <span>{paymentLabel}</span>
                    </div>
                    {order.instructions && (
                      <div className="order-row">
                        <span>குறிப்பு</span>
                        <span>{order.instructions}</span>
                      </div>
                    )}
                    <div className="order-row muted">
                      <span>ஆர்டர் செய்த நேரம்</span>
                      <span>{new Date(order.createdAt).toLocaleString("ta-IN")}</span>
                    </div>
                  </div>

                  {canCancel && (
                    <button
                      className="btn-cancel-order"
                      onClick={() => handleCancel(order.id)}
                      disabled={cancellingId === order.id}
                    >
                      {cancellingId === order.id ? "ரத்து செய்கிறது..." : "ஆர்டரை ரத்து செய்"}
                    </button>
                  )}
                </div>
              );
            })}
          </div>
        </>
      )}
    </div>
  );
}
