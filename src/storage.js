export const ADMIN_MOBILES = ["9166552595", "9799671613"];
export const ADMIN_PASSWORD = "Piyush00@";

export const USER_STORAGE_KEY = "tapcoin_user";
export const USERS_STORAGE_KEY = "tapcoin_users";
export const SUBMISSIONS_STORAGE_KEY = "tapcoin_download_tasks_v1";
export const CUSTOM_TASKS_STORAGE_KEY = "tapcoin_custom_tasks_v1";

export const DEFAULT_MY_TASKS = [
  {
    taskId: "instagram_follow_10",
    taskType: "my",
    title: "Instagram Follow करो",
    priceRupees: 10,
    rewardCoins: 1000,
    isDefault: true
  }
];

export const DEFAULT_SHOP_TASKS = [
  {
    taskId: "shop_sharma_kirana_15",
    taskType: "shop",
    title: "Sharma Kirana - Follow करो",
    priceRupees: 15,
    rewardCoins: 1500,
    isDefault: true
  }
];

export const APP_SHARE_URL = "TapCoin Offline App";

export function todayKey() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

export function timeLabel() {
  return new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}

export function makePlayerId(mobile) {
  return "TC" + String(mobile || "").replace(/\D/g, "").slice(0, 10);
}

export function formatPaiseToRupees(paise) {
  return "₹" + ((Number(paise) || 0) / 100).toFixed(2);
}

export function isAdminMobile(mobile) {
  const clean = String(mobile || "").replace(/\D/g, "").slice(0, 10);
  return ADMIN_MOBILES.includes(clean);
}

export function createPlayerAccount(mobile) {
  const clean = String(mobile || "").replace(/\D/g, "").slice(0, 10);
  return {
    playerId: makePlayerId(clean),
    mobile: clean,
    blocked: false,
    coins: 0,
    totalTaps: 0,
    userName: clean ? `Player ${clean.slice(-4)}` : "TapCoin Player",
    lastDailyDay: "",
    lastCheckinDay: "",
    lastShareDay: "",
    milestoneClaimed: false,
    withdrawRequests: [],
    history: []
  };
}

export function loadUsersMap() {
  try {
    const raw = localStorage.getItem(USERS_STORAGE_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" ? parsed : {};
  } catch {
    return {};
  }
}

export function saveUsersMap(map) {
  try {
    localStorage.setItem(USERS_STORAGE_KEY, JSON.stringify(map));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadSavedSessionMobile() {
  try {
    const raw = localStorage.getItem(USER_STORAGE_KEY);
    if (!raw) return "";
    const parsed = JSON.parse(raw);
    if (parsed && /^\d{10}$/.test(String(parsed.mobile || ""))) {
      return String(parsed.mobile);
    }
    return "";
  } catch {
    return "";
  }
}

export function saveSessionMobile(mobile) {
  try {
    if (!mobile) {
      localStorage.removeItem(USER_STORAGE_KEY);
    } else {
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify({ mobile }));
    }
  } catch {
    // Ignore storage errors
  }
}

export function loadCustomTasks() {
  try {
    const raw = localStorage.getItem(CUSTOM_TASKS_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function saveCustomTasks(list) {
  try {
    localStorage.setItem(CUSTOM_TASKS_STORAGE_KEY, JSON.stringify(list));
  } catch {
    // Ignore storage errors
  }
}

export function loadSubmissions() {
  try {
    const raw = localStorage.getItem(SUBMISSIONS_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function saveSubmissions(list) {
  try {
    localStorage.setItem(SUBMISSIONS_STORAGE_KEY, JSON.stringify(list));
  } catch {
    // Ignore storage errors
  }
}

export function readFileAsCompressedDataUrl(file) {
  return new Promise((resolve) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = typeof reader.result === "string" ? reader.result : "";
      if (!result) {
        resolve("");
        return;
      }
      const img = new Image();
      img.onload = () => {
        const maxSide = 480;
        const scale = Math.min(maxSide / img.width, maxSide / img.height, 1);
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        if (!ctx) {
          resolve(result);
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL("image/jpeg", 0.65));
      };
      img.onerror = () => resolve(result);
      img.src = result;
    };
    reader.onerror = () => resolve("");
    reader.readAsDataURL(file);
  });
}
