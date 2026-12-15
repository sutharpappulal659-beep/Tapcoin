import { useEffect, useState } from "react";

const STORAGE_KEY = "tapcoin_vite_offline_v1";

const UPGRADES = [
  { id: "tap_power", name: "Tap Power +1", desc: "Increase coins earned per tap", baseCost: 50, growth: 1.65 },
  { id: "golden_finger", name: "Golden Finger +5", desc: "Major boost to every tap", baseCost: 350, growth: 1.8 },
  { id: "auto_tapper", name: "Auto Tapper (+2/s)", desc: "Generates coins every second", baseCost: 200, growth: 1.7 },
  { id: "coin_factory", name: "Coin Factory (+10/s)", desc: "High-speed passive coin stream", baseCost: 1200, growth: 1.85 }
];

const MILESTONES = [
  { id: "m_25", title: "Tap 25 Times", targetTaps: 25, reward: 50 },
  { id: "m_100", title: "Tap 100 Times", targetTaps: 100, reward: 200 },
  { id: "m_500", title: "Tap 500 Times", targetTaps: 500, reward: 1000 }
];

function createDefaultState() {
  return {
    coins: 0,
    totalTaps: 0,
    streak: 0,
    lastDailyDay: "",
    upgrades: {
      tap_power: 0,
      golden_finger: 0,
      auto_tapper: 0,
      coin_factory: 0
    },
    claimedMilestones: [],
    withdraws: []
  };
}

function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return createDefaultState();
    const parsed = JSON.parse(raw);
    const base = createDefaultState();
    return {
      ...base,
      ...parsed,
      upgrades: { ...base.upgrades, ...(parsed.upgrades || {}) },
      claimedMilestones: Array.isArray(parsed.claimedMilestones) ? parsed.claimedMilestones : [],
      withdraws: Array.isArray(parsed.withdraws) ? parsed.withdraws : []
    };
  } catch {
    return createDefaultState();
  }
}

function todayKey() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

function getUpgradeCost(upg, level) {
  return Math.round(upg.baseCost * Math.pow(upg.growth, level || 0));
}

export default function App() {
  const [state, setState] = useState(loadState);
  const [tab, setTab] = useState("tap");
  const [tapFxKey, setTapFxKey] = useState(0);
  const [lastGain, setLastGain] = useState(1);
  const [upiAmount, setUpiAmount] = useState("");
  const [upiId, setUpiId] = useState("");
  const [toast, setToast] = useState("");

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota issues
    }
  }, [state]);

  useEffect(() => {
    if (!toast) return undefined;
    const timer = setTimeout(() => setToast(""), 2000);
    return () => clearTimeout(timer);
  }, [toast]);

  const coinsPerTap =
    1 + (state.upgrades.tap_power || 0) * 1 + (state.upgrades.golden_finger || 0) * 5;
  const autoPerSec =
    (state.upgrades.auto_tapper || 0) * 2 + (state.upgrades.coin_factory || 0) * 10;

  useEffect(() => {
    if (autoPerSec <= 0) return undefined;
    const interval = setInterval(() => {
      setState((prev) => ({ ...prev, coins: prev.coins + autoPerSec }));
    }, 1000);
    return () => clearInterval(interval);
  }, [autoPerSec]);

  const rupees = (state.coins / 100).toFixed(2);
  const claimedToday = state.lastDailyDay === todayKey();

  const handleTap = () => {
    setLastGain(coinsPerTap);
    setTapFxKey((k) => k + 1);
    setState((prev) => ({
      ...prev,
      coins: prev.coins + coinsPerTap,
      totalTaps: prev.totalTaps + 1
    }));
  };

  const handleClaimDaily = () => {
    const today = todayKey();
    if (state.lastDailyDay === today) return;
    setState((prev) => ({
      ...prev,
      lastDailyDay: today,
      streak: prev.streak + 1,
      coins: prev.coins + 100
    }));
    setToast("+100 Daily Bonus Coins!");
  };

  const handleBuyUpgrade = (upg) => {
    const level = state.upgrades[upg.id] || 0;
    const cost = getUpgradeCost(upg, level);
    if (state.coins < cost) {
      setToast("Not enough Coins!");
      return;
    }
    setState((prev) => ({
      ...prev,
      coins: prev.coins - cost,
      upgrades: {
        ...prev.upgrades,
        [upg.id]: (prev.upgrades[upg.id] || 0) + 1
      }
    }));
    setToast(`Upgraded ${upg.name}!`);
  };

  const handleClaimMilestone = (m) => {
    if (state.claimedMilestones.includes(m.id) || state.totalTaps < m.targetTaps) return;
    setState((prev) => ({
      ...prev,
      coins: prev.coins + m.reward,
      claimedMilestones: [...prev.claimedMilestones, m.id]
    }));
    setToast(`+${m.reward} Milestone Coins!`);
  };

  const handleWithdraw = () => {
    const amt = parseFloat(upiAmount);
    const cleanUpi = upiId.trim();
    if (!Number.isFinite(amt) || amt < 50) {
      setToast("Minimum ₹50 required!");
      return;
    }
    if (!cleanUpi || !cleanUpi.includes("@")) {
      setToast("Enter a valid UPI ID!");
      return;
    }
    const neededCoins = Math.round(amt * 100);
    if (state.coins < neededCoins) {
      setToast(`Need ${neededCoins.toLocaleString()} Coins!`);
      return;
    }
    const entry = {
      id: Date.now(),
      rupees: amt,
      upi: cleanUpi,
      time: new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })
    };
    setState((prev) => ({
      ...prev,
      coins: prev.coins - neededCoins,
      withdraws: [entry, ...prev.withdraws].slice(0, 20)
    }));
    setUpiAmount("");
    setUpiId("");
    setToast(`₹${amt} withdraw request saved!`);
  };

  const handleReset = () => {
    if (window.confirm("Reset local TapCoin progress?")) {
      setState(createDefaultState());
      setToast("Progress reset");
    }
  };

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <div className="brand-icon">TC</div>
          <div>
            <div className="brand-title">TapCoin</div>
            <div className="brand-sub">₹{rupees} (100 Coins = ₹1)</div>
          </div>
        </div>
        <div className="coin-pill">🪙 {state.coins.toLocaleString()}</div>
      </header>

      <main className="main">
        {tab === "tap" && (
          <>
            <div className="stats-grid">
              <div className="stat-box">
                <span className="stat-label">Per Tap</span>
                <span className="stat-val">+{coinsPerTap}</span>
              </div>
              <div className="stat-box">
                <span className="stat-label">Auto / Sec</span>
                <span className="stat-val">{autoPerSec}/s</span>
              </div>
              <div className="stat-box">
                <span className="stat-label">Total Taps</span>
                <span className="stat-val">{state.totalTaps.toLocaleString()}</span>
              </div>
            </div>

            <div className="tap-arena">
              {tapFxKey > 0 && (
                <div key={tapFxKey} className="float-gain">
                  +{lastGain}
                </div>
              )}
              <button
                type="button"
                className="tap-btn"
                onClick={handleTap}
                aria-label="Tap to earn coins"
              >
                <span className="tap-emblem">🪙</span>
                <span className="tap-word">TAP</span>
                <span className="tap-per">
                  +{coinsPerTap} Coin{coinsPerTap > 1 ? "s" : ""}
                </span>
              </button>
            </div>

            <div className="card highlight">
              <div className="row-between">
                <div>
                  <span className="badge green">DAILY REWARD</span>
                  <h3>Daily Bonus (+100 Coins)</h3>
                  <p className="muted">
                    {claimedToday
                      ? "Come back tomorrow for your next bonus!"
                      : "Ready to claim today!"}
                  </p>
                </div>
                <button
                  type="button"
                  className="btn btn-green"
                  disabled={claimedToday}
                  onClick={handleClaimDaily}
                >
                  {claimedToday ? "Claimed" : "Claim"}
                </button>
              </div>
            </div>

            <div className="card">
              <div className="row-between">
                <div>
                  <span className="badge">OFFLINE SAVE</span>
                  <h3>Streak: {state.streak} Days</h3>
                  <p className="muted">
                    All coins &amp; upgrades are saved locally on your device.
                  </p>
                </div>
                <button type="button" className="btn btn-ghost" onClick={handleReset}>
                  Reset
                </button>
              </div>
            </div>
          </>
        )}

        {tab === "shop" && (
          <>
            <div>
              <h2>Upgrade Shop</h2>
              <p className="muted">
                Spend Coins to boost Tap Power or earn passive Auto-Tap Coins.
              </p>
            </div>
            {UPGRADES.map((upg) => {
              const level = state.upgrades[upg.id] || 0;
              const cost = getUpgradeCost(upg, level);
              return (
                <div key={upg.id} className="card">
                  <div className="row-between">
                    <div>
                      <span className="badge">Level {level}</span>
                      <h3>{upg.name}</h3>
                      <p className="muted">{upg.desc}</p>
                    </div>
                    <button
                      type="button"
                      className="btn btn-gold"
                      disabled={state.coins < cost}
                      onClick={() => handleBuyUpgrade(upg)}
                    >
                      🪙 {cost.toLocaleString()}
                    </button>
                  </div>
                </div>
              );
            })}
          </>
        )}

        {tab === "tasks" && (
          <>
            <div>
              <h2>Offline Tasks</h2>
              <p className="muted">Complete tap milestones to claim extra bonus Coins.</p>
            </div>
            {MILESTONES.map((m) => {
              const claimed = state.claimedMilestones.includes(m.id);
              const ready = state.totalTaps >= m.targetTaps && !claimed;
              const progress = Math.min(state.totalTaps, m.targetTaps);
              return (
                <div key={m.id} className="card">
                  <div className="row-between">
                    <div>
                      <span className={`badge ${claimed ? "green" : ""}`}>
                        {claimed ? "COMPLETED" : `${progress} / ${m.targetTaps} TAPS`}
                      </span>
                      <h3>{m.title}</h3>
                      <p className="muted">Reward: +{m.reward} Coins</p>
                    </div>
                    <button
                      type="button"
                      className={`btn ${ready ? "btn-green" : "btn-ghost"}`}
                      disabled={!ready}
                      onClick={() => handleClaimMilestone(m)}
                    >
                      {claimed ? "Done" : `+${m.reward}`}
                    </button>
                  </div>
                </div>
              );
            })}
          </>
        )}

        {tab === "withdraw" && (
          <>
            <div>
              <h2>UPI Withdraw</h2>
              <p className="muted">Min ₹50 (5,000 Coins) • 100 Coins = ₹1</p>
            </div>

            <div className="card highlight">
              <h3>
                Available: ₹{rupees} ({state.coins.toLocaleString()} Coins)
              </h3>
              <div>
                <label htmlFor="upi-amount">Amount (₹)</label>
                <input
                  id="upi-amount"
                  type="number"
                  min="50"
                  placeholder="Min ₹50"
                  value={upiAmount}
                  onChange={(e) => setUpiAmount(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="upi-id">UPI ID</label>
                <input
                  id="upi-id"
                  type="text"
                  placeholder="Ex - name@upi"
                  value={upiId}
                  onChange={(e) => setUpiId(e.target.value)}
                />
              </div>
              <button
                type="button"
                className="btn btn-gold full"
                onClick={handleWithdraw}
              >
                Submit UPI Withdraw
              </button>
            </div>

            <div className="card">
              <h3>Withdraw History</h3>
              <ul className="list">
                {state.withdraws.length === 0 ? (
                  <li>
                    <span className="muted">No withdraw requests yet.</span>
                  </li>
                ) : (
                  state.withdraws.map((w) => (
                    <li key={w.id}>
                      <span>
                        <strong>₹{w.rupees}</strong> → {w.upi}
                      </span>
                      <span className="badge green">{w.time}</span>
                    </li>
                  ))
                )}
              </ul>
            </div>
          </>
        )}
      </main>

      <nav className="nav" aria-label="Bottom Navigation">
        {[
          { id: "tap", label: "Tap", icon: "🪙" },
          { id: "shop", label: "Shop", icon: "⚡" },
          { id: "tasks", label: "Tasks", icon: "📋" },
          { id: "withdraw", label: "Withdraw", icon: "💰" }
        ].map((item) => (
          <button
            key={item.id}
            type="button"
            className={`nav-btn ${tab === item.id ? "active" : ""}`}
            onClick={() => setTab(item.id)}
          >
            <span className="nav-ico">{item.icon}</span>
            <span>{item.label}</span>
          </button>
        ))}
      </nav>

      {toast && (
        <div className="toast" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </div>
  );
}
