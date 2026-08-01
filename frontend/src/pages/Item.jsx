import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { postOrder, getUserByDevice, verifyPayment, getPublicStock } from "../api";

export default function Item({ deviceId, registered, setRegistered }) {
  const UNIT_PRICE = 25;

  const [dayChoice, setDayChoice] = useState(null);
  const [slotChoice, setSlotChoice] = useState(null);
  const [showSlotOverlay, setShowSlotOverlay] = useState(false);
  const [quantity, setQuantity] = useState(1);
  const [instructions, setInstructions] = useState("");
  const [confirmVisible, setConfirmVisible] = useState(false);
  const [successVisible, setSuccessVisible] = useState(false);
  const [busy, setBusy] = useState(false);
  const [userInfo, setUserInfo] = useState(null);
  const [useDiscount, setUseDiscount] = useState(false);
  const [paymentMethod, setPaymentMethod] = useState("CASH");
  const [orderError, setOrderError] = useState("");
  const [stock, setStock] = useState(null); // { availableQuantity, inStock }

  const navigate = useNavigate?.() ?? null;

  useEffect(() => {
    async function check() {
      try {
        if (!deviceId) return;
        const response = await getUserByDevice(deviceId);
        if (response && response.user) {
          setUserInfo(response);
          localStorage.setItem("registered", "1");
          setRegistered(true);
        }
      } catch (err) {
        console.warn("getUserByDevice failed:", err);
      }
    }
    check();
  }, [deviceId, setRegistered]);

  // Load current packet stock (admin-managed) so customers can see live availability.
  useEffect(() => {
    async function loadStock() {
      try {
        const s = await getPublicStock();
        setStock(s);
      } catch (err) {
        console.warn("getPublicStock failed:", err);
      }
    }
    loadStock();
    const interval = setInterval(loadStock, 30000); // refresh every 30s
    return () => clearInterval(interval);
  }, []);

  const availableDiscount = userInfo?.availableDiscount || 0;
  const consecutiveDays = userInfo?.consecutiveDays || 0;

  const qtyDiscount = quantity > 5 ? 10 : 0;
  const userDiscountAmount = useDiscount ? Math.min(availableDiscount, UNIT_PRICE * quantity - qtyDiscount) : 0;
  const subtotal = UNIT_PRICE * quantity;
  const estimatedTotal = Math.max(0, subtotal - qtyDiscount - userDiscountAmount);

  const outOfStock = stock && stock.availableQuantity <= 0;
  const exceedsStock = stock && quantity > stock.availableQuantity;

  function chooseWhen(choice) {
    setDayChoice(choice);
    setShowSlotOverlay(true);
  }

  function chooseSlot(slot) {
    setSlotChoice(slot);
    setShowSlotOverlay(false);
  }

  function loadRazorpayScript() {
    return new Promise((resolve) => {
      if (window.Razorpay) {
        resolve(true);
        return;
      }
      const script = document.createElement("script");
      script.src = "https://checkout.razorpay.com/v1/checkout.js";
      script.onload = () => resolve(true);
      script.onerror = () => resolve(false);
      document.body.appendChild(script);
    });
  }

  async function handlePayment(orderData) {
    const loaded = await loadRazorpayScript();
    if (!loaded) {
      alert("Razorpay SDK failed to load. Please check your internet connection.");
      setBusy(false);
      return;
    }

    const options = {
      key: orderData.razorpayKeyId,
      amount: orderData.amount,
      currency: "INR",
      name: "Rice Flour Shop",
      description: "அரிசி மாவு - Order Payment",
      order_id: orderData.razorpayOrderId,
      handler: async function (response) {
        try {
          await verifyPayment(
            orderData.order.id,
            response.razorpay_order_id,
            response.razorpay_payment_id,
            response.razorpay_signature
          );
          setSuccessVisible(true);
          setTimeout(() => goHome(), 4000);
        } catch (err) {
          alert("பணம் செலுத்துதல் சரிபார்ப்பு தோல்வியடைந்தது: " + (err.message || ""));
        } finally {
          setBusy(false);
        }
      },
      prefill: {
        name: userInfo?.user?.name || "",
      },
      notes: {
        order_type: "rice_flour",
        delivery_date: dayChoice,
        delivery_slot: slotChoice,
      },
      theme: { color: "#0072ff" },
      modal: {
        ondismiss: function () {
          alert("பணம் செலுத்துதல் ரத்து செய்யப்பட்டது");
          setBusy(false);
        },
      },
    };

    const paymentObject = new window.Razorpay(options);
    paymentObject.open();
  }

  async function confirmOrder() {
    if (!dayChoice || !slotChoice) {
      alert("தயவு செய்து தேதியும் நேரத்தையும் தேர்வு செய்யவும்.");
      return;
    }

    setConfirmVisible(false);
    setBusy(true);
    setOrderError("");

    try {
      const orderPayload = {
        deviceId,
        quantity,
        instructions,
        date: dayChoice,
        slot: slotChoice,
        useDiscount,
        discountAmount: userDiscountAmount,
        paymentMethod,
      };

      const response = await postOrder(orderPayload);

      if (paymentMethod === "ONLINE" && response.razorpayOrderId) {
        await handlePayment(response);
      } else {
        setSuccessVisible(true);
        setBusy(false);
        setTimeout(() => goHome(), 4000);
      }

      // Refresh stock display after a successful order.
      try {
        const s = await getPublicStock();
        setStock(s);
      } catch {}
    } catch (err) {
      setOrderError(err.message || "ஆர்டர் சிக்கல்");
      setBusy(false);
    }
  }

  function goBack() {
    if (navigate) navigate(-1);
    else window.location.hash = "#/";
  }

  function goHome() {
    setSuccessVisible(false);
    if (navigate) navigate("/");
    else window.location.hash = "#/";
  }

  const dayLabel = dayChoice === "today" ? "இன்று" : dayChoice === "tomorrow" ? "நாளை" : "";

  return (
    <div className="item-page">
      <div className="page-header">
        <button className="back-btn" onClick={goBack}>← Back</button>
        <h1>எப்போது வேண்டும் என்பதைத் தேர்வு செய்யவும்?</h1>
      </div>

      <div className="item-container">
        {/* Delivery Time */}
        <div className="delivery-section">
          <h3>📅 Delivery Time</h3>
          <div className="time-options">
            <button className={`time-btn ${dayChoice === "today" ? "active" : ""}`} onClick={() => chooseWhen("today")}>
              <span className="time-icon">☀️</span><span>இன்று</span>
            </button>
            <button className={`time-btn ${dayChoice === "tomorrow" ? "active" : ""}`} onClick={() => chooseWhen("tomorrow")}>
              <span className="time-icon">🌙</span><span>நாளை</span>
            </button>
          </div>
          {dayChoice && slotChoice && (
            <div className="selected-time">
              ✓ {dayLabel} - {slotChoice === "morning" ? "காலை" : "மாலை"}
            </div>
          )}
        </div>

        {/* Product */}
        <div className="product-showcase">
          <div className="product-image-container">
            <div className="product-badge">Premium</div>
            <div className="product-image">🌾</div>
            <div className="image-glow" />
          </div>
          <h2 className="product-name">அரிசி மாவு</h2>
          <p className="product-description">Fresh, High Quality Rice Flour</p>

          {/* Live stock visibility (admin-managed) */}
          {stock && (
            <p
              className="stock-indicator"
              style={{
                marginTop: 10,
                fontWeight: 800,
                color: outOfStock ? "#e53e3e" : stock.availableQuantity <= 10 ? "#dd6b20" : "#2c5f2d",
              }}
            >
              {outOfStock
                ? "⛔ தற்போது இருப்பு இல்லை (Out of stock)"
                : `📦 இருப்பில் உள்ளது: ${stock.availableQuantity} பாக்கெட்டுகள்`}
            </p>
          )}
        </div>

        {/* Discount Info */}
        {userInfo && (
          <div className="discount-info-card">
            <h3>💰 கிடைக்கும் தள்ளுபடி</h3>
            <div className="discount-balance">
              <span>உங்கள் தள்ளுபடி இருப்பு:</span>
              <strong>₹{availableDiscount}</strong>
            </div>
            {consecutiveDays > 0 && (
              <div className="consecutive-days">
                🔥 தொடர்ச்சியான நாட்கள்: <strong>{consecutiveDays}</strong>
              </div>
            )}
            <div className="discount-rewards">
              <p>🎁 3 நாட்கள் = ₹5 | 5 நாட்கள் = ₹10 | 10 நாட்கள் = ₹20</p>
            </div>
          </div>
        )}

        {/* Pricing */}
        <div className="pricing-card">
          <div className="price-header">
            <span>Unit Price</span>
            <span className="price-tag">₹{UNIT_PRICE}</span>
          </div>

          <div className="quantity-section">
            <label>எத்தனை வேண்டும் என்பதைத் தேர்வு செய்யவும்:</label>
            <div className="quantity-control">
              <button className="qty-btn" onClick={() => setQuantity((q) => Math.max(1, q - 1))}>−</button>
              <div className="qty-display">{quantity}</div>
              <button className="qty-btn" onClick={() => setQuantity((q) => q + 1)}>+</button>
            </div>
            {exceedsStock && !outOfStock && (
              <p style={{ color: "#e53e3e", fontWeight: 700, textAlign: "center", marginTop: 8 }}>
                இருப்பில் {stock.availableQuantity} மட்டுமே உள்ளது
              </p>
            )}
          </div>

          <div className="price-breakdown">
            <div className="price-row">
              <span>Subtotal ({quantity})</span>
              <span>₹{subtotal}</span>
            </div>
            {qtyDiscount > 0 && (
              <div className="price-row discount">
                <span>Quantity discount</span>
                <span>-₹{qtyDiscount}</span>
              </div>
            )}
            {availableDiscount > 0 && (
              <div className="discount-toggle">
                <label className="checkbox-label">
                  <input type="checkbox" checked={useDiscount} onChange={(e) => setUseDiscount(e.target.checked)} />
                  <span>தள்ளுபடி பயன்படுத்து (-₹{userDiscountAmount})</span>
                </label>
              </div>
            )}
            <div className="price-row total">
              <span>மொத்தம்</span>
              <span>₹{estimatedTotal}</span>
            </div>
          </div>

          <div className="instructions-section">
            <label>குறிப்பு</label>
            <textarea placeholder="கூடுதல் குறிப்புகள்..." value={instructions} onChange={(e) => setInstructions(e.target.value)} />
          </div>

          {/* Payment Method */}
          <div className="payment-method-section">
            <h4>பணம் செலுத்தும் முறை</h4>
            <div className="payment-options">
              <label className="payment-option">
                <input type="radio" name="payment" value="CASH" checked={paymentMethod === "CASH"} onChange={(e) => setPaymentMethod(e.target.value)} />
                <span>💵 Cash on Delivery</span>
              </label>
              <label className="payment-option">
                <input type="radio" name="payment" value="ONLINE" checked={paymentMethod === "ONLINE"} onChange={(e) => setPaymentMethod(e.target.value)} />
                <span>💳 Online Payment (Razorpay)</span>
              </label>
            </div>
            <p className="payment-guarantee">✅ நிச்சய டெலிவரி அல்லது நிச்சயமான ரீஃபண்ட்</p>
          </div>

          {orderError && <div className="error-message" style={{ marginTop: 16 }}>{orderError}</div>}

          <button
            className="order-btn"
            onClick={() => setConfirmVisible(true)}
            disabled={outOfStock || exceedsStock}
            style={outOfStock || exceedsStock ? { opacity: 0.5, cursor: "not-allowed" } : undefined}
          >
            <span>ஆர்டர் செய்</span> <span>🛒</span>
          </button>
        </div>
      </div>

      {/* Slot Modal */}
      {showSlotOverlay && (
        <div className="modal-overlay" onClick={() => setShowSlotOverlay(false)}>
          <div className="modal-content slot-modal" onClick={(e) => e.stopPropagation()}>
            <h2>🕒 நேரத்தைத் தேர்வு செய்யவும்</h2>
            <p className="slot-desc">உங்களுக்கு விருப்பமான நேரத்தை தேர்வு செய்யுங்கள்</p>
            <div className="slot-options">
              <button className="slot-btn" onClick={() => chooseSlot("morning")}>
                🌅 <strong>காலை</strong>
                <span className="slot-time">6 AM - 12 PM</span>
              </button>
              <button className="slot-btn" onClick={() => chooseSlot("evening")}>
                🌆 <strong>மாலை</strong>
                <span className="slot-time">4 PM - 8 PM</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Confirm Modal */}
      {confirmVisible && (
        <div className="modal-overlay" onClick={() => setConfirmVisible(false)}>
          <div className="modal-content confirm-modal" onClick={(e) => e.stopPropagation()}>
            <div className="confirm-icon">❓</div>
            <h2>நிச்சயமாக ஆர்டரை பதிவு செய்யலாமா?</h2>
            <div className="confirm-details">
              <p><strong>Quantity:</strong> {quantity}</p>
              <p><strong>Total:</strong> ₹{estimatedTotal}</p>
              <p><strong>Payment:</strong> {paymentMethod === "CASH" ? "Cash on Delivery" : "Online Payment"}</p>
              <p><strong>Delivery:</strong> {dayLabel} - {slotChoice === "morning" ? "காலை" : "மாலை"}</p>
            </div>
            <div className="confirm-actions">
              <button className="btn-cancel" onClick={() => setConfirmVisible(false)}>இல்லை</button>
              <button className="btn-confirm" onClick={confirmOrder} disabled={busy}>
                {busy ? "காத்திருக்கவும்..." : "ஆம்"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Success Modal */}
      {successVisible && (
        <div className="modal-overlay" onClick={goHome}>
          <div className="modal-content success-modal" onClick={(e) => e.stopPropagation()}>
            <div className="success-animation"><div className="checkmark">✓</div></div>
            <h2>உங்கள் ஆர்டர் வெற்றிகரமாக பெறப்பட்டது 🎉</h2>
            <p className="success-message">நன்றி! விரைவில் உங்களுக்கு வந்து சேர்க்கப்படும்.</p>
            <button className="btn-done" onClick={goHome}>சரி</button>
          </div>
        </div>
      )}
    </div>
  );
}
