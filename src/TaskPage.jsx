import { useRef, useState } from "react";
import {
  ADMIN_PASSWORD,
  DEFAULT_MY_TASKS,
  DEFAULT_SHOP_TASKS,
  readFileAsCompressedDataUrl,
  todayKey
} from "./storage.js";

export default function TaskPage({
  active,
  account,
  isAdmin,
  customTasks,
  submissions,
  onSubmitProof,
  onCreateCustomTask,
  onWatchAd10,
  onWatchVideo10,
  onDailyCheckin,
  onOpenShare,
  onReferFriend,
  onClaimMilestone,
  onShowToast
}) {
  const [selectedTask, setSelectedTask] = useState(null);
  const [proofPreview, setProofPreview] = useState("");
  const [uploadMsg, setUploadMsg] = useState({ text: "", error: false });

  const [dlPreview, setDlPreview] = useState("");
  const [showTaskAdmin, setShowTaskAdmin] = useState(false);
  const [taskAdminPass, setTaskAdminPass] = useState("");
  const [taskType, setTaskType] = useState("my");
  const [newTaskName, setNewTaskName] = useState("");
  const [newTaskPrice, setNewTaskPrice] = useState("");
  const [taskAdminMsg, setTaskAdminMsg] = useState({ text: "", error: false });

  const proofInputRef = useRef(null);
  const dlInputRef = useRef(null);

  const myTasks = [
    ...customTasks.filter((t) => t.taskType === "my"),
    ...DEFAULT_MY_TASKS
  ];
  const shopTasks = [
    ...customTasks.filter((t) => t.taskType === "shop"),
    ...DEFAULT_SHOP_TASKS
  ];

  const mySubmissions = submissions.filter(
    (s) => s.playerId === account.playerId && s.taskId === "app_download_100"
  );
  const latestDl = mySubmissions[0] || null;
  const dlStatus = latestDl ? latestDl.status : "NEW";

  const today = todayKey();
  const shareClaimedToday = account.lastShareDay === today;
  const checkinClaimedToday = account.lastCheckinDay === today;

  const handleOpenUpload = (task) => {
    setSelectedTask(task);
    setProofPreview("");
    setUploadMsg({ text: "", error: false });
    if (proofInputRef.current) proofInputRef.current.value = "";
  };

  const handleProofFileChange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const dataUrl = await readFileAsCompressedDataUrl(file);
    if (dataUrl) {
      setProofPreview(dataUrl);
      setUploadMsg({ text: "", error: false });
    }
  };

  const handleSubmitSelectedProof = () => {
    if (!selectedTask) {
      setUploadMsg({ text: "पहले कोई Task चुनें!", error: true });
      return;
    }
    if (!proofPreview) {
      setUploadMsg({ text: "पहले Screenshot चुनें!", error: true });
      return;
    }
    onSubmitProof({
      taskId: selectedTask.taskId,
      taskTitle: selectedTask.title,
      rewardCoins: selectedTask.rewardCoins,
      screenshotDataUrl: proofPreview
    });
    setProofPreview("");
    if (proofInputRef.current) proofInputRef.current.value = "";
    setUploadMsg({ text: "✅ Upload हो गया! Admin Check करेगा।", error: false });
  };

  const handleDlFileChange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const dataUrl = await readFileAsCompressedDataUrl(file);
    if (dataUrl) setDlPreview(dataUrl);
  };

  const handleSubmitDlTask = () => {
    if (!dlPreview) {
      onShowToast("पहले Screenshot चुनें!");
      return;
    }
    onSubmitProof({
      taskId: "app_download_100",
      taskTitle: "App Download करो - 100 Coin",
      rewardCoins: 100,
      screenshotDataUrl: dlPreview
    });
    setDlPreview("");
    if (dlInputRef.current) dlInputRef.current.value = "";
    onShowToast("Screenshot Upload हो गया! Admin Approve करेगा तो +100 Coins आएंगे।");
  };

  const handleAddCustomTask = () => {
    if (!isAdmin) {
      setTaskAdminMsg({ text: "ये सिर्फ Authorized Admin ID के लिए है!", error: true });
      return;
    }
    if (taskAdminPass.trim() !== ADMIN_PASSWORD) {
      setTaskAdminMsg({ text: "गलत Admin Password! सही Password डालो!", error: true });
      setTaskAdminPass("");
      return;
    }
    const cleanName = newTaskName.trim();
    const price = parseInt(newTaskPrice.trim(), 10);
    if (!cleanName || !Number.isFinite(price) || price <= 0) {
      setTaskAdminMsg({ text: "Task और पैसा डालो!", error: true });
      return;
    }
    if (price > 10000) {
      setTaskAdminMsg({ text: "पैसा ₹10,000 से कम डालो!", error: true });
      return;
    }
    onCreateCustomTask({
      taskType: taskType === "shop" ? "shop" : "my",
      title: cleanName,
      priceRupees: price
    });
    setNewTaskName("");
    setNewTaskPrice("");
    setTaskAdminMsg({ text: "✅ Task Add हो गया! सबको दिखेगा।", error: false });
  };

  return (
    <section id="page-task" className={`page ${active ? "active" : ""}`} aria-label="Task">
      <div className="section-header">
        <h2>&#128203; Tasks - पैसा कमाओ</h2>
        <p>मेरे वाले और दुकान वाले Task पूरे करें और Proof Upload करके Coins कमाएं।</p>
      </div>

      {/* 2. MERA TASK */}
      <div className="card">
        <div className="card-row">
          <h3>2. &#9997;&#65039; मेरे वाले Task</h3>
          <span className="badge badge-gold">
            {myTasks.length} {myTasks.length === 1 ? "Task" : "Tasks"}
          </span>
        </div>
        <div id="myTasks" className="task-list-col">
          {myTasks.map((t) => (
            <div
              key={t.taskId}
              className={`dynamic-task-item ${
                selectedTask?.taskId === t.taskId ? "active-upload" : ""
              }`}
            >
              <div className="dynamic-task-info">
                <span className="dynamic-task-title">{t.title}</span>
                <span className="dynamic-task-reward">
                  ₹{t.priceRupees} • {t.rewardCoins} Coins
                </span>
              </div>
              <button
                type="button"
                className="task-upload-btn"
                onClick={() => handleOpenUpload(t)}
              >
                Upload
              </button>
            </div>
          ))}
        </div>
      </div>

      {/* 3. DUKAN TASK */}
      <div className="card">
        <div className="card-row">
          <h3>3. &#127978; दुकान वाले Task</h3>
          <span className="badge badge-blue">
            {shopTasks.length} {shopTasks.length === 1 ? "Task" : "Tasks"}
          </span>
        </div>
        <div id="shopTasks" className="task-list-col">
          {shopTasks.map((t) => (
            <div
              key={t.taskId}
              className={`dynamic-task-item ${
                selectedTask?.taskId === t.taskId ? "active-upload" : ""
              }`}
            >
              <div className="dynamic-task-info">
                <span className="dynamic-task-title">{t.title}</span>
                <span className="dynamic-task-reward">
                  ₹{t.priceRupees} • {t.rewardCoins} Coins
                </span>
              </div>
              <button
                type="button"
                className="task-upload-btn"
                onClick={() => handleOpenUpload(t)}
              >
                Upload
              </button>
            </div>
          ))}
        </div>
      </div>

      {/* IN-APP UPLOAD BOX */}
      {selectedTask && (
        <div id="uploadBox" className="card highlight-card">
          <div className="card-row">
            <div className="card-info">
              <span className="badge badge-green">IN-APP PROOF UPLOAD</span>
              <h3>&#128228; Proof Upload करो</h3>
              <p>
                {selectedTask.title} (₹{selectedTask.priceRupees} • {selectedTask.rewardCoins} Coins)
              </p>
            </div>
            <button
              type="button"
              className="mini-link-btn"
              onClick={() => setSelectedTask(null)}
            >
              Close
            </button>
          </div>

          <button
            type="button"
            className="secondary-btn full-btn"
            onClick={() => proofInputRef.current?.click()}
          >
            &#128247; Screenshot चुनें
          </button>

          <input
            ref={proofInputRef}
            type="file"
            accept="image/*"
            className="proof-file-input"
            aria-label="Choose task proof screenshot"
            onChange={handleProofFileChange}
          />

          {proofPreview && (
            <div className="screenshot-preview-wrap">
              <img
                src={proofPreview}
                className="task-screenshot-preview"
                alt="Task Proof Preview"
              />
            </div>
          )}

          <button
            type="button"
            className="approve-btn full-btn"
            onClick={handleSubmitSelectedProof}
          >
            Upload करो
          </button>

          {uploadMsg.text && (
            <p className={`withdraw-msg ${uploadMsg.error ? "error" : ""}`} role="status">
              {uploadMsg.text}
            </p>
          )}
        </div>
      )}

      {/* ADMIN - TASK ADD (ONLY FOR AUTHORIZED ADMIN NUMBERS) */}
      {isAdmin && (
        <>
          <button
            type="button"
            className="task-admin-toggle-btn full-btn"
            onClick={() => setShowTaskAdmin((v) => !v)}
          >
            &#128272; Admin - Task डालो
          </button>

          {showTaskAdmin && (
            <div id="task-admin-box" className="card">
              <div className="card-row">
                <h3>Admin Panel • Task डालो</h3>
                <button
                  type="button"
                  className="mini-link-btn"
                  onClick={() => setShowTaskAdmin(false)}
                >
                  Hide
                </button>
              </div>

              <div className="form-group">
                <label htmlFor="adminNum">Admin Password डालो:</label>
                <input
                  id="adminNum"
                  type="password"
                  placeholder="Admin Password डालो"
                  value={taskAdminPass}
                  onChange={(e) => setTaskAdminPass(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="taskType">Task Category:</label>
                <select
                  id="taskType"
                  value={taskType}
                  onChange={(e) => setTaskType(e.target.value)}
                >
                  <option value="my">2. मेरा Task</option>
                  <option value="shop">3. दुकान वाला Task</option>
                </select>
              </div>

              <div className="form-group">
                <label htmlFor="newTask">Task का नाम:</label>
                <input
                  id="newTask"
                  type="text"
                  maxLength={80}
                  placeholder="Task का नाम"
                  value={newTaskName}
                  onChange={(e) => setNewTaskName(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="newPrice">पैसा (&#8377;):</label>
                <input
                  id="newPrice"
                  type="number"
                  min="1"
                  max="10000"
                  placeholder="पैसा - Ex: 10"
                  value={newTaskPrice}
                  onChange={(e) => setNewTaskPrice(e.target.value)}
                />
              </div>

              <button
                type="button"
                className="primary-btn full-btn"
                onClick={handleAddCustomTask}
              >
                Task Add करो
              </button>

              {taskAdminMsg.text && (
                <p
                  className={`withdraw-msg ${taskAdminMsg.error ? "error" : ""}`}
                  role="status"
                >
                  {taskAdminMsg.text}
                </p>
              )}
            </div>
          )}
        </>
      )}

      {/* DOWNLOAD TASK */}
      <div id="download-task-card" className="card highlight-card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-gold">DOWNLOAD TASK &bull; +100 COINS</span>
            <h3>App Download करो - 100 Coin</h3>
            <p>
              {dlStatus === "PENDING"
                ? "Screenshot भेज दिया गया है! Admin Check करके Approve करेगा।"
                : dlStatus === "APPROVED"
                ? "Admin Approved! +100 Coins आपके Account में जुड़ चुके हैं।"
                : dlStatus === "REJECTED"
                ? "पिछला Screenshot Reject हुआ — सही Screenshot दोबारा Upload करें।"
                : "1. App Download करें • 2. Screenshot Upload करें • 3. Admin Approve करे तो +100 Coins आपके Account में आ जाएं!"}
            </p>
          </div>
          <span
            className={`status-pill ${
              dlStatus === "APPROVED"
                ? "approved"
                : dlStatus === "REJECTED"
                ? "rejected"
                : "pending"
            }`}
          >
            {dlStatus}
          </span>
        </div>

        <div className="admin-req-actions">
          <button
            type="button"
            className="secondary-btn"
            onClick={() => onShowToast("App Download Task तैयार है! अब Screenshot Upload करें।")}
          >
            1. App Download
          </button>
          <button
            type="button"
            className="primary-btn"
            disabled={dlStatus === "PENDING"}
            onClick={() => dlInputRef.current?.click()}
          >
            2. Screenshot Upload
          </button>
        </div>

        <input
          ref={dlInputRef}
          type="file"
          accept="image/*"
          className="hidden"
          onChange={handleDlFileChange}
        />

        {dlPreview && (
          <div className="screenshot-preview-wrap">
            <img
              src={dlPreview}
              className="task-screenshot-preview"
              alt="Download Task Screenshot Preview"
            />
            <div className="admin-req-actions">
              <button
                type="button"
                className="secondary-btn"
                onClick={() => dlInputRef.current?.click()}
              >
                Change Photo
              </button>
              <button
                type="button"
                className="approve-btn"
                onClick={handleSubmitDlTask}
              >
                Submit (+100 Coins)
              </button>
            </div>
          </div>
        )}
      </div>

      {/* AD_SLOT_3 */}
      <div className="card highlight-card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-gold">AD_SLOT_3 • Rewarded Ad</span>
            <h3>Watch Ad +10 Coin</h3>
            <p>Watch a short rewarded ad to collect +10 Coins instantly.</p>
          </div>
        </div>
        <button type="button" className="primary-btn full-btn" onClick={onWatchAd10}>
          Watch Ad +10 Coin
        </button>
      </div>

      <div className="card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-gold">VIDEO REWARD</span>
            <h3>Watch Video +10 Coin</h3>
            <p>Watch a quick video clip and collect +10 Coins.</p>
          </div>
          <button type="button" className="secondary-btn" onClick={onWatchVideo10}>
            Watch +10
          </button>
        </div>
      </div>

      <div className="card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-green">DAILY BONUS</span>
            <h3>Daily Check-in</h3>
            <p>Claim +10 bonus Coins once every day.</p>
          </div>
          <button
            type="button"
            className="secondary-btn"
            disabled={checkinClaimedToday}
            onClick={onDailyCheckin}
          >
            {checkinClaimedToday ? "Claimed" : "Claim +10"}
          </button>
        </div>
      </div>

      <div className="card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-green">
              {shareClaimedToday ? "CLAIMED TODAY" : "1 TIME / DAY"}
            </span>
            <h3>Share App +10 Coin</h3>
            <p>
              {shareClaimedToday
                ? "Today's share bonus claimed. Come back tomorrow!"
                : "Share TapCoin on WhatsApp or Telegram for +10 Coins."}
            </p>
          </div>
          <button
            type="button"
            className="secondary-btn"
            disabled={shareClaimedToday}
            onClick={onOpenShare}
          >
            {shareClaimedToday ? "Claimed" : "Share Now"}
          </button>
        </div>
      </div>

      <div className="card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-blue">REFER &amp; EARN</span>
            <h3>Refer Friend +10 Coin</h3>
            <p>Invite a friend to TapCoin and get +10 Coins.</p>
          </div>
          <button type="button" className="secondary-btn" onClick={onReferFriend}>
            Refer +10
          </button>
        </div>
      </div>

      <div className="card">
        <div className="card-row">
          <div className="card-info">
            <span className="badge badge-blue">TAP MILESTONE</span>
            <h3>Reach 25 Taps</h3>
            <p>Progress: {Math.min(account.totalTaps, 25)} / 25 taps</p>
          </div>
          <button
            type="button"
            className="secondary-btn"
            disabled={account.milestoneClaimed || account.totalTaps < 25}
            onClick={onClaimMilestone}
          >
            {account.milestoneClaimed ? "Claimed" : "+25 Coins"}
          </button>
        </div>
      </div>
    </section>
  );
}
