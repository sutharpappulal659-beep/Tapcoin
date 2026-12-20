import { useEffect, useState } from "react";
import AdminPage from "./AdminPage.jsx";
import TaskPage from "./TaskPage.jsx";
import {
  ADMIN_PASSWORD,
  APP_SHARE_URL,
  createPlayerAccount,
  formatPaiseToRupees,
  isAdminMobile,
  loadCustomTasks,
  loadSavedSessionMobile,
  loadSubmissions,
  loadUsersMap,
  saveCustomTasks,
  saveSessionMobile,
  saveSubmissions,
  saveUsersMap,
  timeLabel,
  todayKey
} from "./storage.js";

export default function App() {
  const [usersMap, setUsersMap] = useState(loadUsersMap);
  const [sessionMobile, setSessionMobile] = useState(loadSavedSessionMobile);
  const [customTasks, setCustomTasks] = useState(loadCustomTasks);
  const [submissions, setSubmissions] = useState(loadSubmissions);

  // Login screen state
  const [loginMobile, setLoginMobile] = useState("");
  const [loginOtp, setLoginOtp] = useState("");
  const [generatedOtp, setGeneratedOtp] = useState("");
  const [loginMsg, setLoginMsg] = useState("");

  // Navigation & UI state
  const [activePage, setActivePage] = useState("home");
  const [adminReturnPage, setAdminReturnPage] = useState("home");
  const [tapFxKey, setTapFxKey] = useState(0);
  const [toast, setToast] = useState("");

  // Profile & Home inputs
  const [homeNameDraft, setHomeNameDraft] = useState("");
  const [profileNameDraft, setProfileNameDraft] = useState("");

  // Withdraw inputs
  const [upiAmount, setUpiAmount] = useState("");
  const [upiId, setUpiId] = useState("");
  const [withdrawMsg, setWithdrawMsg] = useState({ text: "", error: false });

  // Modals
  const [adModal, setAdModal] = useState(null); // { slot, desc, rewardCoins, reason }
  const [shareModalOpen, setShareModalOpen] = useState(false);
  const [adminPwOpen, setAdminPwOpen] = useState(false);
  const [adminPwInput, setAdminPwInput] = useState("");

  const activeAccount =
    sessionMobile && usersMap[sessionMobile]
      ? usersMap[sessionMobile]
      : sessionMobile
      ? createPlayerAccount(sessionMobile)
      : null;

  const isAdmin = Boolean(sessionMobile && isAdminMobile(sessionMobile));

  useEffect(() => {
    saveUsersMap(usersMap);
  }, [usersMap]);

  useEffect(() => {
    saveCustomTasks(customTasks);
  }, [customTasks]);

  useEffect(() => {
    saveSubmissions(submissions);
  }, [submissions]);

  useEffect(() => {
    if (activeAccount) {
      setHomeNameDraft(activeAccount.userName || "");
      setProfileNameDraft(activeAccount.userName || "");
    }
  }, [sessionMobile]);

  useEffect(() => {
    if (!toast) return undefined;
    const t = setTimeout(() => setToast(""), 2100);
    return () => clearTimeout(t);
  }, [toast]);

  const updateAccount = (mobile, updater) => {
    setUsersMap((prev) => {
      const current = prev[mobile] || createPlayerAccount(mobile);
      const next = updater(current);
      return { ...prev, [mobile]: next };
    });
  };

  const addCoinsToActive = (title, delta) => {
    if (!sessionMobile) return;
    const t = timeLabel();
    updateAccount(sessionMobile, (acc) => ({
      ...acc,
      coins: Math.max(0, (Number(acc.coins) || 0) + delta),
      history: [{ title, delta, time: t }, ...(acc.history || [])].slice(0, 30)
    }));
  };

  // Login handlers
  const handleSendOtp = () => {
    const clean = loginMobile.replace(/\D/g, "").slice(0, 10);
    if (clean.length !== 10) {
      setLoginMsg("10 अंकों का सही Mobile Number डालो!");
      return;
    }
    const code = String(Math.floor(1000 + Math.random() * 9000));
    setGeneratedOtp(code);
    setLoginMsg("");
    setToast(`OTP: ${code}`);
  };

  const handleVerifyOtp = () => {
    const clean = loginMobile.replace(/\D/g, "").slice(0, 10);
    if (clean.length !== 10) {
      setLoginMsg("10 अंकों का सही Mobile Number डालो!");
      return;
    }
    if (!generatedOtp) {
      setLoginMsg("पहले OTP भेजो दबाएं!");
      return;
    }
    if (loginOtp.trim() !== generatedOtp) {
      setLoginMsg("गलत OTP! सही OTP डालो।");
      return;
    }
    setUsersMap((prev) => {
      if (prev[clean]) return prev;
      return { ...prev, [clean]: createPlayerAccount(clean) };
    });
    saveSessionMobile(clean);
    setSessionMobile(clean);
    setLoginOtp("");
    setGeneratedOtp("");
    setLoginMsg("");
    setActivePage("home");
    setAdModal({
      slot: "AD_SLOT_4 • App Open Ad",
      desc: "Welcome to TapCoin! Close ad to start earning Coins.",
      rewardCoins: 0,
      reason: ""
    });
  };

  const handleLogout = () => {
    saveSessionMobile("");
    setSessionMobile("");
    setActivePage("home");
    setAdminPwOpen(false);
    setAdminPwInput("");
    setToast("Logged out");
  };

  // Tap & Rewards
  const handleBigTap = () => {
    if (!activeAccount || activeAccount.blocked) {
      setToast("Account blocked by Admin");
      return;
    }
    setTapFxKey((k) => k + 1);
    const nextTaps = (Number(activeAccount.totalTaps) || 0) + 1;
    updateAccount(sessionMobile, (acc) => ({
      ...acc,
      coins: (Number(acc.coins) || 0) + 1,
      totalTaps: nextTaps
    }));
    if (nextTaps % 10 === 0) {
      setAdModal({
        slot: "AD_SLOT_2 • Interstitial Ad (10 Taps)",
        desc: "10 Taps completed! Collect your bonus or continue.",
        rewardCoins: 0,
        reason: ""
      });
    }
  };

  const handleOpenRewardedAd = () => {
    if (!activeAccount || activeAccount.blocked) return;
    setAdModal({
      slot: "AD_SLOT_3 • Rewarded Ad",
      desc: "Watch this short ad to earn +10 Coins!",
      rewardCoins: 10,
      reason: "Rewarded Ad"
    });
  };

  const handleCloseAdModal = () => {
    if (adModal && adModal.rewardCoins > 0) {
      addCoinsToActive(adModal.reason || "Rewarded Ad", adModal.rewardCoins);
      setToast(`+${adModal.rewardCoins} Coins credited!`);
    }
    setAdModal(null);
  };

  const handleDailyBonus = () => {
    if (!activeAccount || activeAccount.blocked) return;
    const today = todayKey();
    if (activeAccount.lastDailyDay === today) {
      setToast("आज का Daily Bonus पहले ही मिल चुका है!");
      return;
    }
    const t = timeLabel();
    updateAccount(sessionMobile, (acc) => ({
      ...acc,
      lastDailyDay: today,
      coins: (Number(acc.coins) || 0) + 10,
      history: [{ title: "Daily Bonus", delta: 10, time: t }, ...(acc.history || [])].slice(0, 30)
    }));
    setToast("+10 Daily Bonus Coins!");
  };

  const handleDailyCheckin = () => {
    if (!activeAccount || activeAccount.blocked) return;
    const today = todayKey();
    if (activeAccount.lastCheckinDay === today) {
      setToast("Today's check-in already claimed!");
      return;
    }
    const t = timeLabel();
    updateAccount(sessionMobile, (acc) => ({
      ...acc,
      lastCheckinDay: today,
      coins: (Number(acc.coins) || 0) + 10,
      history: [{ title: "Daily Check-in", delta: 10, time: t }, ...(acc.history || [])].slice(0, 30)
    }));
    setToast("+10 Daily Check-in Coins!");
  };

  const handleClaimShareReward = () => {
    if (!activeAccount || activeAccount.blocked) return;
    const today = todayKey();
    if (activeAccount.lastShareDay !== today) {
      const t = timeLabel();
      updateAccount(sessionMobile, (acc) => ({
        ...acc,
        lastShareDay: today,
        coins: (Number(acc.coins) || 0) + 10,
        history: [{ title: "Share App Bonus", delta: 10, time: t }, ...(acc.history || [])].slice(0, 30)
      }));
      setToast("+10 Share Bonus Coins!");
    } else {
      setToast("Share link ready!");
    }
    setShareModalOpen(false);
  };

  const handleClaimMilestone = () => {
    if (!activeAccount || activeAccount.blocked) return;
    if (activeAccount.milestoneClaimed || activeAccount.totalTaps < 25) return;
    const t = timeLabel();
    updateAccount(sessionMobile, (acc) => ({
      ...acc,
      milestoneClaimed: true,
      coins: (Number(acc.coins) || 0) + 25,
      history: [{ title: "25 Taps Milestone", delta: 25, time: t }, ...(acc.history || [])].slice(0, 30)
    }));
    setToast("+25 Milestone Coins!");
  };

  // Tasks & Proofs
  const handleSubmitProof = ({ taskId, taskTitle, rewardCoins, screenshotDataUrl }) => {
    if (!activeAccount) return;
    const entry = {
      id: `sub_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      playerId: activeAccount.playerId,
      mobile: activeAccount.mobile,
      userName: activeAccount.userName,
      taskId,
      taskTitle,
      rewardCoins,
      screenshotDataUrl,
      status: "PENDING",
      time: timeLabel()
    };
    setSubmissions((prev) => [entry, ...prev]);
  };

  const handleCreateCustomTask = ({ taskType, title, priceRupees }) => {
    const entry = {
      taskId: `task_${Date.now()}`,
      taskType,
      title,
      priceRupees,
      rewardCoins: priceRupees * 100,
      isDefault: false
    };
    setCustomTasks((prev) => [entry, ...prev]);
  };

  // Withdraw UPI
  const handleWithdrawUPI = () => {
    if (!activeAccount || activeAccount.blocked) return;
    const amt = parseFloat(upiAmount);
    const upi = upiId.trim();
    if (!upiAmount || !Number.isFinite(amt) || amt < 50) {
      setWithdrawMsg({ text: "कम से कम ₹50 होगा!", error: true });
      return;
    }
    if (!upi || !upi.includes("@") || upi.length < 5) {
      setWithdrawMsg({ text: "सही UPI ID डालो (Ex - piyush@paytm)", error: true });
      return;
    }
    const requiredCoins = Math.round(amt * 100);
    if ((Number(activeAccount.coins) || 0) < requiredCoins) {
      setWithdrawMsg({
        text: `Balance कम है! ₹${amt} के लिए ${requiredCoins.toLocaleString()} Coins चाहिए (अभी ${formatPaiseToRupees(activeAccount.coins)} है)`,
        error: true
      });
      return;
    }
    const t = timeLabel();
    const req = {
      id: Date.now(),
      playerId: activeAccount.playerId,
      userName: activeAccount.userName,
      upi,
      amountCoins: requiredCoins,
      status: "PENDING",
      time: t
    };
    updateAccount(sessionMobile, (acc) => ({
      ...acc,
      coins: (Number(acc.coins) || 0) - requiredCoins,
      withdrawRequests: [req, ...(acc.withdrawRequests || [])].slice(0, 50),
      history: [{ title: `UPI Withdraw (₹${amt} • ${upi})`, delta: -requiredCoins, time: t }, ...(acc.history || [])].slice(0, 30)
    }));
    setUpiAmount("");
    setUpiId("");
    setWithdrawMsg({
      text: `✅ ₹${amt} तेरी UPI ${upi} पे भेज दिया! 24 घंटे में आ जाएगा।`,
      error: false
    });
  };

  // Admin handlers (gated to 9166552595 & 9799671613 + Piyush00@)
  const openAdminGate = () => {
    if (!isAdmin) {
      setToast("Admin Panel सिर्फ Authorized Admin ID के लिए है!");
      return;
    }
    if (activePage !== "admin") setAdminReturnPage(activePage);
    setAdminPwInput("");
    setAdminPwOpen(true);
  };

  const submitAdminPassword = () => {
    if (!isAdmin) {
      setAdminPwOpen(false);
      return;
    }
    if (adminPwInput !== ADMIN_PASSWORD) {
      setToast("गलत Password!");
      setAdminPwInput("");
      return;
    }
    setAdminPwOpen(false);
    setAdminPwInput("");
    setActivePage("admin");
  };

  const handleApproveSubmission = (subId) => {
    const sub = submissions.find((s) => s.id === subId);
    if (!sub || sub.status !== "PENDING") return;
    setSubmissions((prev) =>
      prev.map((s) => (s.id === subId ? { ...s, status: "APPROVED" } : s))
    );
    const t = timeLabel();
    updateAccount(sub.mobile, (acc) => ({
      ...acc,
      coins: (Number(acc.coins) || 0) + (Number(sub.rewardCoins) || 0),
      history: [
        { title: `${sub.taskTitle} Approved (+${sub.rewardCoins} Coins)`, delta: sub.rewardCoins, time: t },
        ...(acc.history || [])
      ].slice(0, 30)
    }));
    setToast(`Approved +${sub.rewardCoins} Coins ✅`);
  };

  const handleRejectSubmission = (subId) => {
    const sub = submissions.find((s) => s.id === subId);
    if (!sub || sub.status !== "PENDING") return;
    setSubmissions((prev) =>
      prev.map((s) => (s.id === subId ? { ...s, status: "REJECTED" } : s))
    );
    setToast("Submission Rejected");
  };

  const handleApproveWithdraw = (mobile, reqId) => {
    const t = timeLabel();
    updateAccount(mobile, (acc) => {
      const target = (acc.withdrawRequests || []).find((r) => r.id === reqId && r.status === "PENDING");
      if (!target) return acc;
      return {
        ...acc,
        withdrawRequests: acc.withdrawRequests.map((r) =>
          r.id === reqId ? { ...r, status: "APPROVED" } : r
        ),
        history: [
          { title: `Admin Approved (${target.amountCoins} Coins)`, delta: 0, time: t },
          ...(acc.history || [])
        ].slice(0, 30)
      };
    });
    setToast("Request Approved ✅");
  };

  const handleRejectWithdraw = (mobile, reqId) => {
    const t = timeLabel();
    updateAccount(mobile, (acc) => {
      const target = (acc.withdrawRequests || []).find((r) => r.id === reqId && r.status === "PENDING");
      if (!target) return acc;
      const refund = Number(target.amountCoins) || 0;
      return {
        ...acc,
        coins: (Number(acc.coins) || 0) + refund,
        withdrawRequests: acc.withdrawRequests.map((r) =>
          r.id === reqId ? { ...r, status: "REJECTED" } : r
        ),
        history: [
          { title: `Refund (${target.upi} Rejected)`, delta: refund, time: t },
          ...(acc.history || [])
        ].slice(0, 30)
      };
    });
    setToast("Rejected! Coins वापस User को मिल गए ✅");
  };

  const handleToggleBlock = (mobile) => {
    updateAccount(mobile, (acc) => ({ ...acc, blocked: !acc.blocked }));
    setToast("Player status updated");
  };

  const handleDeletePlayer = (mobile) => {
    setUsersMap((prev) => {
      const copy = { ...prev };
      delete copy[mobile];
      return copy;
    });
    if (mobile === sessionMobile) handleLogout();
    setToast("Player deleted");
  };

  // LOGIN SCREEN
  if (!activeAccount) {
    return (
      <>
        <div id="loginBox" className="login-shell">
          <div className="login-card">
            <div className="login-brand">
              <span className="brand-badge login-badge">TC</span>
              <div>
                <h2>&#128241; Mobile से Login</h2>
                <p className="card-desc">TapCoin • एक नंबर = एक ID (TC + Mobile)</p>
              </div>
            </div>

            <div className="cloud-sync-pill">&#9729;&#65039; Offline Local Sync • Mobile = TC ID</div>

            <div className="form-group">
              <label htmlFor="mobile">Mobile Number</label>
              <input
                type="tel"
                inputMode="numeric"
                maxLength={10}
                id="mobile"
                placeholder="Mobile Number डालो - 10 अंक"
                value={loginMobile}
                onChange={(e) => setLoginMobile(e.target.value.replace(/\D/g, "").slice(0, 10))}
              />
            </div>

            <button type="button" className="secondary-btn full-btn" onClick={handleSendOtp}>
              OTP भेजो
            </button>

            {generatedOtp && (
              <div className="otp-notice" role="status">
                आपका OTP: <strong>{generatedOtp}</strong>
              </div>
            )}

            <div className="form-group">
              <label htmlFor="otp">OTP Code</label>
              <input
                type="tel"
                inputMode="numeric"
                maxLength={6}
                id="otp"
                placeholder="OTP डालो"
                value={loginOtp}
                onChange={(e) => setLoginOtp(e.target.value.replace(/\D/g, "").slice(0, 6))}
              />
            </div>

            <button type="button" className="primary-btn full-btn" onClick={handleVerifyOtp}>
              Login करो
            </button>

            {loginMsg && (
              <p className="card-desc" style={{ textAlign: "center", color: "#fca5a5" }} role="status">
                {loginMsg}
              </p>
            )}

            <button
              type="button"
              className="forgot-link-btn"
              onClick={() => {
                setGeneratedOtp("");
                setLoginOtp("");
                setLoginMsg("नया OTP पाने के लिए 'OTP भेजो' दबाएं।");
              }}
            >
              Forget Password?
            </button>
          </div>
        </div>
        {toast && <div className="toast">{toast}</div>}
      </>
    );
  }

  const allPlayers = Object.values(usersMap);
  const totalPendingCount =
    allPlayers.reduce(
      (sum, p) => sum + (p.withdrawRequests || []).filter((r) => r.status === "PENDING").length,
      0
    ) + submissions.filter((s) => s.status === "PENDING").length;

  return (
    <div id="appBox" className="app-shell">
      <header className="top-bar">
        <div className="brand">
          <span className="brand-badge">TC</span>
          <div>
            <div className="brand-name">TapCoin</div>
            <div className="brand-sub">Welcome! {activeAccount.mobile}</div>
          </div>
        </div>

        <button
          type="button"
          className="coin-pill"
          aria-label="Coin Balance and Withdraw"
          onClick={() => setActivePage("withdraw")}
        >
          <span className="coin-icon" aria-hidden="true">&#129689;</span>
          <span className="coin-value">{(Number(activeAccount.coins) || 0).toLocaleString()}</span>
          <span className="coin-unit">Coins</span>
        </button>
      </header>

      <main className="main-content">
        {/* PAGE 1: HOME */}
        <section id="page-home" className={`page ${activePage === "home" ? "active" : ""}`} aria-label="Home">
          <div id="AD_SLOT_1" className="ad-box ad-banner">
            <span className="ad-slot-tag">AD_SLOT_1 • Top Banner Ad</span>
            <div className="ad-here-text">Ad Here</div>
          </div>

          <div className="tap-arena">
            <div className="tap-stats-row">
              <div className="mini-stat-card">
                <span className="mini-label">Total Taps</span>
                <strong className="mini-value">{(Number(activeAccount.totalTaps) || 0).toLocaleString()}</strong>
              </div>
              <div className="mini-stat-card">
                <span className="mini-label">Next Ad (Every 10 Taps)</span>
                <strong className="mini-value">{(Number(activeAccount.totalTaps) || 0) % 10} / 10</strong>
              </div>
            </div>

            <div className="tap-button-wrap">
              <button
                type="button"
                id="big-tap-button"
                className="big-tap-btn"
                aria-label="Tap for +1 Coin"
                onClick={handleBigTap}
              >
                <span className="tap-coin-emblem" aria-hidden="true">&#129689;</span>
                <span className="tap-btn-title">TAP</span>
                <span className="tap-btn-sub">+1 Coin</span>
              </button>
              {tapFxKey > 0 && (
                <div key={tapFxKey} className="floating-gain animate" aria-hidden="true">
                  +1
                </div>
              )}
            </div>

            <div className="player-id-row">
              <span>
                Your ID: <strong>{activeAccount.playerId}</strong> | Mobile: <strong>{activeAccount.mobile}</strong>
              </span>
              {isAdmin && <span className="status-pill approved">ADMIN ID</span>}
              {activeAccount.blocked && <span className="status-pill rejected">BLOCKED</span>}
            </div>

            <div className="coin-summary-badge">
              &#129689; {(Number(activeAccount.coins) || 0).toLocaleString()} Coins
            </div>

            <p className="tap-hint">
              Tap the coin button to earn +1 Coin each tap. &bull; Coins:{" "}
              <span>{(Number(activeAccount.coins) || 0).toLocaleString()}</span>
            </p>

            <div className="form-group home-name-group">
              <input
                type="text"
                placeholder="अपना नाम डालो"
                maxLength={24}
                value={homeNameDraft}
                onChange={(e) => setHomeNameDraft(e.target.value)}
                onBlur={() => {
                  const clean = homeNameDraft.trim();
                  if (clean) {
                    updateAccount(sessionMobile, (acc) => ({ ...acc, userName: clean.slice(0, 24) }));
                    setProfileNameDraft(clean.slice(0, 24));
                  }
                }}
              />
            </div>

            <div className="home-bonus-actions">
              <button type="button" className="secondary-btn full-btn" onClick={handleOpenRewardedAd}>
                &#128250; Ad देखो +10 Coins
              </button>

              <button type="button" className="bonus-green-btn full-btn" onClick={handleDailyBonus}>
                &#127873; Daily Bonus - 10 Coin
              </button>

              {isAdmin && (
                <button type="button" className="secondary-btn full-btn" onClick={openAdminGate}>
                  &#128272; Admin Panel खोलो
                </button>
              )}
            </div>

            <div id="adsterra-banner-slot" className="ad-box adsterra-banner-card">
              <span className="ad-slot-tag">ADSTERRA &bull; BANNER 300x250</span>
              <div className="ad-here-text">Ad Here (Offline Ready)</div>
            </div>
          </div>
        </section>

        {/* PAGE 2: TASK */}
        <TaskPage
          active={activePage === "task"}
          account={activeAccount}
          isAdmin={isAdmin}
          customTasks={customTasks}
          submissions={submissions}
          onSubmitProof={handleSubmitProof}
          onCreateCustomTask={handleCreateCustomTask}
          onWatchAd10={handleOpenRewardedAd}
          onWatchVideo10={() => {
            addCoinsToActive("Watch Video", 10);
            setToast("+10 Video Coins!");
          }}
          onDailyCheckin={handleDailyCheckin}
          onOpenShare={() => setShareModalOpen(true)}
          onReferFriend={() => {
            addCoinsToActive("Refer Friend", 10);
            setToast("+10 Refer Bonus!");
          }}
          onClaimMilestone={handleClaimMilestone}
          onShowToast={setToast}
        />

        {/* PAGE 3: WITHDRAW */}
        <section id="page-withdraw" className={`page ${activePage === "withdraw" ? "active" : ""}`} aria-label="Withdraw">
          <div className="section-header">
            <h2>&#128176; Withdraw</h2>
            <p>Only UPI Payout &bull; Min &#8377;50 (100 Coins = &#8377;1)</p>
          </div>

          <div className="card highlight-card">
            <div className="card-row">
              <div className="card-info">
                <span className="badge badge-gold">WITHDRAW - ONLY UPI</span>
                <h3>
                  Balance: <strong>{formatPaiseToRupees(activeAccount.coins)}</strong>
                </h3>
                <p>
                  Available Coins: <strong>{(Number(activeAccount.coins) || 0).toLocaleString()}</strong> Coins (&#8377;50 = 5,000 Coins)
                </p>
              </div>
            </div>

            <div className="form-group">
              <label htmlFor="amount">Amount डालो:</label>
              <input
                type="number"
                id="amount"
                min="50"
                placeholder="Min ₹50"
                value={upiAmount}
                onChange={(e) => setUpiAmount(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="upi">UPI ID डालो:</label>
              <input
                type="text"
                id="upi"
                placeholder="Ex - piyush@paytm"
                value={upiId}
                onChange={(e) => setUpiId(e.target.value)}
              />
            </div>

            <button type="button" className="upi-withdraw-btn full-btn" onClick={handleWithdrawUPI}>
              UPI से Withdraw करो
            </button>

            {withdrawMsg.text && (
              <p className={`withdraw-msg ${withdrawMsg.error ? "error" : ""}`} role="status">
                {withdrawMsg.text}
              </p>
            )}
          </div>

          <div className="card">
            <div className="card-row">
              <h3>My Withdraw Requests</h3>
              <span className="badge badge-green">UPI ONLY</span>
            </div>
            <ul className="history-list">
              {(activeAccount.withdrawRequests || []).length === 0 ? (
                <li className="history-empty">No withdraw requests yet.</li>
              ) : (
                activeAccount.withdrawRequests.map((req) => (
                  <li key={req.id} className="history-item">
                    <span>
                      ₹{(req.amountCoins / 100).toFixed(0)} • {req.upi}
                    </span>
                    <span className={`status-pill ${String(req.status).toLowerCase()}`}>
                      {req.status}
                    </span>
                  </li>
                ))
              )}
            </ul>
          </div>

          <div className="card">
            <h3>Recent Activity</h3>
            <ul className="history-list">
              {(activeAccount.history || []).length === 0 ? (
                <li className="history-empty">No activity yet. Start tapping!</li>
              ) : (
                activeAccount.history.map((h, i) => (
                  <li key={`${h.title}_${i}`} className="history-item">
                    <span>
                      {h.title} ({h.time})
                    </span>
                    <span className={`history-delta ${h.delta < 0 ? "debit" : ""}`}>
                      {h.delta >= 0 ? `+${h.delta}` : h.delta}
                    </span>
                  </li>
                ))
              )}
            </ul>
          </div>
        </section>

        {/* PAGE 4: PROFILE */}
        <section id="page-profile" className={`page ${activePage === "profile" ? "active" : ""}`} aria-label="Profile">
          <div className="section-header">
            <h2>Player Profile</h2>
            <p>Manage your TapCoin profile &amp; stats.</p>
          </div>

          <div className="card profile-hero">
            <div className="avatar-circle">{(activeAccount.userName || "T")[0].toUpperCase()}</div>
            <div>
              <h3>{activeAccount.userName}</h3>
              <p className="profile-mobile-tag">Mobile: +91 {activeAccount.mobile}</p>
              <p>
                {(Number(activeAccount.coins) || 0).toLocaleString()} Coins •{" "}
                {(Number(activeAccount.totalTaps) || 0).toLocaleString()} Total Taps
              </p>
            </div>
          </div>

          <div className="card">
            <h3>Update Name</h3>
            <div className="form-group">
              <label htmlFor="profile-name-input">Display Name</label>
              <input
                type="text"
                id="profile-name-input"
                maxLength={24}
                value={profileNameDraft}
                onChange={(e) => setProfileNameDraft(e.target.value)}
              />
            </div>
            <button
              type="button"
              className="primary-btn full-btn"
              onClick={() => {
                const clean = profileNameDraft.trim();
                if (clean.length < 2) {
                  setToast("Name must be at least 2 letters");
                  return;
                }
                updateAccount(sessionMobile, (acc) => ({ ...acc, userName: clean.slice(0, 24) }));
                setHomeNameDraft(clean.slice(0, 24));
                setToast("Profile saved!");
              }}
            >
              Save Profile
            </button>
          </div>

          {isAdmin && (
            <div className="card">
              <div className="card-row">
                <div className="card-info">
                  <h3>Admin Panel</h3>
                  <p>Manage players, block/delete users &amp; withdraw requests.</p>
                </div>
                <button type="button" className="secondary-btn" onClick={openAdminGate}>
                  &#128272; Admin ({totalPendingCount})
                </button>
              </div>
            </div>
          )}

          <div className="card">
            <h3>AdMob Slots Ready</h3>
            <ul className="slot-checklist">
              <li><strong>AD_SLOT_1:</strong> Top Banner Ad (Home)</li>
              <li><strong>AD_SLOT_2:</strong> Interstitial Ad (Every 10 Taps)</li>
              <li><strong>AD_SLOT_3:</strong> Rewarded Ad (+10 Coin Button)</li>
              <li><strong>AD_SLOT_4:</strong> App Open Ad (On Launch)</li>
              <li><strong>AD_SLOT_5:</strong> Rewarded Interstitial Ad</li>
            </ul>
          </div>

          <div className="card">
            <div className="card-row">
              <div className="card-info">
                <h3>Account Session</h3>
                <p>
                  Logged in: +91 {activeAccount.mobile} ({activeAccount.playerId})
                </p>
              </div>
              <button type="button" className="reject-btn logout-action-btn" onClick={handleLogout}>
                Logout
              </button>
            </div>
          </div>
        </section>

        {/* ADMIN PANEL */}
        {isAdmin && (
          <AdminPage
            active={activePage === "admin"}
            players={allPlayers}
            submissions={submissions}
            customTasks={customTasks}
            onBack={() => setActivePage(adminReturnPage || "home")}
            onApproveSubmission={handleApproveSubmission}
            onRejectSubmission={handleRejectSubmission}
            onDeleteCustomTask={(id) => {
              setCustomTasks((prev) => prev.filter((t) => t.taskId !== id));
              setToast("Task deleted");
            }}
            onApproveWithdraw={handleApproveWithdraw}
            onRejectWithdraw={handleRejectWithdraw}
            onToggleBlockPlayer={handleToggleBlock}
            onDeletePlayer={handleDeletePlayer}
          />
        )}
      </main>

      <div id="banner" className="ad-box ad-bottom-banner">
        <span className="ad-slot-tag">BANNER AD &bull; AB 10 WALA</span>
        <div className="ad-here-text">Banner Ad Yaha Aayega</div>
      </div>

      <nav className="bottom-nav" aria-label="Primary Navigation">
        <button
          type="button"
          className={`nav-btn ${activePage === "home" ? "active" : ""}`}
          onClick={() => setActivePage("home")}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z" />
          </svg>
          <span>Home</span>
        </button>

        <button
          type="button"
          className={`nav-btn ${activePage === "task" ? "active" : ""}`}
          onClick={() => setActivePage("task")}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-9 14-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z" />
          </svg>
          <span>Task</span>
        </button>

        <button
          type="button"
          className={`nav-btn ${activePage === "withdraw" ? "active" : ""}`}
          onClick={() => setActivePage("withdraw")}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M11.8 10.9c-2.27-.59-3-1.2-3-2.15 0-1.09 1.01-1.85 2.7-1.85 1.78 0 2.44.85 2.5 2.1h2.21c-.07-1.72-1.12-3.3-3.21-3.81V3h-3v2.16c-1.94.42-3.5 1.68-3.5 3.61 0 2.31 1.91 3.46 4.7 4.13 2.5.6 3 1.48 3 2.41 0 .69-.49 1.79-2.7 1.79-2.06 0-2.87-.92-2.98-2.1h-2.2c.12 2.19 1.76 3.42 3.68 3.83V21h3v-2.15c1.95-.37 3.5-1.5 3.5-3.55 0-2.84-2.43-3.81-4.7-4.4z" />
          </svg>
          <span>Withdraw</span>
        </button>

        <button
          type="button"
          className={`nav-btn ${activePage === "profile" ? "active" : ""}`}
          onClick={() => setActivePage("profile")}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z" />
          </svg>
          <span>Profile</span>
        </button>
      </nav>

      {/* Fullscreen Ad Modal */}
      {adModal && (
        <div className="ad-modal" role="dialog" aria-modal="true">
          <div className="ad-modal-card">
            <div className="ad-modal-header">
              <span className="ad-slot-tag">{adModal.slot}</span>
              <button
                type="button"
                className="ad-close-x"
                aria-label="Close Ad"
                onClick={handleCloseAdModal}
              >
                &times;
              </button>
            </div>
            <div className="ad-box ad-fullscreen-box">
              <div className="ad-here-text">Ad Here</div>
              <p className="ad-sub-hint">{adModal.desc}</p>
            </div>
            <button type="button" className="primary-btn full-btn" onClick={handleCloseAdModal}>
              Continue to App
            </button>
          </div>
        </div>
      )}

      {/* Share App Modal */}
      {shareModalOpen && (
        <div className="ad-modal" role="dialog" aria-modal="true">
          <div className="ad-modal-card">
            <div className="ad-modal-header">
              <span className="ad-slot-tag">SHARE APP • +10 COINS (1/DAY)</span>
              <button
                type="button"
                className="ad-close-x"
                aria-label="Close Share"
                onClick={() => setShareModalOpen(false)}
              >
                &times;
              </button>
            </div>
            <p className="card-desc">
              TapCoin App Share करें और प्रतिदिन +10 Coins पाएं:
            </p>
            <div className="share-link-box">{APP_SHARE_URL} ({activeAccount.playerId})</div>
            <div className="share-actions-col">
              <button type="button" className="share-platform-btn share-whatsapp" onClick={handleClaimShareReward}>
                Share on WhatsApp
              </button>
              <button type="button" className="share-platform-btn share-telegram" onClick={handleClaimShareReward}>
                Share on Telegram
              </button>
              <button type="button" className="secondary-btn full-btn" onClick={handleClaimShareReward}>
                Claim Share Bonus (+10)
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Admin Password Modal */}
      {adminPwOpen && (
        <div className="ad-modal" role="dialog" aria-modal="true">
          <div className="ad-modal-card">
            <div className="ad-modal-header">
              <span className="ad-slot-tag">&#128272; ADMIN PANEL - PAPPU</span>
              <button
                type="button"
                className="ad-close-x"
                aria-label="Close Password Dialog"
                onClick={() => setAdminPwOpen(false)}
              >
                &times;
              </button>
            </div>
            <p className="card-desc">Admin Password डालो:</p>
            <div className="form-group">
              <input
                type="password"
                placeholder="Admin Password डालो"
                value={adminPwInput}
                onChange={(e) => setAdminPwInput(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter") {
                    e.preventDefault();
                    submitAdminPassword();
                  }
                }}
              />
            </div>
            <div className="admin-req-actions">
              <button type="button" className="secondary-btn" onClick={() => setAdminPwOpen(false)}>
                Cancel
              </button>
              <button type="button" className="primary-btn" onClick={submitAdminPassword}>
                Unlock
              </button>
            </div>
          </div>
        </div>
      )}

      {toast && (
        <div className="toast" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </div>
  );
}
