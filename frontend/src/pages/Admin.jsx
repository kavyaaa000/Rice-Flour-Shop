import React, { useEffect, useState } from "react";
import { API_BASE } from "../api";
import "../styles/admin.css";

const STATUS_OPTIONS = ["PENDING", "PROCESSING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"];

export default function Admin({ deviceId }) {
  const [isAdmin, setIsAdmin] = useState(false);
  const [checking, setChecking] = useState(true);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [loginError, setLoginError] = useState("");
  const [loggingIn, setLoggingIn] = useState(false);

  const [stock, setStock] = useState(null);
  const [stockInput, setStockInput] = useState("");
  const [stockMsg, setStockMsg] = useState("");

  const [orders, setOrders] = useState([]);
  const [filterStatus, setFilterStatus] = useState("");
  const [loadingOrders, setLoadingOrders] = useState(false);

  useEffect(() => {
    async function verify() {
      try {
        const res = await fetch(`${API_BASE}/admin-auth/verify/${encodeURIComponent(deviceId)}`);
        const data = await res.json();
        setIsAdmin(!!data.isAdmin);
      } catch {
        setIsAdmin(false);
      } finally {
        setChecking(false);
      }
    }
    if (deviceId) verify();
  }, [deviceId]);

  useEffect(() => {
    if (isAdmin) {
      loadStock();
      loadOrders();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isAdmin, filterStatus]);

  async function login(e) {
    e.preventDefault();
    setLoginError("");
    setLoggingIn(true);
    try {
      const res = await fetch(`${API_BASE}/admin-auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, password, deviceId }),
      });
      if (!res.ok) {
        const text = await res.text();
        throw new Error(text || "Login failed");
      }
      setIsAdmin(true);
    } catch (err) {
      setLoginError(err.message || "Login failed");
    } finally {
      setLoggingIn(false);
    }
  }

  async function loadStock() {
    try {
      const res = await fetch(`${API_BASE}/admin/stock`);
      const data = await res.json();
      setStock(data);
      setStockInput(String(data.availableQuantity));
    } catch (err) {
      console.warn(err);
    }
  }

  async function saveStock(e) {
    e.preventDefault();
    setStockMsg("");
    try {
      const res = await fetch(`${API_BASE}/admin/stock`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ availableQuantity: parseInt(stockInput, 10) }),
      });
      if (!res.ok) throw new Error(await res.text());
      const data = await res.json();
      setStock(data);
      setStockMsg("✅ இருப்பு புதுப்பிக்கப்பட்டது!");
    } catch (err) {
      setStockMsg("❌ " + (err.message || "Failed"));
    }
  }

  async function loadOrders() {
    setLoadingOrders(true);
    try {
      const url = filterStatus
        ? `${API_BASE}/admin/orders?status=${filterStatus}`
        : `${API_BASE}/admin/orders`;
      const res = await fetch(url);
      const data = await res.json();
      setOrders(Array.isArray(data) ? data : []);
    } catch (err) {
      console.warn(err);
    } finally {
      setLoadingOrders(false);
    }
  }

  async function updateStatus(orderId, status) {
    try {
      const res = await fetch(`${API_BASE}/admin/orders/${orderId}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ status }),
      });
      if (!res.ok) throw new Error(await res.text());
      await loadOrders();
      await loadStock();
    } catch (err) {
      alert(err.message || "Update failed");
    }
  }

  if (checking) {
    return <div className="admin-page"><p>Checking admin access...</p></div>;
  }

  if (!isAdmin) {
    return (
      <div className="admin-page">
        <div className="admin-login-card">
          <h2>🔐 Admin Login</h2>
          <form onSubmit={login}>
            <input
              type="text"
              placeholder="Username"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
            />
            <input
              type="password"
              placeholder="Password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
            {loginError && <div className="error-message">{loginError}</div>}
            <button type="submit" disabled={loggingIn}>
              {loggingIn ? "Logging in..." : "Login"}
            </button>
          </form>
          <p className="admin-hint">Default: admin / admin123 (change this in AdminAuthController.java)</p>
        </div>
      </div>
    );
  }

  return (
    <div className="admin-page">
      <h1>🛠️ Admin Dashboard</h1>

      <div className="admin-stock-card">
        <h2>📦 Rice Flour Packet Stock</h2>
        {stock && (
          <p className="admin-stock-current">
            Current stock: <strong>{stock.availableQuantity}</strong> packets
          </p>
        )}
        <form onSubmit={saveStock} className="admin-stock-form">
          <input
            type="number"
            min="0"
            value={stockInput}
            onChange={(e) => setStockInput(e.target.value)}
          />
          <button type="submit">Update Stock</button>
        </form>
        {stockMsg && <p className="admin-stock-msg">{stockMsg}</p>}
      </div>

      <div className="admin-orders-card">
        <div className="admin-orders-header">
          <h2>🧾 Orders</h2>
          <select value={filterStatus} onChange={(e) => setFilterStatus(e.target.value)}>
            <option value="">All statuses</option>
            {STATUS_OPTIONS.map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
        </div>

        {loadingOrders && <p>Loading...</p>}

        <div className="admin-orders-table-wrap">
          <table className="admin-orders-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Customer</th>
                <th>Qty</th>
                <th>Total</th>
                <th>Delivery</th>
                <th>Payment</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((o) => (
                <tr key={o.id}>
                  <td>#{o.id}</td>
                  <td>{o.user ? `${o.user.name || ""} (${o.user.phone || "-"})` : o.deviceId?.slice(0, 8)}</td>
                  <td>{o.quantity}</td>
                  <td>₹{o.totalPrice}</td>
                  <td>{o.date} / {o.slot}</td>
                  <td>{o.paymentMethod} - {o.paymentStatus}</td>
                  <td>
                    <select value={o.status} onChange={(e) => updateStatus(o.id, e.target.value)}>
                      {STATUS_OPTIONS.map((s) => (
                        <option key={s} value={s}>{s}</option>
                      ))}
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
