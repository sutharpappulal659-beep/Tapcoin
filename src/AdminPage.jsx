import { useState } from "react";
import { formatPaiseToRupees } from "./storage.js";

export default function AdminPage({
  active,
  players,
  submissions,
  customTasks,
  onBack,
  onApproveSubmission,
  onRejectSubmission,
  onDeleteCustomTask,
  onApproveWithdraw,
  onRejectWithdraw,
  onToggleBlockPlayer,
  onDeletePlayer
}) {
  const [search, setSearch] = useState("");
  const [viewerImg, setViewerImg] = useState("");
  const [confirmDeleteId, setConfirmDeleteId] = useState("");

  const pendingSubmissions = submissions.filter((s) => s.status === "PENDING");
  const pendingWithdraws = players.flatMap((p) =>
    (p.withdrawRequests || [])
      .filter((r) => r.status === "PENDING")
      .map((r) => ({ ...r, playerMobile: p.mobile, playerName: p.userName }))
  );

  const totalCoins = players.reduce((sum, p) => sum + (Number(p.coins) || 0), 0);
  const query = search.trim().toLowerCase();
  const filteredPlayers = players.filter((p) => {
    if (!query) return true;
    return (
      (p.userName || "").toLowerCase().includes(query) ||
      (p.playerId || "").toLowerCase().includes(query) ||
      (p.mobile || "").toLowerCase().includes(query)
    );
  });

  return (
    <section id="page-admin" className={`page ${active ? "active" : ""}`} aria-label="Admin Panel">
      <div className="section-header admin-header-row">
        <div>
          <h2>&#128272; Admin Panel - Pappu</h2>
          <p>Manage players, block/delete accounts &amp; approve requests.</p>
        </div>
        <button type="button" className="mini-link-btn" onClick={onBack}>
          Back
        </button>
      </div>

      {/* Task Proof Approvals */}
      <div className="card">
        <div className="card-row">
          <h3>Task Proof Approvals</h3>
          <span className="badge badge-gold">{pendingSubmissions.length} Pending</span>
        </div>
        <div className="admin-request-list">
          {pendingSubmissions.length === 0 ? (
            <p className="history-empty">No pending task proof screenshots.</p>
          ) : (
            pendingSubmissions.map((sub) => (
              <div key={sub.id} className="admin-req-card">
                <div className="admin-req-top">
                  <span className="admin-req-amount">+{sub.rewardCoins} Coins</span>
                  <span className="status-pill pending">{sub.status}</span>
                </div>
                <div className="admin-req-meta">
                  <strong>{sub.taskTitle}</strong> • {sub.userName} ({sub.playerId})
                </div>
                {sub.screenshotDataUrl && (
                  <img
                    src={sub.screenshotDataUrl}
                    alt="Uploaded proof"
                    className="admin-task-thumb"
                    onClick={() => setViewerImg(sub.screenshotDataUrl)}
                  />
                )}
                <div className="admin-req-actions">
                  <button
                    type="button"
                    className="approve-btn"
                    onClick={() => onApproveSubmission(sub.id)}
                  >
                    Approve (+{sub.rewardCoins})
                  </button>
                  <button
                    type="button"
                    className="reject-btn"
                    onClick={() => onRejectSubmission(sub.id)}
                  >
                    Reject
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      </div>

      {/* Admin Added Tasks */}
      <div className="card">
        <div className="card-row">
          <h3>Admin Added Tasks</h3>
          <span className="badge badge-blue">{customTasks.length} Custom</span>
        </div>
        <div className="admin-request-list">
          {customTasks.length === 0 ? (
            <p className="history-empty">No custom tasks added yet.</p>
          ) : (
            customTasks.map((t) => (
              <div key={t.taskId} className="admin-req-card">
                <div className="admin-req-top">
                  <span className="admin-req-amount">
                    ₹{t.priceRupees} ({t.rewardCoins} Coins)
                  </span>
                  <span className="badge badge-gold">
                    {t.taskType === "shop" ? "3. दुकान Task" : "2. मेरा Task"}
                  </span>
                </div>
                <div className="admin-req-meta">{t.title}</div>
                <button
                  type="button"
                  className="reject-btn"
                  onClick={() => onDeleteCustomTask(t.taskId)}
                >
                  Delete Task
                </button>
              </div>
            ))
          )}
        </div>
      </div>

      {/* Pending Withdraw Requests */}
      <div className="card">
        <div className="card-row">
          <h3>Pending Requests</h3>
          <span className="badge badge-gold">{pendingWithdraws.length} Pending</span>
        </div>
        <div className="admin-request-list">
          {pendingWithdraws.length === 0 ? (
            <p className="history-empty">No pending requests.</p>
          ) : (
            pendingWithdraws.map((req) => (
              <div key={`${req.playerMobile}_${req.id}`} className="admin-req-card">
                <div className="admin-req-top">
                  <span className="admin-req-amount">
                    {formatPaiseToRupees(req.amountCoins)} ({req.amountCoins} Coins)
                  </span>
                  <span className="status-pill pending">{req.status}</span>
                </div>
                <div className="admin-req-meta">
                  {req.playerName} • TC{req.playerMobile} • UPI: <strong>{req.upi}</strong>
                </div>
                <div className="admin-req-actions">
                  <button
                    type="button"
                    className="approve-btn"
                    onClick={() => onApproveWithdraw(req.playerMobile, req.id)}
                  >
                    Approve
                  </button>
                  <button
                    type="button"
                    className="reject-btn"
                    onClick={() => onRejectWithdraw(req.playerMobile, req.id)}
                  >
                    Reject
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      </div>

      {/* Players Table */}
      <div id="adminBox" className="card">
        <div className="admin-totals-bar">
          <span>
            Total Players: <strong>{players.length}</strong>
          </span>
          <span>
            Total Coins: <strong>{totalCoins.toLocaleString()}</strong>
          </span>
        </div>

        <div className="form-group">
          <label htmlFor="search">Search Players</label>
          <input
            id="search"
            type="text"
            placeholder="नाम / ID से खोजो"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>ID</th>
                <th>Mobile</th>
                <th>Coins</th>
                <th>Block</th>
                <th>Delete</th>
              </tr>
            </thead>
            <tbody>
              {filteredPlayers.map((p) => (
                <tr key={p.playerId}>
                  <td>
                    {p.userName}
                    {p.blocked && <span className="blocked-tag">BLOCKED</span>}
                  </td>
                  <td>{p.playerId}</td>
                  <td>{p.mobile}</td>
                  <td>{(Number(p.coins) || 0).toLocaleString()}</td>
                  <td>
                    <button
                      type="button"
                      className="table-action-btn table-block-btn"
                      onClick={() => onToggleBlockPlayer(p.mobile)}
                    >
                      {p.blocked ? "Unblock" : "Block"}
                    </button>
                  </td>
                  <td>
                    <button
                      type="button"
                      className="table-action-btn table-delete-btn"
                      onClick={() => setConfirmDeleteId(p.mobile)}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Screenshot Modal */}
      {viewerImg && (
        <div className="ad-modal" role="dialog" aria-modal="true">
          <div className="ad-modal-card">
            <div className="ad-modal-header">
              <span className="ad-slot-tag">TASK SCREENSHOT PROOF</span>
              <button
                type="button"
                className="ad-close-x"
                aria-label="Close Screenshot"
                onClick={() => setViewerImg("")}
              >
                &times;
              </button>
            </div>
            <img src={viewerImg} className="screenshot-modal-img" alt="Task Screenshot" />
            <button
              type="button"
              className="secondary-btn full-btn"
              onClick={() => setViewerImg("")}
            >
              Close
            </button>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {confirmDeleteId && (
        <div className="ad-modal" role="dialog" aria-modal="true">
          <div className="ad-modal-card">
            <div className="ad-modal-header">
              <span className="ad-slot-tag">CONFIRM DELETE</span>
              <button
                type="button"
                className="ad-close-x"
                aria-label="Close Confirm"
                onClick={() => setConfirmDeleteId("")}
              >
                &times;
              </button>
            </div>
            <p className="card-desc">क्या इस User (TC{confirmDeleteId}) को Delete करना है?</p>
            <div className="admin-req-actions">
              <button
                type="button"
                className="secondary-btn"
                onClick={() => setConfirmDeleteId("")}
              >
                Cancel
              </button>
              <button
                type="button"
                className="reject-btn"
                onClick={() => {
                  onDeletePlayer(confirmDeleteId);
                  setConfirmDeleteId("");
                }}
              >
                Delete
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
