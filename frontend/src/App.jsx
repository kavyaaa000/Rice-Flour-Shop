// src/App.jsx
import React, { useEffect, useState } from "react";
import { Routes, Route, useNavigate, useLocation } from "react-router-dom";
import Splash from "./pages/Splash";
import Home from "./pages/Home";
import Item from "./pages/Item";
import MyOrders from "./pages/MyOrders";
import Admin from "./pages/Admin";
import Navbar from "./components/Navbar";
import { ensureDeviceId, checkRegistered } from "./utils";

export default function App() {
  const [showSplash, setShowSplash] = useState(true);
  const [deviceId] = useState(() => ensureDeviceId());
  const [registered, setRegistered] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();

  // Show splash for 2.5 seconds
  useEffect(() => {
    const t = setTimeout(() => setShowSplash(false), 2500);
    return () => clearTimeout(t);
  }, []);

  // Check registration status
  useEffect(() => {
    async function check() {
      const isReg = await checkRegistered(deviceId);
      setRegistered(isReg);
    }
    check();
  }, [deviceId]);

  // Redirect to home only if still on splash
  useEffect(() => {
    if (!showSplash && window.location.pathname === "/") {
      navigate("/home");
    }
  }, [showSplash, navigate]);

  const hideNavbar = location.pathname === "/";

  return (
    <>
      {!hideNavbar && <Navbar />}
      <Routes>
        <Route path="/" element={<Splash />} />
        <Route
          path="/home"
          element={<Home deviceId={deviceId} registered={registered} setRegistered={setRegistered} />}
        />
        <Route
          path="/item"
          element={<Item deviceId={deviceId} registered={registered} setRegistered={setRegistered} />}
        />
        <Route
          path="/my-orders"
          element={<MyOrders deviceId={deviceId} registered={registered} />}
        />
        <Route path="/admin" element={<Admin deviceId={deviceId} />} />
        <Route
          path="*"
          element={<Home deviceId={deviceId} registered={registered} setRegistered={setRegistered} />}
        />
      </Routes>
    </>
  );
}
