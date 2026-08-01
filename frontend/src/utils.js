import { getUserByDevice } from "./api";

export function ensureDeviceId() {
  let d = localStorage.getItem("device_id");
  if (!d) {
    if (window.crypto && crypto.randomUUID) d = crypto.randomUUID();
    else d = "dev-" + Date.now() + "-" + Math.random().toString(36).slice(2, 8);
    localStorage.setItem("device_id", d);
  }
  return d;
}

export async function checkRegistered(deviceId) {
  try {
    const response = await getUserByDevice(deviceId);
    return !!response;
  } catch {
    return false;
  }
}
