// ============================================================
// AdMob Ad Slot Configuration
// Replace these placeholder IDs with your Real AdMob IDs later
// ============================================================
const ADMOB_AD_SLOTS = {
  AD_SLOT_1: "ca-app-pub-XXXXXXXXXXXXXXXX/1111111111", // Top Banner Ad (Home Page Top)
  AD_SLOT_2: "ca-app-pub-XXXXXXXXXXXXXXXX/2222222222", // Interstitial Ad (Every 10 Taps)
  AD_SLOT_3: "ca-app-pub-XXXXXXXXXXXXXXXX/3333333333", // Rewarded Ad (Watch Ad +10 Coin)
  AD_SLOT_4: "ca-app-pub-XXXXXXXXXXXXXXXX/4444444444", // App Open Ad (On App Launch)
  AD_SLOT_5: "ca-app-pub-XXXXXXXXXXXXXXXX/5555555555"  // Rewarded Interstitial Ad
};

// Reward Configuration (सब 10 Coins वाला System)
const dailyReward = 10; // 520 हटाके 10 कर दिया
const checkInReward = 10;
const watchVideoReward = 10;
const shareReward = 10;
const referReward = 10;

const STORAGE_KEY = "tapcoin_web_state_v2";
const USERS_STORAGE_KEY = "tapcoin_users";
const PLAYER_ID_KEY = "tapcoin_id";
const DOWNLOAD_TASKS_STORAGE_KEY = "tapcoin_download_tasks_v1";
const MY_TASKS_STORAGE_KEY = "myTasks";
const SHOP_TASKS_STORAGE_KEY = "shopTasks";
const ADMIN_MOBILES = ["9166552595", "9799671613"];
const TASK_ADMIN_PASSWORD = "Piyush00@";
const DEFAULT_MY_TASKS = [
  {
    taskId: "instagram_follow_10",
    taskType: "my",
    title: "Instagram Follow करो",
    priceRupees: 10,
    rewardCoins: 1000,
    isDefault: true
  }
];
const DEFAULT_SHOP_TASKS = [
  {
    taskId: "shop_sharma_kirana_15",
    taskType: "shop",
    title: "Sharma Kirana - Follow करो",
    priceRupees: 15,
    rewardCoins: 1500,
    isDefault: true
  }
];

const defaultState = {
  ownerUid: "",
  playerId: "",
  mobile: "",
  blocked: false,
  coins: 0,
  totalTaps: 0,
  userName: "TapCoin Player",
  lastCheckinDay: "",
  lastShareDay: "",
  milestoneClaimed: false,
  withdrawRequests: [],
  history: []
};

const APP_SHARE_URL = "https://ais-pre-v52zgiylpztasawqq4u3ew-1015863730839.asia-southeast1.run.app";
const APP_SHARE_MESSAGE = "TapCoin App Download करो, Tap करके पैसे कमाओ! 💰\nInstall करके Login करो: " + APP_SHARE_URL;

const USER_STORAGE_KEY = "tapcoin_user";

// Data Firebase Cloud Firestore में Save होगा
let userData = readSavedUser();
let state = userData ? createStateFromMobile(userData.mobile) : { ...defaultState };
let pendingAdReward = 0;
let pendingAdReason = "";
let toastTimer = null;

// Cloud login & admin coordination state
let pendingCloudLogin = null;
let pendingVerifyMobile = null;
let pendingSilentRefreshMobile = null;
let cloudAdminPlayersMap = {};
let playerDownloadSubmissions = [];
let adminDownloadSubmissions = [];
let selectedScreenshotDataUrl = "";
let isSubmittingDownloadTask = false;

// In-App Upload + Dynamic Task Add state
let cloudCustomTasks = [];
let activeScreenshotTarget = "download_task";
let selectedProofDataUrl = "";
let selectedUploadTask = null;
let activeProofSubmitPending = false;
let isCreatingCustomTask = false;

// Login & Auth DOM Elements
const loginBox = document.getElementById("loginBox");
const appBox = document.getElementById("appBox");
const mobileInput = document.getElementById("mobile");
const otpInput = document.getElementById("otp");
const otpDemoNoticeEl = document.getElementById("otp-demo-notice");
const loginMsgEl = document.getElementById("loginMsg");
const loginCloudStatusEl = document.getElementById("login-cloud-status");
const userMobileEl = document.getElementById("userMobile");
const myMobileEl = document.getElementById("myMobile");
const profileMobileLineEl = document.getElementById("profile-mobile-line");
const accountMobileInfoEl = document.getElementById("account-mobile-info");
const accountCloudEmailEl = document.getElementById("account-cloud-email");

// DOM Elements
const coinBalanceEl = document.getElementById("coin-balance");
const coinCountEl = document.getElementById("coin-count");
const coinsEl = document.getElementById("coins");
const coinDisplayEl = document.getElementById("coin");
const myIdEl = document.getElementById("myId");
const adminIdBadgeEl = document.getElementById("admin-id-badge");
const blockedStatusPillEl = document.getElementById("blocked-status-pill");
const openAdminFromHomeBtn = document.getElementById("open-admin-from-home");
const openTaskAdminBtn = document.getElementById("open-task-admin-btn");
const profileAdminCardEl = document.getElementById("profile-admin-card");
const nameInputEl = document.getElementById("nameInput");
const totalTapsEl = document.getElementById("total-taps-value");
const tapCycleEl = document.getElementById("tap-cycle-value");
const bigTapBtn = document.getElementById("big-tap-button");
const floatingGainEl = document.getElementById("floating-gain");

const downloadTaskStatusPillEl = document.getElementById("download-task-status-pill");
const downloadTaskDescEl = document.getElementById("download-task-desc");
const downloadTaskAppBtn = document.getElementById("download-task-app-btn");
const downloadTaskUploadBtn = document.getElementById("download-task-upload-btn");
const downloadScreenshotFileInput = document.getElementById("download-screenshot-file");
const downloadTaskPreviewWrap = document.getElementById("download-task-preview-wrap");
const downloadTaskPreviewImg = document.getElementById("download-task-preview-img");
const downloadTaskChangeBtn = document.getElementById("download-task-change-btn");
const downloadTaskSubmitBtn = document.getElementById("download-task-submit-btn");

const myTasksCountEl = document.getElementById("my-tasks-count");
const shopTasksCountEl = document.getElementById("shop-tasks-count");
const myTasksListEl = document.getElementById("myTasks");
const shopTasksListEl = document.getElementById("shopTasks");
const uploadBoxEl = document.getElementById("uploadBox");
const uploadSelectedTaskEl = document.getElementById("upload-selected-task");
const proofFileInput = document.getElementById("proof");
const proofPreviewWrap = document.getElementById("proof-preview-wrap");
const proofPreviewImg = document.getElementById("proof-preview-img");
const submitProofBtn = document.getElementById("submit-proof-btn");
const uploadMsgEl = document.getElementById("uploadMsg");
const taskAdminBoxEl = document.getElementById("task-admin-box");
const adminNumInput = document.getElementById("adminNum");
const taskTypeSelect = document.getElementById("taskType");
const newTaskInput = document.getElementById("newTask");
const newPriceInput = document.getElementById("newPrice");
const addTaskBtn = document.getElementById("add-task-btn");
const taskAdminMsgEl = document.getElementById("taskAdminMsg");

const watchRewardedBtn = document.getElementById("watch-rewarded-ad-btn");
const dailyCheckinBtn = document.getElementById("daily-checkin-btn");
const shareTaskBadgeEl = document.getElementById("share-task-badge");
const shareTaskDescEl = document.getElementById("share-task-desc");
const shareAppBtn = document.getElementById("share-app-btn");
const milestoneStatusEl = document.getElementById("milestone-status");
const milestoneClaimBtn = document.getElementById("milestone-claim-btn");

const shareModal = document.getElementById("share-modal");
const shareModalCloseX = document.getElementById("share-modal-close-x");
const shareWhatsappBtn = document.getElementById("share-whatsapp-btn");
const shareTelegramBtn = document.getElementById("share-telegram-btn");
const shareOtherBtn = document.getElementById("share-other-btn");

const withdrawRupeeBalanceEl = document.getElementById("withdraw-rupee-balance");
const withdrawCoinsBalanceEl = document.getElementById("withdraw-coins-balance");
const withdrawAmountInput = document.getElementById("amount");
const withdrawUpiInput = document.getElementById("upi");
const withdrawMsgEl = document.getElementById("msg");
const userWithdrawListEl = document.getElementById("user-withdraw-list");
const activityHistoryListEl = document.getElementById("activity-history-list");

const profileAvatarEl = document.getElementById("profile-avatar");
const profileNameDisplayEl = document.getElementById("profile-name-display");
const profileStatsLineEl = document.getElementById("profile-stats-line");
const profileNameInput = document.getElementById("profile-name-input");
const saveProfileBtn = document.getElementById("save-profile-btn");
const apkActionMsgEl = document.getElementById("apk-action-msg");
const profilePendingCountEl = document.getElementById("profile-pending-count");

// Admin Panel Elements
const openAdminFromProfileBtn = document.getElementById("open-admin-from-profile");
const adminBackBtn = document.getElementById("admin-back-btn");
const adminPendingBadgeEl = document.getElementById("admin-pending-badge");
const adminPendingListEl = document.getElementById("admin-pending-list");
const adminDownloadPendingBadgeEl = document.getElementById("admin-download-pending-badge");
const adminDownloadTasksListEl = document.getElementById("admin-download-tasks-list");
const adminCustomTasksBadgeEl = document.getElementById("admin-custom-tasks-badge");
const adminCustomTasksListEl = document.getElementById("admin-custom-tasks-list");
const adminSearchInput = document.getElementById("search");
const adminTotalUsersEl = document.getElementById("totalUsers");
const adminTotalCoinsEl = document.getElementById("totalCoins");
const adminUserListEl = document.getElementById("userList");

const screenshotViewerModal = document.getElementById("screenshot-viewer-modal");
const screenshotViewerImg = document.getElementById("screenshot-viewer-img");
const screenshotViewerCloseX = document.getElementById("screenshot-viewer-close-x");
const screenshotViewerCloseBtn = document.getElementById("screenshot-viewer-close-btn");

const adminPwModal = document.getElementById("admin-password-modal");
const adminPwInput = document.getElementById("admin-password-input");
const adminPwCloseX = document.getElementById("admin-pw-close-x");
const adminPwCancelBtn = document.getElementById("admin-pw-cancel-btn");
const adminPwSubmitBtn = document.getElementById("admin-pw-submit-btn");

const deleteConfirmModal = document.getElementById("delete-confirm-modal");
const deleteConfirmMsgEl = document.getElementById("delete-confirm-message");
const deleteConfirmCloseX = document.getElementById("delete-confirm-close-x");
const deleteCancelBtn = document.getElementById("delete-cancel-btn");
const deleteConfirmBtn = document.getElementById("delete-confirm-btn");

const navButtons = document.querySelectorAll(".nav-btn");
const pages = document.querySelectorAll(".page");

const adModal = document.getElementById("fullscreen-ad-modal");
const adModalSlotEl = document.getElementById("ad-modal-slot");
const adModalDescEl = document.getElementById("ad-modal-desc");
const adModalCloseX = document.getElementById("ad-modal-close-x");
const adModalActionBtn = document.getElementById("ad-modal-action-btn");
const toastEl = document.getElementById("toast");

let pendingDeleteId = null;
let adminReturnPage = "home";

function hasCloudBridge() {
  return Boolean(window.AndroidCloud && typeof window.AndroidCloud.checkMobileAccount === "function");
}

function formatPaiseToRupees(paise) {
  return "₹" + ((Number(paise) || 0) / 100).toFixed(2);
}

function readSavedUser() {
  try {
    const raw = localStorage.getItem(USER_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (parsed && typeof parsed.mobile === "string" && /^\d{10}$/.test(parsed.mobile)) {
      return parsed;
    }
    return null;
  } catch (err) {
    return null;
  }
}

function makePlayerIdFromMobile(mobile) {
  return "TC" + String(mobile || "").replace(/\D/g, "").slice(0, 10);
}

function createStateFromMobile(mobile) {
  const pid = makePlayerIdFromMobile(mobile);
  try {
    const rawUserState = localStorage.getItem("user_" + mobile);
    if (rawUserState && !hasCloudBridge()) {
      const restored = { ...defaultState, ...JSON.parse(rawUserState) };
      restored.mobile = mobile;
      restored.playerId = pid;
      return restored;
    }
  } catch (err) {
    // Ignore parse errors
  }
  return {
    ...defaultState,
    mobile,
    playerId: pid,
    userName: "Player " + String(mobile).slice(-4)
  };
}

function applyCloudAccountToState(account, mobile) {
  const pid = makePlayerIdFromMobile(mobile);
  return {
    ...defaultState,
    ownerUid: account && account.ownerUid ? String(account.ownerUid) : "",
    playerId: pid,
    mobile,
    blocked: Boolean(account && account.blocked),
    coins: Number(account && account.coins) || 0,
    totalTaps: Number(account && account.totalTaps) || 0,
    userName: (account && account.userName ? String(account.userName) : ("Player " + mobile.slice(-4))).trim() || ("Player " + mobile.slice(-4)),
    lastCheckinDay: account && account.lastCheckinDay ? String(account.lastCheckinDay) : "",
    lastShareDay: account && account.lastShareDay ? String(account.lastShareDay) : "",
    milestoneClaimed: Boolean(account && account.milestoneClaimed),
    withdrawRequests: Array.isArray(account && account.withdrawRequests) ? account.withdrawRequests : [],
    history: Array.isArray(account && account.history) ? account.history : []
  };
}

function loadUsersMap() {
  if (hasCloudBridge() && Object.keys(cloudAdminPlayersMap).length > 0) {
    return cloudAdminPlayersMap;
  }
  try {
    return JSON.parse(localStorage.getItem(USERS_STORAGE_KEY) || "{}") || {};
  } catch (err) {
    return {};
  }
}

function saveUsersMap(usersMap) {
  try {
    localStorage.setItem(USERS_STORAGE_KEY, JSON.stringify(usersMap));
  } catch (err) {
    // Ignore storage quota errors
  }
}



function loadLocalDownloadTasks() {
  try {
    const raw = localStorage.getItem(DOWNLOAD_TASKS_STORAGE_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch (err) {
    return [];
  }
}

function saveLocalDownloadTasks(list) {
  try {
    localStorage.setItem(DOWNLOAD_TASKS_STORAGE_KEY, JSON.stringify(list));
  } catch (err) {
    // Ignore
  }
}

function ensurePlayerId(targetState) {
  if (userData && userData.mobile && /^\d{10}$/.test(userData.mobile)) {
    const pid = makePlayerIdFromMobile(userData.mobile);
    if (targetState) {
      targetState.playerId = pid;
      targetState.mobile = userData.mobile;
    }
    return pid;
  }
  if (targetState && typeof targetState.playerId === "string" && targetState.playerId.trim()) {
    return targetState.playerId.trim();
  }
  return "TC0000000000";
}

function isCurrentPlayerBlocked() {
  const pid = ensurePlayerId(state);
  const cloudEntry = cloudAdminPlayersMap[pid];
  const blocked = Boolean(state.blocked || (cloudEntry && cloudEntry.blocked));
  if (blocked) {
    state.blocked = true;
    showToast("तुम Block हो!");
    return true;
  }
  return false;
}

function saveState() {
  try {
    const pid = ensurePlayerId(state);
    if (userData && userData.mobile) {
      userData = {
        mobile: userData.mobile,
        playerId: pid,
        lastLoginAt: userData.lastLoginAt || Date.now()
      };
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(userData));
      localStorage.setItem(PLAYER_ID_KEY, pid);

      const summaryEntry = {
        ownerUid: state.ownerUid || "",
        name: state.userName || "Player",
        mobile: userData.mobile,
        coins: Number(state.coins) || 0,
        blocked: Boolean(state.blocked),
        withdrawRequests: Array.isArray(state.withdrawRequests) ? state.withdrawRequests : []
      };

      if (!hasCloudBridge()) {
        localStorage.setItem("user_" + userData.mobile, JSON.stringify(state));
        const users = loadUsersMap();
        users[pid] = summaryEntry;
        saveUsersMap(users);
      } else {
        cloudAdminPlayersMap[pid] = summaryEntry;
        if (typeof window.AndroidCloud.saveAccountState === "function") {
          window.AndroidCloud.saveAccountState(userData.mobile, JSON.stringify(state));
        }
      }
    }
  } catch (err) {
    // Ignore storage errors
  }
}

function getCurrentSessionMobile() {
  const mobile = String((userData && userData.mobile) || state.mobile || "").replace(/\D/g, "").slice(0, 10);
  if (mobile) return mobile;
  const pid = String(state.playerId || "");
  return pid.startsWith("TC") ? pid.slice(2, 12) : "";
}

function isAdminMobileSession() {
  const mobile = getCurrentSessionMobile();
  return ADMIN_MOBILES.includes(mobile);
}

function syncAdminVisibilityUI() {
  const isAdmin = isAdminMobileSession();
  if (adminIdBadgeEl) adminIdBadgeEl.classList.toggle("hidden", !isAdmin);
  if (openAdminFromHomeBtn) openAdminFromHomeBtn.classList.toggle("hidden", !isAdmin);
  if (profileAdminCardEl) profileAdminCardEl.classList.toggle("hidden", !isAdmin);
  if (openTaskAdminBtn) openTaskAdminBtn.classList.toggle("hidden", !isAdmin);
  if (!isAdmin) {
    if (taskAdminBoxEl) taskAdminBoxEl.classList.add("hidden");
    const adminPageEl = document.getElementById("page-admin");
    if (adminPageEl && adminPageEl.classList.contains("active")) {
      switchPage("home");
    }
  }
}

function updateAuthGateUI() {
  const isLoggedIn = Boolean(userData && userData.mobile);
  const cloudEmail = hasCloudBridge() && typeof window.AndroidCloud.getSignedInEmail === "function"
    ? window.AndroidCloud.getSignedInEmail()
    : "";

  if (loginCloudStatusEl) {
    loginCloudStatusEl.textContent = cloudEmail
      ? `☁️ Firebase Cloud (${cloudEmail}) • Mobile = TC ID`
      : "☁️ Firebase Cloud Sync Ready • Mobile = TC ID";
  }
  if (accountCloudEmailEl) {
    accountCloudEmailEl.textContent = cloudEmail
      ? `Firebase Cloud: ${cloudEmail}`
      : "Firebase Cloud: Connected";
  }

  if (isLoggedIn) {
    loginBox.classList.add("hidden");
    appBox.classList.remove("hidden");
    if (userMobileEl) userMobileEl.textContent = userData.mobile;
    if (myMobileEl) myMobileEl.textContent = userData.mobile;
    if (profileMobileLineEl) profileMobileLineEl.textContent = `Mobile: +91 ${userData.mobile}`;
    if (accountMobileInfoEl) accountMobileInfoEl.textContent = `Logged in: +91 ${userData.mobile} (${makePlayerIdFromMobile(userData.mobile)})`;
  } else {
    appBox.classList.add("hidden");
    loginBox.classList.remove("hidden");
    if (adModal) adModal.classList.add("hidden");
    if (shareModal) shareModal.classList.add("hidden");
    if (userMobileEl) userMobileEl.textContent = "Player";
    if (myMobileEl) myMobileEl.textContent = "-";
  }
  syncAdminVisibilityUI();
}

function todayKey() {
  return new Date().toISOString().slice(0, 10);
}

function addHistory(title, delta) {
  state.history.unshift({
    title,
    delta,
    time: new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })
  });
  if (state.history.length > 25) {
    state.history = state.history.slice(0, 25);
  }
}

function showToast(message) {
  toastEl.textContent = message;
  toastEl.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toastEl.classList.add("hidden");
  }, 2400);
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function render() {
  const pid = ensurePlayerId(state);
  if (myIdEl) {
    myIdEl.textContent = pid;
  }
  if (myMobileEl) {
    myMobileEl.textContent = (userData && userData.mobile) ? userData.mobile : "-";
  }
  if (blockedStatusPillEl) {
    blockedStatusPillEl.classList.toggle("hidden", !state.blocked);
  }
  syncAdminVisibilityUI();
  coinBalanceEl.textContent = state.coins.toLocaleString();
  if (coinCountEl) {
    coinCountEl.textContent = String(state.coins);
  }
  if (coinsEl) {
    coinsEl.textContent = String(state.coins);
  }
  if (coinDisplayEl) {
    coinDisplayEl.textContent = `\u{1FA99} ${state.coins} Coins`;
  }
  totalTapsEl.textContent = state.totalTaps.toLocaleString();

  const cycleCount = state.totalTaps % 10;
  tapCycleEl.textContent = `${cycleCount} / 10`;

  renderTaskList();
  renderDownloadTaskUI();

  // Task page updates
  const checkedInToday = state.lastCheckinDay === todayKey();
  dailyCheckinBtn.disabled = checkedInToday;
  dailyCheckinBtn.textContent = checkedInToday ? "Claimed" : `Claim +${checkInReward}`;

  const sharedToday = state.lastShareDay === todayKey();
  shareTaskBadgeEl.textContent = sharedToday ? "CLAIMED TODAY" : "1 TIME / DAY";
  shareTaskDescEl.textContent = sharedToday
    ? "Shared today! +10 Coins claimed. Come back tomorrow."
    : "Share TapCoin on WhatsApp or Telegram for +10 Coins.";

  if (state.milestoneClaimed) {
    milestoneStatusEl.textContent = "Completed (25 / 25 taps)";
    milestoneClaimBtn.disabled = true;
    milestoneClaimBtn.textContent = "Claimed";
  } else {
    const clampedTaps = Math.min(state.totalTaps, 25);
    milestoneStatusEl.textContent = `Progress: ${clampedTaps} / 25 taps`;
    milestoneClaimBtn.disabled = state.totalTaps < 25;
    milestoneClaimBtn.textContent = "+25 Coins";
  }

  // Withdraw (Only UPI) updates
  if (withdrawRupeeBalanceEl) {
    withdrawRupeeBalanceEl.textContent = formatPaiseToRupees(state.coins || 0);
  }
  if (withdrawCoinsBalanceEl) {
    withdrawCoinsBalanceEl.textContent = (Number(state.coins) || 0).toLocaleString();
  }
  if (userWithdrawListEl) {
    if (!Array.isArray(state.withdrawRequests) || state.withdrawRequests.length === 0) {
      userWithdrawListEl.innerHTML = `<li class="history-empty">No withdraw requests yet.</li>`;
    } else {
      userWithdrawListEl.innerHTML = state.withdrawRequests
        .map((req) => {
          const cls = String(req.status || "PENDING").toLowerCase();
          const paise = Number(req.amountPaise) || Number(req.amountCoins) || 0;
          const label = `${formatPaiseToRupees(paise)} (${Number(req.amountCoins) || 0} Coins)`;
          return `
            <li class="history-item">
              <div>
                <div><strong>${escapeHtml(label)}</strong> • ${escapeHtml(req.upi || "")}</div>
                <small style="color:#94a3b8">${escapeHtml(req.time || "")}</small>
              </div>
              <span class="status-pill ${cls}">${escapeHtml(req.status || "PENDING")}</span>
            </li>
          `;
        })
        .join("");
    }
  }
  if (activityHistoryListEl) {
    if (!Array.isArray(state.history) || state.history.length === 0) {
      activityHistoryListEl.innerHTML = `<li class="history-empty">No activity yet. Start tapping!</li>`;
    } else {
      activityHistoryListEl.innerHTML = state.history
        .map((item) => {
          const delta = Number(item.delta) || 0;
          const isDebit = delta < 0;
          const sign = isDebit ? "" : "+";
          const badgeText = `${sign}${delta} Coins`;
          return `
            <li class="history-item">
              <div>
                <div>${escapeHtml(item.title || "")}</div>
                <small style="color:#94a3b8">${escapeHtml(item.time || "")}</small>
              </div>
              <span class="history-delta ${isDebit ? "debit" : ""}">
                ${escapeHtml(badgeText)}
              </span>
            </li>
          `;
        })
        .join("");
    }
  }

  // Profile updates
  const cleanName = (state.userName || "TapCoin Player").trim() || "TapCoin Player";
  profileAvatarEl.textContent = cleanName.charAt(0).toUpperCase();
  profileNameDisplayEl.textContent = cleanName;
  profileStatsLineEl.textContent = `ID: ${pid} • ${state.coins.toLocaleString()} Coins • ${state.totalTaps} Taps`;
  if (document.activeElement !== profileNameInput) {
    profileNameInput.value = cleanName;
  }
  if (nameInputEl && document.activeElement !== nameInputEl) {
    nameInputEl.value = cleanName === "TapCoin Player" || cleanName.startsWith("Player ") ? "" : cleanName;
  }

  const allPendingCount = collectAllPendingRequests().length + collectPendingDownloadTasks().length;
  profilePendingCountEl.textContent = String(allPendingCount);
}

function collectPendingDownloadTasks() {
  const sourceList = hasCloudBridge() ? adminDownloadSubmissions : loadLocalDownloadTasks();
  return sourceList.filter((item) => item && item.status === "PENDING");
}

function getPlayerSubmissionsList() {
  const pid = ensurePlayerId(state);
  return hasCloudBridge()
    ? playerDownloadSubmissions
    : loadLocalDownloadTasks().filter((s) => s.playerId === pid);
}

function loadLocalTasksForType(taskType) {
  const isShop = taskType === "shop";
  const storageKey = isShop ? SHOP_TASKS_STORAGE_KEY : MY_TASKS_STORAGE_KEY;
  const defaults = isShop ? DEFAULT_SHOP_TASKS : DEFAULT_MY_TASKS;
  try {
    const raw = localStorage.getItem(storageKey);
    if (!raw) return [...defaults];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed) || parsed.length === 0) return [...defaults];
    return parsed.map((t, idx) => {
      const title = String((t && (t.title || t.name)) || "").trim();
      const priceRupees = Math.max(1, parseInt((t && (t.priceRupees ?? t.price)) || 10, 10) || 10);
      const rewardCoins = Number(t && t.rewardCoins) || priceRupees * 100;
      const taskId = String((t && t.taskId) || `local_${taskType}_${idx}`);
      return {
        taskId,
        taskType: isShop ? "shop" : "my",
        title: title || "Task",
        priceRupees,
        rewardCoins,
        isDefault: Boolean(t && t.isDefault)
      };
    });
  } catch (err) {
    return [...defaults];
  }
}

function saveLocalTasksForType(taskType, list) {
  const storageKey = taskType === "shop" ? SHOP_TASKS_STORAGE_KEY : MY_TASKS_STORAGE_KEY;
  try {
    localStorage.setItem(storageKey, JSON.stringify(list));
  } catch (err) {
    // Ignore storage errors
  }
}

function getTasksByCategory(taskType) {
  const isShop = taskType === "shop";
  const defaults = isShop ? DEFAULT_SHOP_TASKS : DEFAULT_MY_TASKS;
  if (hasCloudBridge()) {
    const matching = cloudCustomTasks.filter((t) => (t.taskType === "shop" ? "shop" : "my") === (isShop ? "shop" : "my"));
    return [...matching, ...defaults];
  }
  return loadLocalTasksForType(isShop ? "shop" : "my");
}

function getAllDynamicTasks() {
  return [...getTasksByCategory("my"), ...getTasksByCategory("shop")];
}

function renderTaskCategoryHtml(tasks, subs) {
  return tasks
    .map((t) => {
      const latestSub = subs.find((s) => s && s.taskId === t.taskId) || null;
      const statusText = latestSub ? String(latestSub.status || "") : "";
      const isActive = selectedUploadTask && selectedUploadTask.taskId === t.taskId;
      const statusBadge = statusText
        ? `<span class="status-pill ${statusText.toLowerCase()}">${escapeHtml(statusText)}</span>`
        : "";
      const btnDisabled = statusText === "PENDING" || statusText === "APPROVED";
      const btnText = statusText === "PENDING"
        ? "Pending"
        : statusText === "APPROVED"
          ? "Done ✓"
          : "Upload";
      return `
        <div class="dynamic-task-item ${isActive ? "active-upload" : ""}">
          <div class="dynamic-task-info">
            <div class="dynamic-task-title">${escapeHtml(t.title)}</div>
            <div class="dynamic-task-reward">&#8377;${escapeHtml(String(t.priceRupees))} &bull; +${Number(t.rewardCoins).toLocaleString()} Coins ${statusBadge}</div>
          </div>
          <button
            type="button"
            class="task-upload-btn"
            data-upload-task-id="${escapeHtml(t.taskId)}"
            ${btnDisabled ? "disabled" : ""}
          >
            ${btnText}
          </button>
        </div>
      `;
    })
    .join("");
}

function renderTaskList() {
  const subs = getPlayerSubmissionsList();
  const myList = getTasksByCategory("my");
  const shopList = getTasksByCategory("shop");

  if (myTasksCountEl) {
    myTasksCountEl.textContent = `${myList.length} ${myList.length === 1 ? "Task" : "Tasks"}`;
  }
  if (shopTasksCountEl) {
    shopTasksCountEl.textContent = `${shopList.length} ${shopList.length === 1 ? "Task" : "Tasks"}`;
  }
  if (myTasksListEl) {
    myTasksListEl.innerHTML = renderTaskCategoryHtml(myList, subs);
  }
  if (shopTasksListEl) {
    shopTasksListEl.innerHTML = renderTaskCategoryHtml(shopList, subs);
  }
}
window.showAll = renderTaskList;

function renderProofUploadPreview() {
  if (!proofPreviewWrap || !proofPreviewImg) return;
  if (selectedProofDataUrl) {
    proofPreviewImg.src = selectedProofDataUrl;
    proofPreviewWrap.classList.remove("hidden");
  } else {
    proofPreviewImg.removeAttribute("src");
    proofPreviewWrap.classList.add("hidden");
  }
  if (submitProofBtn) {
    submitProofBtn.disabled = activeProofSubmitPending;
    submitProofBtn.textContent = activeProofSubmitPending ? "Uploading..." : "Upload करो";
  }
}

function renderDownloadTaskUI() {
  if (!downloadTaskStatusPillEl || !downloadTaskDescEl) return;
  const subs = getPlayerSubmissionsList().filter(
    (s) => !s.taskId || s.taskId === "app_download_100"
  );
  const latest = subs.length > 0 ? subs[0] : null;

  downloadTaskStatusPillEl.className = "status-pill";
  if (latest && latest.status === "APPROVED") {
    downloadTaskStatusPillEl.classList.add("approved");
    downloadTaskStatusPillEl.textContent = "APPROVED";
    downloadTaskDescEl.textContent = "Approved! +100 Coins आपके Account में आ चुके हैं ✅";
    if (downloadTaskUploadBtn) {
      downloadTaskUploadBtn.disabled = true;
      downloadTaskUploadBtn.textContent = "Completed ✓";
    }
    if (downloadTaskPreviewWrap) downloadTaskPreviewWrap.classList.add("hidden");
    return;
  }

  if (latest && latest.status === "PENDING") {
    downloadTaskStatusPillEl.classList.add("pending");
    downloadTaskStatusPillEl.textContent = "PENDING";
    downloadTaskDescEl.textContent = "Screenshot Upload हो गया है! Admin Approve करते ही +100 Coins Account में आ जाएंगे।";
    if (downloadTaskUploadBtn) {
      downloadTaskUploadBtn.disabled = true;
      downloadTaskUploadBtn.textContent = "Under Review...";
    }
    if (downloadTaskPreviewWrap && downloadTaskPreviewImg && latest.screenshotDataUrl) {
      downloadTaskPreviewImg.src = latest.screenshotDataUrl;
      downloadTaskPreviewWrap.classList.remove("hidden");
    }
    if (downloadTaskChangeBtn) downloadTaskChangeBtn.classList.add("hidden");
    if (downloadTaskSubmitBtn) downloadTaskSubmitBtn.classList.add("hidden");
    return;
  }

  if (downloadTaskChangeBtn) downloadTaskChangeBtn.classList.remove("hidden");
  if (downloadTaskSubmitBtn) {
    downloadTaskSubmitBtn.classList.remove("hidden");
    downloadTaskSubmitBtn.disabled = isSubmittingDownloadTask;
    downloadTaskSubmitBtn.textContent = isSubmittingDownloadTask ? "Uploading..." : "Submit (+100 Coins)";
  }
  if (downloadTaskUploadBtn) {
    downloadTaskUploadBtn.disabled = false;
    downloadTaskUploadBtn.textContent = "2. Screenshot Upload";
  }

  if (latest && latest.status === "REJECTED") {
    downloadTaskStatusPillEl.classList.add("rejected");
    downloadTaskStatusPillEl.textContent = "REJECTED";
    downloadTaskDescEl.textContent = "पिछला Screenshot Reject हुआ — कृपया सही Screenshot फिर से Upload करें।";
  } else {
    downloadTaskStatusPillEl.classList.add("pending");
    downloadTaskStatusPillEl.textContent = "NEW";
    downloadTaskDescEl.textContent = "1. App Download करें • 2. Screenshot Upload करें • 3. Admin Approve करे तो +100 Coins आपके Account में आ जाएं!";
  }

  if (downloadTaskPreviewWrap && downloadTaskPreviewImg) {
    if (selectedScreenshotDataUrl) {
      downloadTaskPreviewImg.src = selectedScreenshotDataUrl;
      downloadTaskPreviewWrap.classList.remove("hidden");
    } else {
      downloadTaskPreviewImg.removeAttribute("src");
      downloadTaskPreviewWrap.classList.add("hidden");
    }
  }
}

// Collect pending requests across ALL players for Admin Panel
function collectAllPendingRequests() {
  const users = loadUsersMap();
  const seenKeys = new Set();
  const pending = [];

  Object.keys(users).forEach((pid) => {
    const u = users[pid];
    if (!u || !Array.isArray(u.withdrawRequests)) return;
    u.withdrawRequests.forEach((req) => {
      if (!req || req.status !== "PENDING") return;
      const key = `${pid}_${req.id}`;
      if (seenKeys.has(key)) return;
      seenKeys.add(key);
      pending.push({
        ownerUid: u.ownerUid || req.ownerUid || state.ownerUid || "",
        playerId: pid,
        mobile: u.mobile || req.mobile || pid.replace(/^TC/, ""),
        userName: req.userName || u.name || "Player",
        id: req.id,
        upi: req.upi || "",
        source: req.source || "COINS",
        amountCoins: Number(req.amountCoins) || 0,
        amountPaise: Number(req.amountPaise) || Number(req.amountCoins) || 0,
        time: req.time || ""
      });
    });
  });

  // Ensure current logged-in player's pending requests are included even before cloud refresh
  const myPid = ensurePlayerId(state);
  if (Array.isArray(state.withdrawRequests)) {
    state.withdrawRequests.forEach((req) => {
      if (!req || req.status !== "PENDING") return;
      const key = `${myPid}_${req.id}`;
      if (seenKeys.has(key)) return;
      seenKeys.add(key);
      pending.push({
        ownerUid: state.ownerUid || req.ownerUid || "",
        playerId: myPid,
        mobile: state.mobile || (userData && userData.mobile) || "",
        userName: req.userName || state.userName || "TapCoin Player",
        id: req.id,
        upi: req.upi || "",
        source: req.source || "COINS",
        amountCoins: Number(req.amountCoins) || 0,
        amountPaise: Number(req.amountPaise) || Number(req.amountCoins) || 0,
        time: req.time || ""
      });
    });
  }

  return pending;
}

// Navigation across Home, Task, Withdraw, Profile, and Admin
function switchPage(pageName) {
  pages.forEach((page) => {
    page.classList.toggle("active", page.id === `page-${pageName}`);
  });
  navButtons.forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.page === pageName);
  });
}

navButtons.forEach((btn) => {
  btn.addEventListener("click", () => {
    switchPage(btn.dataset.page);
  });
});

document.getElementById("header-coin-pill").addEventListener("click", () => {
  switchPage("withdraw");
});

openAdminFromProfileBtn.addEventListener("click", () => {
  adminReturnPage = "profile";
  window.showAdmin();
});
if (adminBackBtn) {
  adminBackBtn.addEventListener("click", () => window.hideAdmin());
}

// Full-Screen Ad Modal Controller
function openFullScreenAd({ slotKey, title, buttonText, rewardCoins = 0, rewardTitle = "" }) {
  pendingAdReward = rewardCoins;
  pendingAdReason = rewardTitle;

  const adMobId = ADMOB_AD_SLOTS[slotKey] || "";
  adModalSlotEl.textContent = `${slotKey} • ${title}`;
  adModalDescEl.textContent = `AdMob Slot: ${slotKey} (${adMobId})`;
  adModalActionBtn.textContent = buttonText;
  adModalActionBtn.disabled = false;
  adModalCloseX.disabled = false;
  adModal.classList.remove("hidden");
}

function closeFullScreenAd(claimReward) {
  adModal.classList.add("hidden");
  if (claimReward && pendingAdReward > 0) {
    state.coins += pendingAdReward;
    addHistory(pendingAdReason || "Rewarded Ad", pendingAdReward);
    saveState();
    render();
    showToast(`+${pendingAdReward} Coins added!`);
  }
  pendingAdReward = 0;
  pendingAdReason = "";
}

adModalCloseX.addEventListener("click", () => closeFullScreenAd(false));
adModalActionBtn.addEventListener("click", () => closeFullScreenAd(true));

// Rewarded Ad - Coin wala ("📺 Ad देखो +10 Coins")
let rewardedTimer = null;
window.watchAd = function watchAd() {
  if (isCurrentPlayerBlocked()) return;
  if (rewardedTimer) return;

  pendingAdReward = 0;
  pendingAdReason = "";
  let secondsLeft = 3;

  adModalSlotEl.textContent = "REWARDED AD • +10 COINS";
  adModalDescEl.textContent = `Ad देखो, फिर +10 Coins मिलेंगे! (${secondsLeft}s)`;
  adModalActionBtn.textContent = `Wait ${secondsLeft}s...`;
  adModalActionBtn.disabled = true;
  adModalCloseX.disabled = true;
  adModal.classList.remove("hidden");

  rewardedTimer = setInterval(() => {
    secondsLeft -= 1;
    if (secondsLeft > 0) {
      adModalDescEl.textContent = `Ad देखो, फिर +10 Coins मिलेंगे! (${secondsLeft}s)`;
      adModalActionBtn.textContent = `Wait ${secondsLeft}s...`;
    } else {
      clearInterval(rewardedTimer);
      rewardedTimer = null;

      state.coins = (parseInt(state.coins, 10) || 0) + 10;
      addHistory("Ad देखो +10 Coins", 10);
      saveState();
      render();

      adModalDescEl.textContent = "Mubarak! +10 Coins मिल गए!";
      adModalActionBtn.textContent = "Collect & Close (+10 Coins)";
      adModalActionBtn.disabled = false;
      adModalCloseX.disabled = false;
      showToast("Mubarak! +10 Coins मिल गए!");
    }
  }, 1000);
};
window.showRewardedAd = window.watchAd;

window.updateCoins = function updateCoins() {
  saveState();
  render();
};

// सब 10 Coins वाला System: watchVideo, shareApp, referFriend, dailyBonus
window.watchVideo = function watchVideo() {
  if (isCurrentPlayerBlocked()) return;
  state.coins = (parseInt(state.coins, 10) || 0) + watchVideoReward;
  addHistory(`Watch Video (+${watchVideoReward} Coins)`, watchVideoReward);
  updateCoins();
  showToast(`+${watchVideoReward} Coins - Video के लिए`);
};

window.referFriend = function referFriend() {
  if (isCurrentPlayerBlocked()) return;
  const referMsg = `TapCoin App Download करो, Tap करके पैसे कमाओ! 💰\nInstall करके Login करो! My ID: ${ensurePlayerId(state)} • ${APP_SHARE_URL}`;
  try {
    if (window.AndroidShare && typeof window.AndroidShare.shareGeneric === "function") {
      window.AndroidShare.shareGeneric(referMsg);
    } else if (navigator.share) {
      navigator.share({ title: "TapCoin Refer", text: referMsg, url: APP_SHARE_URL }).catch(() => {});
    } else if (navigator.clipboard) {
      navigator.clipboard.writeText(referMsg).catch(() => {});
    }
  } catch (err) {
    // Ignore share fallback errors
  }

  state.coins = (parseInt(state.coins, 10) || 0) + referReward;
  addHistory(`Refer Friend (+${referReward} Coins)`, referReward);
  updateCoins();
  showToast(`+${referReward} Coins - Refer के लिए`);
};

// Daily Bonus - 10 Coin
window.dailyBonus = function dailyBonus() {
  if (isCurrentPlayerBlocked()) return;
  state.coins = (parseInt(state.coins, 10) || 0) + dailyReward;
  addHistory(`Daily Bonus (+${dailyReward} Coins)`, dailyReward);
  updateCoins();
  showToast(`+${dailyReward} Coins - Daily Bonus`);
};

// 1. Center Big Tap Button (+1 Coin, every 10 taps shows AD_SLOT_2 Interstitial Ad)
window.tapCoin = function tapCoin() {
  if (isCurrentPlayerBlocked()) return;
  state.coins += 1;
  state.totalTaps += 1;
  saveState();
  render();

  floatingGainEl.classList.remove("animate");
  void floatingGainEl.offsetWidth;
  floatingGainEl.classList.add("animate");

  if (state.totalTaps % 10 === 0) {
    addHistory("10 Taps Earned", 10);
    saveState();
    openFullScreenAd({
      slotKey: "AD_SLOT_2",
      title: "Interstitial Ad (10 Taps)",
      buttonText: "Close Ad"
    });
  }
};
window.tap = window.tapCoin;
bigTapBtn.addEventListener("click", window.tapCoin);

// Download Task ("App Download करो - 100 Coin") & In-App Proof Upload
function compressSelectedFileToDataUrl(file, onDone) {
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    const img = new Image();
    img.onload = () => {
      const maxSide = 480;
      const scale = Math.min(maxSide / img.width, maxSide / img.height, 1);
      const canvas = document.createElement("canvas");
      canvas.width = Math.max(1, Math.round(img.width * scale));
      canvas.height = Math.max(1, Math.round(img.height * scale));
      const ctx = canvas.getContext("2d");
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      onDone(canvas.toDataURL("image/jpeg", 0.65));
    };
    img.src = String(reader.result || "");
  };
  reader.readAsDataURL(file);
}

function triggerScreenshotPicker(target = "download_task") {
  if (isCurrentPlayerBlocked()) return;
  activeScreenshotTarget = target;
  if (hasCloudBridge() && typeof window.AndroidCloud.pickDownloadScreenshot === "function") {
    window.AndroidCloud.pickDownloadScreenshot();
    return;
  }
  const inputEl = target === "custom_task" ? proofFileInput : downloadScreenshotFileInput;
  if (inputEl) {
    inputEl.value = "";
    inputEl.click();
  }
}

window.triggerProofPicker = function triggerProofPicker() {
  triggerScreenshotPicker("custom_task");
};

function showUploadMsg(text, isError) {
  if (uploadMsgEl) {
    uploadMsgEl.textContent = text;
    uploadMsgEl.classList.remove("hidden");
    uploadMsgEl.classList.toggle("error", Boolean(isError));
  }
  showToast(text);
}

window.openUploadForTask = function openUploadForTask(taskObj) {
  if (isCurrentPlayerBlocked()) return;
  selectedUploadTask = taskObj || getAllDynamicTasks()[0];
  selectedProofDataUrl = "";
  if (proofFileInput) proofFileInput.value = "";
  if (uploadMsgEl) {
    uploadMsgEl.textContent = "";
    uploadMsgEl.classList.add("hidden");
  }
  if (uploadSelectedTaskEl && selectedUploadTask) {
    uploadSelectedTaskEl.textContent = `${selectedUploadTask.title} • ₹${selectedUploadTask.priceRupees} (+${Number(selectedUploadTask.rewardCoins).toLocaleString()} Coins)`;
  }
  if (uploadBoxEl) {
    uploadBoxEl.classList.remove("hidden");
    setTimeout(() => uploadBoxEl.scrollIntoView({ block: "nearest", behavior: "smooth" }), 60);
  }
  renderProofUploadPreview();
  renderTaskList();
};

window.closeUploadBox = function closeUploadBox() {
  if (uploadBoxEl) uploadBoxEl.classList.add("hidden");
  selectedUploadTask = null;
  selectedProofDataUrl = "";
  renderProofUploadPreview();
  renderTaskList();
};

function handleTaskListUploadClick(e) {
  const btn = e.target.closest("button[data-upload-task-id]");
  if (!btn) return;
  const taskId = btn.dataset.uploadTaskId;
  const found = getAllDynamicTasks().find((t) => t.taskId === taskId);
  if (found) {
    window.openUploadForTask(found);
  }
}

window.openUpload = function openUpload(taskId) {
  const found = taskId ? getAllDynamicTasks().find((t) => t.taskId === taskId) : getAllDynamicTasks()[0];
  window.openUploadForTask(found);
};

if (myTasksListEl) {
  myTasksListEl.addEventListener("click", handleTaskListUploadClick);
}
if (shopTasksListEl) {
  shopTasksListEl.addEventListener("click", handleTaskListUploadClick);
}

if (proofFileInput) {
  proofFileInput.addEventListener("click", (e) => {
    if (hasCloudBridge() && typeof window.AndroidCloud.pickDownloadScreenshot === "function") {
      e.preventDefault();
      triggerScreenshotPicker("custom_task");
    }
  });
  proofFileInput.addEventListener("change", () => {
    const file = proofFileInput.files && proofFileInput.files[0];
    if (!file) return;
    compressSelectedFileToDataUrl(file, (dataUrl) => {
      selectedProofDataUrl = dataUrl;
      renderProofUploadPreview();
      showToast("Screenshot select हो गया! अब Upload करो दबाएं");
    });
  });
}

window.submitProof = function submitProof() {
  if (isCurrentPlayerBlocked()) return;
  if (activeProofSubmitPending) return;
  if (!selectedProofDataUrl || !selectedProofDataUrl.startsWith("data:image/")) {
    showUploadMsg("पहले Screenshot चुनो!", true);
    return;
  }

  const task = selectedUploadTask || getAllDynamicTasks()[0] || {
    taskId: "instagram_follow_10",
    title: "Instagram Follow करो",
    priceRupees: 10,
    rewardCoins: 1000
  };

  if (hasCloudBridge() && typeof window.AndroidCloud.submitTaskProof === "function") {
    activeProofSubmitPending = true;
    renderProofUploadPreview();
    window.AndroidCloud.submitTaskProof(
      userData.mobile,
      state.userName || "TapCoin Player",
      task.taskId,
      task.title,
      Number(task.rewardCoins) || 1000,
      selectedProofDataUrl
    );
    return;
  }

  // Local fallback
  const list = loadLocalDownloadTasks();
  list.unshift({
    submissionId: "dl_" + Date.now(),
    ownerUid: state.ownerUid || "",
    playerId: ensurePlayerId(state),
    mobile: state.mobile || (userData && userData.mobile) || "",
    userName: state.userName || "TapCoin Player",
    taskId: task.taskId,
    taskTitle: task.title,
    rewardCoins: Number(task.rewardCoins) || 1000,
    screenshotDataUrl: selectedProofDataUrl,
    status: "PENDING",
    time: new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })
  });
  saveLocalDownloadTasks(list);
  selectedProofDataUrl = "";
  if (proofFileInput) proofFileInput.value = "";
  renderProofUploadPreview();
  render();
  showUploadMsg("✅ Upload हो गया! Admin Check करेगा।", false);
};

function showTaskAdminMsg(text, isError) {
  if (taskAdminMsgEl) {
    taskAdminMsgEl.textContent = text;
    taskAdminMsgEl.classList.remove("hidden");
    taskAdminMsgEl.classList.toggle("error", Boolean(isError));
  }
  showToast(text);
}

window.openAdmin = function openAdmin() {
  if (!isAdminMobileSession()) {
    showToast("Admin Panel सिर्फ Authorized Admin ID के लिए है!");
    return;
  }
  if (taskAdminBoxEl) {
    taskAdminBoxEl.classList.remove("hidden");
    if (taskAdminMsgEl) {
      taskAdminMsgEl.textContent = "";
      taskAdminMsgEl.classList.add("hidden");
    }
    setTimeout(() => {
      taskAdminBoxEl.scrollIntoView({ block: "nearest", behavior: "smooth" });
      if (adminNumInput) adminNumInput.focus();
    }, 60);
  }
};

window.closeTaskAdmin = function closeTaskAdmin() {
  if (taskAdminBoxEl) taskAdminBoxEl.classList.add("hidden");
};

window.addTask = function addTask() {
  if (!isAdminMobileSession()) {
    showTaskAdminMsg("ये सिर्फ Authorized Admin ID के लिए है!", true);
    return;
  }
  if (isCreatingCustomTask) return;
  const pass = String(adminNumInput ? adminNumInput.value : "").trim();
  if (pass !== TASK_ADMIN_PASSWORD) {
    showTaskAdminMsg("गलत Admin Password! सही Password डालो!", true);
    if (adminNumInput) {
      adminNumInput.value = "";
      adminNumInput.focus();
    }
    return;
  }

  const taskType = taskTypeSelect && taskTypeSelect.value === "shop" ? "shop" : "my";
  const name = String(newTaskInput ? newTaskInput.value : "").trim();
  const rawPrice = String(newPriceInput ? newPriceInput.value : "").trim();
  const price = parseInt(rawPrice, 10);
  if (!name || !rawPrice || !Number.isFinite(price) || price <= 0) {
    showTaskAdminMsg("Task और पैसा डालो!", true);
    return;
  }
  if (price > 10000) {
    showTaskAdminMsg("पैसा ₹10,000 से कम डालो!", true);
    return;
  }

  if (hasCloudBridge() && typeof window.AndroidCloud.createCustomTask === "function") {
    isCreatingCustomTask = true;
    if (addTaskBtn) {
      addTaskBtn.disabled = true;
      addTaskBtn.textContent = "Adding...";
    }
    window.AndroidCloud.createCustomTask(getCurrentSessionMobile(), taskType, name, price);
    return;
  }

  // Local fallback
  const localTasks = loadLocalTasksForType(taskType);
  localTasks.unshift({
    taskId: `local_${taskType}_${Date.now()}`,
    taskType,
    title: name,
    priceRupees: price,
    rewardCoins: price * 100,
    isDefault: false
  });
  saveLocalTasksForType(taskType, localTasks);
  if (newTaskInput) newTaskInput.value = "";
  if (newPriceInput) newPriceInput.value = "";
  renderTaskList();
  renderAdminCustomTasks();
  showTaskAdminMsg("✅ Task Add हो गया! सबको दिखेगा।", false);
};

window.__onCloudTasksSync = function onCloudTasksSync(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (res.ok && Array.isArray(res.tasks)) {
      cloudCustomTasks = res.tasks.map((t) => ({
        taskId: String(t.taskId || ""),
        taskType: t.taskType === "shop" ? "shop" : "my",
        title: String(t.title || t.name || "Task"),
        priceRupees: Number(t.priceRupees ?? t.price) || 10,
        rewardCoins: Number(t.rewardCoins) || ((Number(t.priceRupees ?? t.price) || 10) * 100),
        isDefault: false
      }));
      renderTaskList();
      renderAdminCustomTasks();
    }
  } catch (err) {
    // Ignore parse error
  }
};

window.__onCloudCreateTaskResult = function onCloudCreateTaskResult(rawJson) {
  isCreatingCustomTask = false;
  if (addTaskBtn) {
    addTaskBtn.disabled = false;
    addTaskBtn.textContent = "Task Add करो";
  }
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok) {
      showTaskAdminMsg(res.error || "Admin Google Account से Sign-In ज़रूरी है!", true);
      return;
    }
    if (newTaskInput) newTaskInput.value = "";
    if (newPriceInput) newPriceInput.value = "";
    if (hasCloudBridge() && typeof window.AndroidCloud.listCustomTasks === "function") {
      window.AndroidCloud.listCustomTasks();
    }
    showTaskAdminMsg("✅ Task Add हो गया! सबको दिखेगा।", false);
  } catch (err) {
    // Ignore parse error
  }
};

window.__onCloudDeleteTaskResult = function onCloudDeleteTaskResult(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok) {
      showToast(res.error || "Failed to delete task");
      return;
    }
    showToast("Task deleted");
    if (hasCloudBridge() && typeof window.AndroidCloud.listCustomTasks === "function") {
      window.AndroidCloud.listCustomTasks();
    }
  } catch (err) {
    // Ignore parse error
  }
};

if (downloadTaskAppBtn) {
  downloadTaskAppBtn.addEventListener("click", () => {
    if (isCurrentPlayerBlocked()) return;
    try {
      window.open(APP_SHARE_URL, "_blank");
    } catch (err) {
      // Ignore fallback
    }
    downloadTaskAppBtn.textContent = "1. App Downloaded ✓";
    showToast("App खोल दिया है! Download करके Screenshot Upload करें");
  });
}

if (downloadTaskUploadBtn) {
  downloadTaskUploadBtn.addEventListener("click", () => triggerScreenshotPicker("download_task"));
}
if (downloadTaskChangeBtn) {
  downloadTaskChangeBtn.addEventListener("click", () => triggerScreenshotPicker("download_task"));
}

if (downloadScreenshotFileInput) {
  downloadScreenshotFileInput.addEventListener("change", () => {
    const file = downloadScreenshotFileInput.files && downloadScreenshotFileInput.files[0];
    if (!file) return;
    compressSelectedFileToDataUrl(file, (dataUrl) => {
      selectedScreenshotDataUrl = dataUrl;
      renderDownloadTaskUI();
      showToast("Screenshot select हो गया! अब Submit दबाएं");
    });
  });
}

window.__onScreenshotPicked = function onScreenshotPicked(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (res.cancelled) return;
    if (!res.ok || !res.dataUrl) {
      showToast(res.error || "Screenshot read नहीं हो पाया");
      return;
    }
    if (activeScreenshotTarget === "custom_task") {
      selectedProofDataUrl = res.dataUrl;
      renderProofUploadPreview();
      showToast("Screenshot select हो गया! अब Upload करो दबाएं");
    } else {
      selectedScreenshotDataUrl = res.dataUrl;
      renderDownloadTaskUI();
      showToast("Screenshot select हो गया! अब Submit दबाएं");
    }
  } catch (err) {
    // Ignore parse error
  }
};

if (downloadTaskSubmitBtn) {
  downloadTaskSubmitBtn.addEventListener("click", () => {
    if (isCurrentPlayerBlocked()) return;
    if (isSubmittingDownloadTask) return;
    if (!selectedScreenshotDataUrl || !selectedScreenshotDataUrl.startsWith("data:image/")) {
      showToast("पहले Screenshot Upload करें!");
      return;
    }

    if (hasCloudBridge() && typeof window.AndroidCloud.submitDownloadTask === "function") {
      isSubmittingDownloadTask = true;
      renderDownloadTaskUI();
      window.AndroidCloud.submitDownloadTask(
        userData.mobile,
        state.userName || "TapCoin Player",
        selectedScreenshotDataUrl
      );
      return;
    }

    // Local browser fallback
    const list = loadLocalDownloadTasks();
    list.unshift({
      submissionId: "dl_" + Date.now(),
      ownerUid: state.ownerUid || "",
      playerId: ensurePlayerId(state),
      mobile: state.mobile || (userData && userData.mobile) || "",
      userName: state.userName || "TapCoin Player",
      taskId: "app_download_100",
      taskTitle: "App Download करो - 100 Coin",
      rewardCoins: 100,
      screenshotDataUrl: selectedScreenshotDataUrl,
      status: "PENDING",
      time: new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })
    });
    saveLocalDownloadTasks(list);
    selectedScreenshotDataUrl = "";
    render();
    showToast("Screenshot Upload हो गया! Admin Approval का इंतज़ार करें ✅");
  });
}

window.__onCloudDownloadTaskSubmit = function onCloudDownloadTaskSubmit(rawJson) {
  const wasProofSubmit = activeProofSubmitPending;
  isSubmittingDownloadTask = false;
  activeProofSubmitPending = false;
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok) {
      renderDownloadTaskUI();
      renderProofUploadPreview();
      if (wasProofSubmit) {
        showUploadMsg(res.error || "Upload failed", true);
      } else {
        showToast(res.error || "Screenshot submit failed");
      }
      return;
    }
    if (wasProofSubmit) {
      selectedProofDataUrl = "";
      if (proofFileInput) proofFileInput.value = "";
      renderProofUploadPreview();
      showUploadMsg("✅ Upload हो गया! Admin Check करेगा।", false);
    } else {
      selectedScreenshotDataUrl = "";
      showToast("Screenshot Upload हो गया! Admin Approve करते ही +100 Coins मिलेंगे ✅");
    }
    if (res.submission) {
      playerDownloadSubmissions = [res.submission, ...playerDownloadSubmissions];
    }
    if (userData && userData.mobile && hasCloudBridge() && typeof window.AndroidCloud.listPlayerDownloadTasks === "function") {
      window.AndroidCloud.listPlayerDownloadTasks(userData.mobile);
    }
    render();
  } catch (err) {
    renderDownloadTaskUI();
    renderProofUploadPreview();
  }
};

window.__onCloudPlayerDownloadTasks = function onCloudPlayerDownloadTasks(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (res.ok && Array.isArray(res.submissions)) {
      playerDownloadSubmissions = res.submissions;
      renderTaskList();
      renderDownloadTaskUI();
    }
  } catch (err) {
    // Ignore parse error
  }
};

// 2. Task Page: Watch Ad +10 Coin (AD_SLOT_3)
watchRewardedBtn.addEventListener("click", () => {
  if (isCurrentPlayerBlocked()) return;
  openFullScreenAd({
    slotKey: "AD_SLOT_3",
    title: `Rewarded Ad (+${dailyReward} Coins)`,
    buttonText: `Claim +${dailyReward} Coins`,
    rewardCoins: dailyReward,
    rewardTitle: "Watched Rewarded Ad (AD_SLOT_3)"
  });
});

// Task Page: Daily Check-in (+10 Coins)
dailyCheckinBtn.addEventListener("click", () => {
  if (isCurrentPlayerBlocked()) return;
  const today = todayKey();
  if (state.lastCheckinDay === today) return;
  state.lastCheckinDay = today;
  state.coins += checkInReward;
  addHistory("Daily Check-in Bonus", checkInReward);
  saveState();
  render();
  showToast(`+${checkInReward} Coins claimed!`);
});

// Task Page: Share App +10 Coin (WhatsApp / Telegram, 1 time per day)
window.shareApp = function shareApp() {
  if (isCurrentPlayerBlocked()) return;
  shareModal.classList.remove("hidden");
};
shareAppBtn.addEventListener("click", window.shareApp);

shareModalCloseX.addEventListener("click", () => {
  shareModal.classList.add("hidden");
});

function performShareAndReward(platform) {
  shareModal.classList.add("hidden");

  try {
    if (platform === "whatsapp") {
      if (window.AndroidShare && typeof window.AndroidShare.shareWhatsApp === "function") {
        window.AndroidShare.shareWhatsApp(APP_SHARE_MESSAGE);
      } else {
        window.open("https://wa.me/?text=" + encodeURIComponent(APP_SHARE_MESSAGE), "_blank");
      }
    } else if (platform === "telegram") {
      if (window.AndroidShare && typeof window.AndroidShare.shareTelegram === "function") {
        window.AndroidShare.shareTelegram(APP_SHARE_MESSAGE);
      } else {
        window.open(
          "https://t.me/share/url?url=" + encodeURIComponent(APP_SHARE_URL) +
          "&text=" + encodeURIComponent("TapCoin App Download करो, Tap करके पैसे कमाओ! 💰 Install करके Login करो"),
          "_blank"
        );
      }
    } else {
      if (window.AndroidShare && typeof window.AndroidShare.shareGeneric === "function") {
        window.AndroidShare.shareGeneric(APP_SHARE_MESSAGE);
      } else if (navigator.share) {
        navigator.share({ title: "TapCoin", text: APP_SHARE_MESSAGE, url: APP_SHARE_URL }).catch(() => {});
      } else if (navigator.clipboard) {
        navigator.clipboard.writeText(APP_SHARE_MESSAGE).catch(() => {});
      }
    }
  } catch (err) {
    // Fallback ignored
  }

  const today = todayKey();
  if (state.lastShareDay !== today) {
    state.lastShareDay = today;
    state.coins = (parseInt(state.coins, 10) || 0) + shareReward;
    addHistory(`Share App Bonus (+${shareReward} Coins)`, shareReward);
    updateCoins();
    showToast(`+${shareReward} Coins - Share के लिए`);
  } else {
    showToast(`Link shared! Today's +${shareReward} Coin already claimed.`);
  }
}

shareWhatsappBtn.addEventListener("click", () => performShareAndReward("whatsapp"));
shareTelegramBtn.addEventListener("click", () => performShareAndReward("telegram"));
shareOtherBtn.addEventListener("click", () => performShareAndReward("other"));

function showApkActionMsg(text, isError) {
  if (apkActionMsgEl) {
    apkActionMsgEl.textContent = text;
    apkActionMsgEl.classList.remove("hidden");
    apkActionMsgEl.classList.toggle("error", Boolean(isError));
  }
  showToast(text);
}

window.__onApkActionResult = function onApkActionResult(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (res.cancelled) return;
    if (res.ok) {
      const msg = res.action === "save"
        ? "✅ TapCoin-v1.0.apk मोबाइल में सेव हो गई!"
        : "✅ TapCoin.apk शेयर खुल गया! WhatsApp या Drive चुनें।";
      showApkActionMsg(msg, false);
    } else {
      showApkActionMsg(res.error || "APK प्रक्रिया पूरी नहीं हो पाई।", true);
    }
  } catch (err) {
    // Ignore parse error
  }
};

window.saveApkToPhone = function saveApkToPhone() {
  if (window.AndroidShare && typeof window.AndroidShare.saveApkToPhone === "function") {
    window.AndroidShare.saveApkToPhone();
    return;
  }
  showApkActionMsg(
    "मोबाइल APK फाइल बनाने के लिए AI Studio में Settings -> Generate/Download APK खोलें।",
    false
  );
};

window.shareApkFile = function shareApkFile(preferWhatsApp) {
  if (window.AndroidShare && typeof window.AndroidShare.shareApkFile === "function") {
    window.AndroidShare.shareApkFile(Boolean(preferWhatsApp));
    return;
  }
  showApkActionMsg(
    "APK शेयर करने के लिए पहले AI Studio Settings से .apk डाउनलोड करें या App Preview खोलें।",
    false
  );
};

// Task Page: 25 Taps Milestone (+25 Coins)
milestoneClaimBtn.addEventListener("click", () => {
  if (isCurrentPlayerBlocked()) return;
  if (state.milestoneClaimed || state.totalTaps < 25) return;
  state.milestoneClaimed = true;
  state.coins += 25;
  addHistory("25 Taps Milestone", 25);
  saveState();
  render();
  showToast("+25 Milestone Coins!");
});

// ============================================================
// Withdraw (Only UPI)
// ============================================================
function showWithdrawMsg(text, isError) {
  if (withdrawMsgEl) {
    withdrawMsgEl.textContent = text;
    withdrawMsgEl.classList.remove("hidden");
    withdrawMsgEl.classList.toggle("error", Boolean(isError));
  }
  showToast(text);
}

window.withdrawUPI = function withdrawUPI() {
  if (isCurrentPlayerBlocked()) return;
  const rawAmt = withdrawAmountInput ? withdrawAmountInput.value.trim() : "";
  const amt = parseFloat(rawAmt);
  const upi = withdrawUpiInput ? withdrawUpiInput.value.trim() : "";

  if (!rawAmt || !Number.isFinite(amt) || amt < 50) {
    showWithdrawMsg("कम से कम ₹50 होगा!", true);
    if (withdrawAmountInput) withdrawAmountInput.focus();
    return;
  }
  if (!upi) {
    showWithdrawMsg("UPI ID डालो!", true);
    if (withdrawUpiInput) withdrawUpiInput.focus();
    return;
  }
  if (!upi.includes("@") || upi.length < 5) {
    showWithdrawMsg("सही UPI ID डालो (Ex - piyush@paytm)", true);
    if (withdrawUpiInput) withdrawUpiInput.focus();
    return;
  }

  const requiredCoins = Math.round(amt * 100); // 100 Coins = ₹1 (₹50 = 5000 Coins)
  const currentCoins = Number(state.coins) || 0;
  if (currentCoins < requiredCoins) {
    showWithdrawMsg(
      `Balance कम है! ₹${amt} के लिए ${requiredCoins.toLocaleString()} Coins चाहिए (अभी ${formatPaiseToRupees(currentCoins)} है)`,
      true
    );
    return;
  }

  state.coins = currentCoins - requiredCoins;
  const reqId = Date.now();
  const timeStr = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });

  if (!Array.isArray(state.withdrawRequests)) {
    state.withdrawRequests = [];
  }
  state.withdrawRequests.unshift({
    id: reqId,
    ownerUid: state.ownerUid || "",
    playerId: ensurePlayerId(state),
    mobile: state.mobile || (userData && userData.mobile) || "",
    userName: state.userName || "TapCoin Player",
    upi,
    amountCoins: requiredCoins,
    amountPaise: requiredCoins,
    status: "PENDING",
    time: timeStr
  });
  if (state.withdrawRequests.length > 50) {
    state.withdrawRequests = state.withdrawRequests.slice(0, 50);
  }

  addHistory(`UPI Withdraw (₹${amt} • ${upi})`, -requiredCoins);
  if (withdrawAmountInput) withdrawAmountInput.value = "";
  if (withdrawUpiInput) withdrawUpiInput.value = "";

  saveState();
  render();
  showWithdrawMsg(`✅ ₹${amt} तेरी UPI ${upi} पे भेज दिया! 24 घंटे में आ जाएगा।`, false);
};

// ============================================================
// Admin Panel Approve / Reject Requests
// ============================================================
window.__onCloudApproveRejectResult = function onCloudApproveRejectResult(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok) {
      showToast(res.error || "Action failed");
      return;
    }

    if (res.action === "approve") {
      showToast("Request Approved ✅");
    } else if (res.action === "reject") {
      showToast("Rejected! Coins वापस User को मिल गए ✅");
    }

    if (hasCloudBridge() && typeof window.AndroidCloud.listAdminPlayers === "function") {
      window.AndroidCloud.listAdminPlayers();
    }
    if (userData && userData.mobile && hasCloudBridge()) {
      pendingSilentRefreshMobile = userData.mobile;
      window.AndroidCloud.checkMobileAccount(userData.mobile);
    }
  } catch (err) {
    // Ignore parse error
  }
};

// Admin Panel Approve / Reject
adminPendingListEl.addEventListener("click", (e) => {
  const btn = e.target.closest("button[data-action]");
  if (!btn) return;

  const action = btn.dataset.action;
  const reqId = Number(btn.dataset.id);
  const targetPlayerId = btn.dataset.playerId || ensurePlayerId(state);
  const targetOwnerUid = btn.dataset.ownerUid || state.ownerUid || "";

  if (hasCloudBridge()) {
    if (action === "approve" && typeof window.AndroidCloud.approveWithdrawRequest === "function") {
      window.AndroidCloud.approveWithdrawRequest(targetOwnerUid, targetPlayerId, reqId);
    } else if (action === "reject" && typeof window.AndroidCloud.rejectWithdrawRequest === "function") {
      window.AndroidCloud.rejectWithdrawRequest(targetOwnerUid, targetPlayerId, reqId);
    }
    return;
  }

  // Local fallback if tested outside Android WebView
  const req = state.withdrawRequests.find((r) => r.id === reqId);
  if (!req || req.status !== "PENDING") return;

  if (action === "approve") {
    req.status = "APPROVED";
    addHistory(`Admin Approved (${Number(req.amountCoins) || 0} Coins)`, 0);
    showToast("Request Approved ✅");
  } else if (action === "reject") {
    req.status = "REJECTED";
    const coinsBack = Number(req.amountCoins) || 0;
    state.coins += coinsBack;
    addHistory(`Refund (${req.upi} Rejected)`, coinsBack);
    showToast("Rejected! Coins वापस User को मिल गए ✅");
  }

  saveState();
  render();
  window.renderAdmin();
});

// Profile & Home Name Sync
if (nameInputEl) {
  nameInputEl.addEventListener("change", () => {
    const typed = nameInputEl.value.trim() || "Player";
    state.userName = typed.slice(0, 40);
    saveState();
    render();
    window.renderAdmin();
    showToast("Name updated!");
  });
}

saveProfileBtn.addEventListener("click", () => {
  const nextName = profileNameInput.value.trim();
  if (nextName.length < 2) {
    showToast("Name must be at least 2 letters");
    return;
  }
  state.userName = nextName.slice(0, 40);
  saveState();
  render();
  window.renderAdmin();
  showToast("Profile updated!");
});

// ============================================================
// Admin Panel - Pappu (Password Gate: Piyush00@)
// ============================================================
function closeAdminPwModal() {
  if (adminPwModal) adminPwModal.classList.add("hidden");
  if (adminPwInput) adminPwInput.value = "";
}

function submitAdminPassword() {
  if (!isAdminMobileSession()) {
    closeAdminPwModal();
    showToast("Admin Panel सिर्फ Authorized Admin ID के लिए है!");
    return;
  }
  const pass = adminPwInput ? adminPwInput.value : "";
  if (pass !== TASK_ADMIN_PASSWORD) {
    showToast("गलत Password!");
    if (adminPwInput) {
      adminPwInput.value = "";
      adminPwInput.focus();
    }
    return;
  }
  closeAdminPwModal();
  switchPage("admin");
  if (hasCloudBridge()) {
    if (typeof window.AndroidCloud.listAdminPlayers === "function") {
      window.AndroidCloud.listAdminPlayers();
    }
    if (typeof window.AndroidCloud.listAdminDownloadTasks === "function") {
      window.AndroidCloud.listAdminDownloadTasks();
    }
    if (typeof window.AndroidCloud.listCustomTasks === "function") {
      window.AndroidCloud.listCustomTasks();
    }
  }
  window.renderAdmin();
}

window.showAdmin = function showAdmin() {
  if (!isAdminMobileSession()) {
    showToast("Admin Panel सिर्फ Authorized Admin ID के लिए है!");
    return;
  }
  const activePage = document.querySelector(".page.active");
  if (activePage && activePage.id && activePage.id !== "page-admin") {
    adminReturnPage = activePage.id.replace("page-", "") || "home";
  }
  if (adminPwModal) {
    if (adminPwInput) adminPwInput.value = "";
    adminPwModal.classList.remove("hidden");
    setTimeout(() => {
      if (adminPwInput) adminPwInput.focus();
    }, 80);
  }
};

window.hideAdmin = function hideAdmin() {
  switchPage(adminReturnPage || "home");
};

if (adminPwCloseX) adminPwCloseX.addEventListener("click", closeAdminPwModal);
if (adminPwCancelBtn) adminPwCancelBtn.addEventListener("click", closeAdminPwModal);
if (adminPwSubmitBtn) adminPwSubmitBtn.addEventListener("click", submitAdminPassword);
if (adminPwInput) {
  adminPwInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      e.preventDefault();
      submitAdminPassword();
    }
  });
}

window.__onCloudAdminPlayers = function onCloudAdminPlayers(rawJson) {
  try {
    const parsed = JSON.parse(rawJson);
    if (parsed.ok && Array.isArray(parsed.players)) {
      const nextMap = {};
      parsed.players.forEach((acc) => {
        const pid = acc.playerId || makePlayerIdFromMobile(acc.mobile);
        if (!pid) return;
        nextMap[pid] = {
          ownerUid: acc.ownerUid || "",
          name: acc.userName || "Player",
          mobile: acc.mobile || "",
          coins: Number(acc.coins) || 0,
          blocked: Boolean(acc.blocked),
          withdrawRequests: Array.isArray(acc.withdrawRequests) ? acc.withdrawRequests : []
        };
      });
      cloudAdminPlayersMap = nextMap;
      window.renderAdmin();
      render();
    }
  } catch (err) {
    // Ignore parse error
  }
};

window.__onCloudAdminActionResult = function onCloudAdminActionResult(rawJson) {
  try {
    const parsed = JSON.parse(rawJson);
    if (!parsed.ok) {
      showToast(parsed.error || "Admin cloud action requires verified admin Google account");
      if (hasCloudBridge() && typeof window.AndroidCloud.listAdminPlayers === "function") {
        window.AndroidCloud.listAdminPlayers();
      }
    }
  } catch (err) {
    // Ignore
  }
};

window.__onCloudAdminDownloadTasks = function onCloudAdminDownloadTasks(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (res.ok && Array.isArray(res.submissions)) {
      adminDownloadSubmissions = res.submissions;
      renderAdminDownloadTasks();
      render();
    }
  } catch (err) {
    // Ignore parse error
  }
};

window.__onCloudDownloadTaskAction = function onCloudDownloadTaskAction(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok) {
      showToast(res.error || "Download task action failed");
      return;
    }
    if (res.action === "approve") {
      showToast("Approved! Coins User Account में जुड़ गए ✅");
    } else {
      showToast("Task Proof Rejected");
    }
    if (hasCloudBridge()) {
      if (typeof window.AndroidCloud.listAdminDownloadTasks === "function") {
        window.AndroidCloud.listAdminDownloadTasks();
      }
      if (typeof window.AndroidCloud.listAdminPlayers === "function") {
        window.AndroidCloud.listAdminPlayers();
      }
      if (userData && userData.mobile && typeof window.AndroidCloud.listPlayerDownloadTasks === "function") {
        window.AndroidCloud.listPlayerDownloadTasks(userData.mobile);
      }
    }
  } catch (err) {
    // Ignore parse error
  }
};

function renderAdminDownloadTasks() {
  const pending = collectPendingDownloadTasks();
  if (adminDownloadPendingBadgeEl) {
    adminDownloadPendingBadgeEl.textContent = `${pending.length} Pending`;
  }
  if (!adminDownloadTasksListEl) return;

  if (pending.length === 0) {
    adminDownloadTasksListEl.innerHTML = `<p class="history-empty">No pending task proof screenshots.</p>`;
    return;
  }

  adminDownloadTasksListEl.innerHTML = pending
    .map((sub) => {
      const safeShot = escapeHtml(sub.screenshotDataUrl || "");
      const rewardCoins = Number(sub.rewardCoins) || 100;
      return `
        <div class="admin-req-card" data-submission-id="${escapeHtml(sub.submissionId)}">
          <div class="admin-req-top">
            <strong>${escapeHtml(sub.userName || "Player")} (${escapeHtml(sub.playerId || "")})</strong>
            <span class="admin-req-amount">+${rewardCoins.toLocaleString()} Coins</span>
          </div>
          <div class="admin-req-meta">${escapeHtml(sub.taskTitle || "App Download करो - 100 Coin")} &bull; Mobile: ${escapeHtml(sub.mobile || "")} &bull; ${escapeHtml(sub.time || "")}</div>
          ${safeShot ? `<img src="${safeShot}" class="admin-task-thumb" data-view-screenshot="${safeShot}" alt="Player Screenshot Proof" />` : ""}
          <div class="admin-req-actions">
            <button
              type="button"
              class="approve-btn"
              data-dl-action="approve"
              data-submission-id="${escapeHtml(sub.submissionId)}"
              data-player-id="${escapeHtml(sub.playerId || "")}"
              data-owner-uid="${escapeHtml(sub.ownerUid || "")}"
            >
              Approve (+${rewardCoins.toLocaleString()} Coins)
            </button>
            <button
              type="button"
              class="reject-btn"
              data-dl-action="reject"
              data-submission-id="${escapeHtml(sub.submissionId)}"
              data-player-id="${escapeHtml(sub.playerId || "")}"
              data-owner-uid="${escapeHtml(sub.ownerUid || "")}"
            >
              Reject
            </button>
          </div>
        </div>
      `;
    })
    .join("");
}

function renderAdminCustomTasks() {
  if (!adminCustomTasksListEl) return;
  const customList = hasCloudBridge()
    ? cloudCustomTasks
    : [
        ...loadLocalTasksForType("my").filter((t) => !t.isDefault),
        ...loadLocalTasksForType("shop").filter((t) => !t.isDefault)
      ];
  if (adminCustomTasksBadgeEl) {
    adminCustomTasksBadgeEl.textContent = `${customList.length} Custom`;
  }
  if (customList.length === 0) {
    adminCustomTasksListEl.innerHTML = `<p class="history-empty">No custom tasks added yet.</p>`;
    return;
  }
  adminCustomTasksListEl.innerHTML = customList
    .map((t) => {
      const typeLabel = t.taskType === "shop" ? "3. दुकान वाला Task" : "2. मेरा Task";
      return `
      <div class="admin-req-card">
        <div class="admin-req-top">
          <strong>${escapeHtml(t.title)}</strong>
          <span class="admin-req-amount">&#8377;${escapeHtml(String(t.priceRupees))} (+${Number(t.rewardCoins).toLocaleString()} Coins)</span>
        </div>
        <div class="admin-req-meta">${escapeHtml(typeLabel)}</div>
        <button
          type="button"
          class="reject-btn"
          data-delete-custom-task="${escapeHtml(t.taskId)}"
          data-delete-custom-type="${escapeHtml(t.taskType || "my")}"
        >
          Remove Task
        </button>
      </div>
    `;
    })
    .join("");
}

if (adminCustomTasksListEl) {
  adminCustomTasksListEl.addEventListener("click", (e) => {
    const btn = e.target.closest("button[data-delete-custom-task]");
    if (!btn) return;
    const taskId = btn.dataset.deleteCustomTask;
    const taskType = btn.dataset.deleteCustomType === "shop" ? "shop" : "my";
    if (!taskId) return;
    if (hasCloudBridge() && typeof window.AndroidCloud.deleteCustomTask === "function") {
      window.AndroidCloud.deleteCustomTask(taskId);
      return;
    }
    const next = loadLocalTasksForType(taskType).filter((t) => t.taskId !== taskId);
    saveLocalTasksForType(taskType, next);
    renderTaskList();
    renderAdminCustomTasks();
    showToast("Task removed");
  });
}

if (adminDownloadTasksListEl) {
  adminDownloadTasksListEl.addEventListener("click", (e) => {
    const thumb = e.target.closest("img[data-view-screenshot]");
    if (thumb && screenshotViewerModal && screenshotViewerImg) {
      screenshotViewerImg.src = thumb.dataset.viewScreenshot;
      screenshotViewerModal.classList.remove("hidden");
      return;
    }

    const btn = e.target.closest("button[data-dl-action]");
    if (!btn) return;
    const action = btn.dataset.dlAction;
    const submissionId = btn.dataset.submissionId || "";
    const targetPlayerId = btn.dataset.playerId || ensurePlayerId(state);
    const targetOwnerUid = btn.dataset.ownerUid || state.ownerUid || "";

    if (hasCloudBridge()) {
      if (action === "approve" && typeof window.AndroidCloud.approveDownloadTask === "function") {
        window.AndroidCloud.approveDownloadTask(targetOwnerUid, targetPlayerId, submissionId);
      } else if (action === "reject" && typeof window.AndroidCloud.rejectDownloadTask === "function") {
        window.AndroidCloud.rejectDownloadTask(targetOwnerUid, targetPlayerId, submissionId);
      }
      return;
    }

    // Browser fallback
    const list = loadLocalDownloadTasks();
    const idx = list.findIndex((item) => item.submissionId === submissionId);
    if (idx === -1 || list[idx].status !== "PENDING") return;
    const rewardCoins = Number(list[idx].rewardCoins) || 100;
    const taskTitle = list[idx].taskTitle || "App Download Task";
    if (action === "approve") {
      list[idx].status = "APPROVED";
      if (targetPlayerId === ensurePlayerId(state)) {
        state.coins += rewardCoins;
        addHistory(`${taskTitle} Approved (+${rewardCoins} Coins)`, rewardCoins);
      }
      showToast(`Approved! +${rewardCoins} Coins User Account में जुड़ गए ✅`);
    } else {
      list[idx].status = "REJECTED";
      addHistory(`${taskTitle} Rejected`, 0);
      showToast("Task Proof Rejected");
    }
    saveLocalDownloadTasks(list);
    saveState();
    render();
    window.renderAdmin();
  });
}

function closeScreenshotViewerModal() {
  if (screenshotViewerModal) screenshotViewerModal.classList.add("hidden");
  if (screenshotViewerImg) screenshotViewerImg.removeAttribute("src");
}
if (screenshotViewerCloseX) screenshotViewerCloseX.addEventListener("click", closeScreenshotViewerModal);
if (screenshotViewerCloseBtn) screenshotViewerCloseBtn.addEventListener("click", closeScreenshotViewerModal);

window.renderAdmin = function renderAdmin() {
  renderAdminDownloadTasks();
  renderAdminCustomTasks();
  // Pending Withdraw Requests across ALL players
  const pendingRequests = collectAllPendingRequests();
  if (adminPendingBadgeEl) {
    adminPendingBadgeEl.textContent = `${pendingRequests.length} Pending`;
  }
  if (adminPendingListEl) {
    if (pendingRequests.length === 0) {
      adminPendingListEl.innerHTML = `<p class="history-empty">No pending requests.</p>`;
    } else {
      adminPendingListEl.innerHTML = pendingRequests
        .map((req) => {
          const amountDisplay = `${formatPaiseToRupees(req.amountPaise)} (${req.amountCoins} Coins)`;
          return `
            <div class="admin-req-card" data-request-id="${req.id}">
              <div class="admin-req-top">
                <strong>${escapeHtml(req.userName)} (${escapeHtml(req.playerId)})</strong>
                <span class="admin-req-amount">${escapeHtml(amountDisplay)}</span>
              </div>
              <div class="admin-req-meta">UPI: ${escapeHtml(req.upi)} &bull; Mobile: ${escapeHtml(req.mobile)} &bull; ${escapeHtml(req.time)}</div>
              <div class="admin-req-actions">
                <button
                  type="button"
                  class="approve-btn"
                  data-action="approve"
                  data-id="${req.id}"
                  data-player-id="${escapeHtml(req.playerId)}"
                  data-owner-uid="${escapeHtml(req.ownerUid)}"
                >
                  Approve
                </button>
                <button
                  type="button"
                  class="reject-btn"
                  data-action="reject"
                  data-id="${req.id}"
                  data-player-id="${escapeHtml(req.playerId)}"
                  data-owner-uid="${escapeHtml(req.ownerUid)}"
                >
                  Reject
                </button>
              </div>
            </div>
          `;
        })
        .join("");
    }
  }

  if (!adminUserListEl) return;
  const users = loadUsersMap();
  const query = (adminSearchInput ? adminSearchInput.value : "").trim().toLowerCase();

  let totalCoins = 0;
  let count = 0;
  const rows = [];

  Object.keys(users).forEach((id) => {
    const u = users[id];
    if (!u) return;
    const playerCoins = Number(u.coins) || 0;
    const playerName = String(u.name || "Player");
    const playerMobile = String(u.mobile || id.replace(/^TC/, ""));
    totalCoins += playerCoins;
    count += 1;

    if (
      query &&
      !playerName.toLowerCase().includes(query) &&
      !id.toLowerCase().includes(query) &&
      !playerMobile.toLowerCase().includes(query)
    ) {
      return;
    }

    const safeId = escapeHtml(id);
    const blockedBadge = u.blocked ? `<span class="blocked-tag">BLOCKED</span>` : "";
    const blockLabel = u.blocked ? "Unblock" : "Block";

    rows.push(`
      <tr>
        <td>${escapeHtml(playerName)}${blockedBadge}</td>
        <td><strong>${safeId}</strong></td>
        <td>${escapeHtml(playerMobile)}</td>
        <td>${playerCoins}</td>
        <td>
          <button type="button" class="table-action-btn table-block-btn" data-admin-action="block" data-player-id="${safeId}">
            ${blockLabel}
          </button>
        </td>
        <td>
          <button type="button" class="table-action-btn table-delete-btn" data-admin-action="delete" data-player-id="${safeId}">
            Delete
          </button>
        </td>
      </tr>
    `);
  });

  if (adminTotalUsersEl) adminTotalUsersEl.textContent = String(count);
  if (adminTotalCoinsEl) adminTotalCoinsEl.textContent = String(totalCoins);
  adminUserListEl.innerHTML = rows.length > 0
    ? rows.join("")
    : `<tr><td colspan="6" style="text-align:center;color:#94a3b8;padding:14px;">No players found.</td></tr>`;
};

window.blockUser = function blockUser(id) {
  const users = loadUsersMap();
  const target = users[id];
  if (!target) return;

  target.blocked = !target.blocked;
  if (hasCloudBridge()) {
    cloudAdminPlayersMap[id] = target;
    if (typeof window.AndroidCloud.setPlayerBlocked === "function") {
      window.AndroidCloud.setPlayerBlocked(target.ownerUid || "", id, target.blocked);
    }
  } else {
    saveUsersMap(users);
  }

  if (state.playerId === id) {
    state.blocked = target.blocked;
  }

  render();
  window.renderAdmin();
  showToast(id + (target.blocked ? " Block हो गया" : " Unblock हो गया"));
};
window.toggleBlock = function toggleBlock(id) {
  window.blockUser(id);
};

function closeDeleteConfirmModal() {
  pendingDeleteId = null;
  if (deleteConfirmModal) deleteConfirmModal.classList.add("hidden");
}

window.deleteUser = function deleteUser(id) {
  const users = loadUsersMap();
  if (!users[id]) return;
  pendingDeleteId = id;
  if (deleteConfirmMsgEl) {
    deleteConfirmMsgEl.textContent = `क्या ${id} को Delete करना है?`;
  }
  if (deleteConfirmModal) {
    deleteConfirmModal.classList.remove("hidden");
  }
};
window.delUser = window.deleteUser;

function confirmDeleteSelectedPlayer() {
  const id = pendingDeleteId;
  closeDeleteConfirmModal();
  if (!id) return;

  const users = loadUsersMap();
  const target = users[id];
  if (!target) return;

  if (hasCloudBridge()) {
    delete cloudAdminPlayersMap[id];
    if (typeof window.AndroidCloud.deletePlayer === "function") {
      window.AndroidCloud.deletePlayer(target.ownerUid || "", id);
    }
  } else {
    if (target.mobile) {
      localStorage.removeItem("user_" + target.mobile);
    }
    delete users[id];
    saveUsersMap(users);
  }

  if (state.playerId === id) {
    if (hasCloudBridge() && typeof window.AndroidCloud.stopPlayerListener === "function") {
      window.AndroidCloud.stopPlayerListener();
    }
    localStorage.removeItem(USER_STORAGE_KEY);
    localStorage.removeItem(PLAYER_ID_KEY);
    userData = null;
    state = { ...defaultState };
    updateAuthGateUI();
    render();
    showToast(`${id} Delete हो गया!`);
    return;
  }

  window.renderAdmin();
  showToast(`${id} Delete हो गया!`);
}

if (deleteConfirmCloseX) deleteConfirmCloseX.addEventListener("click", closeDeleteConfirmModal);
if (deleteCancelBtn) deleteCancelBtn.addEventListener("click", closeDeleteConfirmModal);
if (deleteConfirmBtn) deleteConfirmBtn.addEventListener("click", confirmDeleteSelectedPlayer);

if (adminUserListEl) {
  adminUserListEl.addEventListener("click", (e) => {
    const btn = e.target.closest("button[data-admin-action]");
    if (!btn) return;
    const action = btn.dataset.adminAction;
    const pid = btn.dataset.playerId;
    if (!pid) return;
    if (action === "block") {
      window.blockUser(pid);
    } else if (action === "delete") {
      window.deleteUser(pid);
    }
  });
}

// ============================================================
// TapCoin Mobile = ID (TC + Mobile) Firebase Cloud Login & OTP
// ============================================================
if (mobileInput) {
  mobileInput.addEventListener("input", () => {
    mobileInput.value = mobileInput.value.replace(/\D/g, "").slice(0, 10);
  });
  mobileInput.addEventListener("focus", () => {
    setTimeout(() => mobileInput.scrollIntoView({ block: "center", behavior: "smooth" }), 180);
  });
}

if (otpInput) {
  otpInput.addEventListener("input", () => {
    otpInput.value = otpInput.value.replace(/\D/g, "").slice(0, 6);
  });
  otpInput.addEventListener("focus", () => {
    setTimeout(() => {
      const verifyBtn = document.getElementById("verify-otp-btn");
      if (verifyBtn) verifyBtn.scrollIntoView({ block: "center", behavior: "smooth" });
    }, 180);
  });
}

function finalizeMobileLogin(mobile, existsInCloud, accountObj) {
  const userId = makePlayerIdFromMobile(mobile);
  userData = { mobile, playerId: userId, lastLoginAt: Date.now() };
  if (accountObj) {
    state = applyCloudAccountToState(accountObj, mobile);
  } else {
    state = createStateFromMobile(mobile);
  }
  state.playerId = userId;
  state.mobile = mobile;

  localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(userData));
  localStorage.setItem(PLAYER_ID_KEY, userId);
  localStorage.removeItem("temp_otp");
  localStorage.removeItem("temp_mobile");
  pendingCloudLogin = null;
  pendingVerifyMobile = null;

  if (otpInput) otpInput.value = "";
  if (otpDemoNoticeEl) otpDemoNoticeEl.classList.add("hidden");
  if (loginMsgEl) loginMsgEl.textContent = "";

  if (hasCloudBridge() && typeof window.AndroidCloud.startPlayerListener === "function") {
    window.AndroidCloud.startPlayerListener(mobile);
  }
  if (hasCloudBridge() && typeof window.AndroidCloud.startTasksListener === "function") {
    window.AndroidCloud.startTasksListener();
  }
  if (hasCloudBridge() && typeof window.AndroidCloud.listPlayerDownloadTasks === "function") {
    window.AndroidCloud.listPlayerDownloadTasks(mobile);
  }

  updateAuthGateUI();
  switchPage("home");
  render();

  if (existsInCloud) {
    showToast(`Welcome Back! ${userId} का पुराना Data Firebase से मिल गया`);
  } else {
    showToast(`नई ID ${userId} Firebase में बन गई!`);
  }

  openFullScreenAd({
    slotKey: "AD_SLOT_4",
    title: "App Open Ad",
    buttonText: "Continue to App"
  });
}

window.__onCloudAccountSync = function onCloudAccountSync(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok || !res.account || !userData || res.mobile !== userData.mobile) return;
    const prevCoins = Number(state.coins) || 0;
    const synced = applyCloudAccountToState(res.account, userData.mobile);
    state = synced;
    render();
    if (synced.coins > prevCoins && hasCloudBridge() && typeof window.AndroidCloud.listPlayerDownloadTasks === "function") {
      window.AndroidCloud.listPlayerDownloadTasks(userData.mobile);
    }
  } catch (err) {
    // Ignore parse errors
  }
};

window.__onCloudLoginResult = function onCloudLoginResult(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    const mobile = res.mobile || "";
    const userId = makePlayerIdFromMobile(mobile);

    if (!res.ok) {
      if (pendingSilentRefreshMobile === mobile) {
        pendingSilentRefreshMobile = null;
        return;
      }
      if (otpDemoNoticeEl) {
        otpDemoNoticeEl.textContent = "Firebase Error: " + (res.error || "Check connection & try again");
        otpDemoNoticeEl.classList.remove("hidden");
      }
      if (loginMsgEl) loginMsgEl.textContent = res.error || "Firebase check failed";
      showToast(res.error || "Firebase check failed");
      pendingVerifyMobile = null;
      return;
    }

    // Silent refresh for an already logged-in session
    if (pendingSilentRefreshMobile === mobile && userData && userData.mobile === mobile) {
      pendingSilentRefreshMobile = null;
      if (res.account) {
        state = applyCloudAccountToState(res.account, mobile);
        updateAuthGateUI();
        render();
      }
      return;
    }

    pendingCloudLogin = {
      mobile,
      userId,
      existsInCloud: Boolean(res.existsInCloud),
      account: res.account || null
    };

    const otp = "1234";
    localStorage.setItem("temp_otp", otp);
    localStorage.setItem("temp_mobile", mobile);

    const statusHint = res.existsInCloud
      ? `(${userId} • पुराना Data Firebase में मिला)`
      : `(${userId} • नई ID तैयार)`;

    if (otpDemoNoticeEl) {
      otpDemoNoticeEl.textContent = `OTP भेज दिया! Code: 1234 ${statusHint}`;
      otpDemoNoticeEl.classList.remove("hidden");
    }
    if (loginMsgEl) loginMsgEl.textContent = `OTP भेज दिया! ${statusHint}`;
    showToast(`OTP भेज दिया है: 1234 ${statusHint}`);

    if (pendingVerifyMobile === mobile) {
      finalizeMobileLogin(mobile, Boolean(res.existsInCloud), res.account || null);
    } else if (otpInput) {
      otpInput.focus();
    }
  } catch (err) {
    // Ignore parse errors
  }
};

window.__onCloudSaveResult = function onCloudSaveResult(rawJson) {
  try {
    const res = JSON.parse(rawJson);
    if (!res.ok && res.error) {
      if (String(res.error).toLowerCase().includes("permission")) {
        showToast("Account sync blocked or permission denied");
      }
    }
  } catch (err) {
    // Ignore
  }
};

// Mobile Number = ID, एक नंबर = एक ID
window.loginWithMobile = function loginWithMobile(mobile) {
  const cleanMobile = String(mobile || "").replace(/\D/g, "");
  if (!/^\d{10}$/.test(cleanMobile)) {
    showToast("सही 10 अंक का नंबर डालो भाई");
    if (loginMsgEl) loginMsgEl.textContent = "10 अंक का नंबर डालो";
    if (mobileInput) mobileInput.focus();
    return;
  }

  const userId = "TC" + cleanMobile;
  pendingCloudLogin = null;

  if (hasCloudBridge()) {
    if (otpDemoNoticeEl) {
      otpDemoNoticeEl.textContent = `Firebase में ${userId} check हो रही है...`;
      otpDemoNoticeEl.classList.remove("hidden");
    }
    if (loginMsgEl) loginMsgEl.textContent = `Firebase में ${userId} check हो रही है...`;
    window.AndroidCloud.checkMobileAccount(cleanMobile);
  } else {
    const existingRaw = localStorage.getItem("user_" + cleanMobile);
    const otp = "1234";
    localStorage.setItem("temp_otp", otp);
    localStorage.setItem("temp_mobile", cleanMobile);
    pendingCloudLogin = {
      mobile: cleanMobile,
      userId,
      existsInCloud: Boolean(existingRaw),
      account: existingRaw ? JSON.parse(existingRaw) : null
    };
    if (otpDemoNoticeEl) {
      otpDemoNoticeEl.textContent = `OTP भेज दिया है: 1234 - Demo के लिए (${userId})`;
      otpDemoNoticeEl.classList.remove("hidden");
    }
    if (loginMsgEl) loginMsgEl.textContent = `OTP भेज दिया! (${userId})`;
    showToast("OTP भेज दिया है: 1234 - Demo के लिए");
    if (otpInput) otpInput.focus();
  }
};

window.sendOTP = function sendOTP() {
  const mobile = (mobileInput ? mobileInput.value : "").trim();
  window.loginWithMobile(mobile);
};

window.verifyOTP = function verifyOTP() {
  const otp = (otpInput ? otpInput.value : "").trim();
  const typedMobile = (mobileInput ? mobileInput.value : "").trim();
  const savedOtp = localStorage.getItem("temp_otp");
  const savedMobile = localStorage.getItem("temp_mobile");

  if (!savedOtp || !savedMobile) {
    showToast("पहले OTP भेजो बटन दबाएं");
    return;
  }
  if (typedMobile && typedMobile !== savedMobile) {
    showToast("नंबर बदल गया है — फिर से OTP भेजो");
    return;
  }
  if (otp !== savedOtp) {
    showToast("गलत OTP! सही OTP (1234) डालो");
    if (otpInput) otpInput.focus();
    return;
  }

  if (pendingCloudLogin && pendingCloudLogin.mobile === savedMobile) {
    finalizeMobileLogin(
      savedMobile,
      pendingCloudLogin.existsInCloud,
      pendingCloudLogin.account
    );
    return;
  }

  if (hasCloudBridge()) {
    pendingVerifyMobile = savedMobile;
    showToast("Firebase से Data load हो रहा है...");
    window.AndroidCloud.checkMobileAccount(savedMobile);
  } else {
    finalizeMobileLogin(savedMobile, Boolean(localStorage.getItem("user_" + savedMobile)), null);
  }
};

window.forgotPass = function forgotPass() {
  const mobile = (mobileInput ? mobileInput.value : "").trim();
  if (!/^\d{10}$/.test(mobile)) {
    showToast("पहले ऊपर 10 अंक का Mobile Number डालो");
    if (mobileInput) mobileInput.focus();
    return;
  }
  window.loginWithMobile(mobile);
};

window.logout = function logout() {
  if (rewardedTimer) {
    clearInterval(rewardedTimer);
    rewardedTimer = null;
  }
  saveState();
  if (hasCloudBridge() && typeof window.AndroidCloud.stopPlayerListener === "function") {
    window.AndroidCloud.stopPlayerListener();
  }
  localStorage.removeItem(USER_STORAGE_KEY);
  localStorage.removeItem(PLAYER_ID_KEY);
  localStorage.removeItem("temp_otp");
  localStorage.removeItem("temp_mobile");
  pendingCloudLogin = null;
  pendingVerifyMobile = null;
  playerDownloadSubmissions = [];
  selectedScreenshotDataUrl = "";
  selectedProofDataUrl = "";
  selectedUploadTask = null;
  activeProofSubmitPending = false;
  isSubmittingDownloadTask = false;
  isCreatingCustomTask = false;
  if (uploadBoxEl) uploadBoxEl.classList.add("hidden");
  if (taskAdminBoxEl) taskAdminBoxEl.classList.add("hidden");
  if (adminNumInput) adminNumInput.value = "";
  if (uploadMsgEl) {
    uploadMsgEl.textContent = "";
    uploadMsgEl.classList.add("hidden");
  }
  if (taskAdminMsgEl) {
    taskAdminMsgEl.textContent = "";
    taskAdminMsgEl.classList.add("hidden");
  }

  userData = null;
  state = { ...defaultState };
  if (otpInput) otpInput.value = "";
  if (otpDemoNoticeEl) otpDemoNoticeEl.classList.add("hidden");
  if (loginMsgEl) loginMsgEl.textContent = "";
  if (withdrawAmountInput) withdrawAmountInput.value = "";
  if (withdrawUpiInput) withdrawUpiInput.value = "";
  if (withdrawMsgEl) {
    withdrawMsgEl.textContent = "";
    withdrawMsgEl.classList.add("hidden");
  }

  updateAuthGateUI();
  render();
  showToast("Logged out! दोबारा Login करके Firebase से Data वापस पाएं");
};

window.switchGoogleAccount = function switchGoogleAccount() {
  if (hasCloudBridge() && typeof window.AndroidCloud.signOutGoogle === "function") {
    window.AndroidCloud.signOutGoogle();
  }
};

// Initial auth gate + render + Firebase Cloud refresh & realtime listener on launch
updateAuthGateUI();
render();
window.addEventListener("DOMContentLoaded", () => {
  if (hasCloudBridge()) {
    if (typeof window.AndroidCloud.startTasksListener === "function") {
      window.AndroidCloud.startTasksListener();
    } else if (typeof window.AndroidCloud.listCustomTasks === "function") {
      window.AndroidCloud.listCustomTasks();
    }
  }
  if (userData && userData.mobile) {
    if (hasCloudBridge()) {
      pendingSilentRefreshMobile = userData.mobile;
      window.AndroidCloud.checkMobileAccount(userData.mobile);
      if (typeof window.AndroidCloud.startPlayerListener === "function") {
        window.AndroidCloud.startPlayerListener(userData.mobile);
      }
      if (typeof window.AndroidCloud.listPlayerDownloadTasks === "function") {
        window.AndroidCloud.listPlayerDownloadTasks(userData.mobile);
      }
    }
    openFullScreenAd({
      slotKey: "AD_SLOT_4",
      title: "App Open Ad",
      buttonText: "Continue to App"
    });
  }
});
