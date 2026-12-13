package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PlayerAccountLoadResult(
    val existsInCloud: Boolean,
    val account: PlayerAccount
)

class TapCoinCloudRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val mobileRegex = Regex("^\\d{10}$")

    private fun requireUid(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required")
    }

    private fun playerDocRef(uid: String, playerId: String) =
        firestore.collection("users").document(uid).collection("players").document(playerId)

    private fun playerDocPath(uid: String, playerId: String): String =
        "users/$uid/players/$playerId"

    private fun downloadTasksCollectionRef(uid: String, playerId: String) =
        playerDocRef(uid, playerId).collection("download_tasks")

    private fun tasksCollectionRef() =
        firestore.collection("tasks")

    private fun currentTimeLabel(): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
    }

    suspend fun checkAndLoadOrCreateAccount(mobile: String): Result<PlayerAccountLoadResult> {
        if (!mobileRegex.matches(mobile)) {
            return Result.failure(IllegalArgumentException("Invalid 10-digit mobile number"))
        }
        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val playerId = "TC$mobile"
        val path = playerDocPath(uid, playerId)

        return try {
            val snapshot = playerDocRef(uid, playerId).get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(PlayerAccount::class.java)?.copy(
                    id = snapshot.id,
                    ownerUid = uid,
                    playerId = playerId,
                    mobile = mobile
                ) ?: PlayerAccount(
                    id = snapshot.id,
                    ownerUid = uid,
                    playerId = playerId,
                    mobile = mobile
                )
                Result.success(PlayerAccountLoadResult(existsInCloud = true, account = existing))
            } else {
                val freshAccount = PlayerAccount(
                    id = playerId,
                    ownerUid = uid,
                    playerId = playerId,
                    mobile = mobile,
                    userName = "Player ${mobile.takeLast(4)}",
                    coins = 0L,
                    totalTaps = 0L,
                    blocked = false
                )
                playerDocRef(uid, playerId).set(freshAccount.toCreateMap(uid)).await()
                Result.success(PlayerAccountLoadResult(existsInCloud = false, account = freshAccount))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observePlayerAccount(
        mobile: String,
        onUpdate: (PlayerAccount) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration? {
        if (!mobileRegex.matches(mobile)) return null
        val uid = auth.currentUser?.uid ?: return null
        val playerId = "TC$mobile"
        val path = playerDocPath(uid, playerId)

        return playerDocRef(uid, playerId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, path)
                onError(error.localizedMessage ?: "Sync listener error")
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val account = snapshot.toObject(PlayerAccount::class.java)?.copy(
                    id = snapshot.id,
                    ownerUid = uid,
                    playerId = playerId,
                    mobile = mobile
                )
                if (account != null) {
                    onUpdate(account)
                }
            }
        }
    }

    suspend fun saveAccountState(mobile: String, stateJson: String): Result<Unit> {
        if (!mobileRegex.matches(mobile)) {
            return Result.failure(IllegalArgumentException("Invalid 10-digit mobile number"))
        }
        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val playerId = "TC$mobile"
        val path = playerDocPath(uid, playerId)

        return try {
            val parsed = parseAccountFromJson(uid, mobile, stateJson)
            try {
                playerDocRef(uid, playerId).update(parsed.toUpdateMap()).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    playerDocRef(uid, playerId).set(parsed.toCreateMap(uid)).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun listPlayers(): Result<List<PlayerAccount>> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val uid = currentUser.uid
        val isBootstrappedAdmin =
            currentUser.email == BOOTSTRAPPED_ADMIN_EMAIL && currentUser.isEmailVerified

        return try {
            val querySnapshot = if (isBootstrappedAdmin) {
                firestore.collectionGroup("players").get().await()
            } else {
                firestore.collection("users").document(uid).collection("players").get().await()
            }
            val list = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(PlayerAccount::class.java)?.copy(id = doc.id)
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val path = if (isBootstrappedAdmin) "collectionGroup(players)" else "users/$uid/players"
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun approveWithdrawRequest(
        targetOwnerUid: String,
        targetPlayerId: String,
        requestId: Long
    ): Result<Unit> {
        val uid = targetOwnerUid.ifBlank {
            auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        val playerRef = playerDocRef(uid, targetPlayerId)
        val path = playerDocPath(uid, targetPlayerId)

        return try {
            firestore.runTransaction { txn ->
                val playerSnap = txn.get(playerRef)
                if (!playerSnap.exists()) {
                    throw IllegalStateException("Player account not found")
                }

                @Suppress("UNCHECKED_CAST")
                val rawRequests = (playerSnap.get("withdrawRequests") as? List<Map<String, Any?>>).orEmpty()
                var matchedReq: Map<String, Any?>? = null
                val updatedRequests = rawRequests.map { item ->
                    val itemId = (item["id"] as? Number)?.toLong() ?: -1L
                    val status = item["status"] as? String ?: ""
                    if (itemId == requestId && status == "PENDING" && matchedReq == null) {
                        matchedReq = item
                        item.toMutableMap().apply { put("status", "APPROVED") }
                    } else {
                        item
                    }
                }

                val req = matchedReq ?: throw IllegalStateException("Pending request not found")
                val amountCoins = (req["amountCoins"] as? Number)?.toLong() ?: 0L

                @Suppress("UNCHECKED_CAST")
                val rawHistory = (playerSnap.get("history") as? List<Map<String, Any?>>).orEmpty()
                val newHistoryEntry = mapOf(
                    "title" to "Admin Approved ($amountCoins Coins)",
                    "delta" to 0L,
                    "time" to currentTimeLabel()
                )
                val updatedHistory = (listOf(newHistoryEntry) + rawHistory).take(30)

                txn.update(
                    playerRef,
                    mapOf(
                        "withdrawRequests" to updatedRequests.take(50),
                        "history" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectWithdrawRequest(
        targetOwnerUid: String,
        targetPlayerId: String,
        requestId: Long
    ): Result<Unit> {
        val uid = targetOwnerUid.ifBlank {
            auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        val playerRef = playerDocRef(uid, targetPlayerId)
        val path = playerDocPath(uid, targetPlayerId)

        return try {
            firestore.runTransaction { txn ->
                val playerSnap = txn.get(playerRef)
                if (!playerSnap.exists()) {
                    throw IllegalStateException("Player account not found")
                }

                @Suppress("UNCHECKED_CAST")
                val rawRequests = (playerSnap.get("withdrawRequests") as? List<Map<String, Any?>>).orEmpty()
                var matchedReq: Map<String, Any?>? = null
                val updatedRequests = rawRequests.map { item ->
                    val itemId = (item["id"] as? Number)?.toLong() ?: -1L
                    val status = item["status"] as? String ?: ""
                    if (itemId == requestId && status == "PENDING" && matchedReq == null) {
                        matchedReq = item
                        item.toMutableMap().apply { put("status", "REJECTED") }
                    } else {
                        item
                    }
                }

                val req = matchedReq ?: throw IllegalStateException("Pending request not found")
                val amountCoins = (req["amountCoins"] as? Number)?.toLong() ?: 0L
                val upi = (req["upi"] as? String).orEmpty()
                val currentCoins = playerSnap.getLong("coins") ?: 0L

                @Suppress("UNCHECKED_CAST")
                val rawHistory = (playerSnap.get("history") as? List<Map<String, Any?>>).orEmpty()
                val refundEntry = mapOf(
                    "title" to "Refund ($upi Rejected)",
                    "delta" to amountCoins,
                    "time" to currentTimeLabel()
                )
                val updatedHistory = (listOf(refundEntry) + rawHistory).take(30)

                txn.update(
                    playerRef,
                    mapOf(
                        "coins" to (currentCoins + amountCoins),
                        "withdrawRequests" to updatedRequests.take(50),
                        "history" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setPlayerBlocked(
        targetOwnerUid: String,
        playerId: String,
        blocked: Boolean
    ): Result<Unit> {
        val uid = targetOwnerUid.ifBlank {
            auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        val path = playerDocPath(uid, playerId)
        return try {
            playerDocRef(uid, playerId).update(
                mapOf(
                    "blocked" to blocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlayer(targetOwnerUid: String, playerId: String): Result<Unit> {
        val uid = targetOwnerUid.ifBlank {
            auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        val path = playerDocPath(uid, playerId)
        return try {
            playerDocRef(uid, playerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDownloadTask(
        mobile: String,
        userName: String,
        screenshotDataUrl: String
    ): Result<DownloadTaskSubmission> {
        return submitTaskProof(
            mobile = mobile,
            userName = userName,
            taskId = DownloadTaskSubmission.TASK_ID_APP_DOWNLOAD,
            taskTitle = DownloadTaskSubmission.TASK_TITLE_APP_DOWNLOAD,
            rewardCoins = DownloadTaskSubmission.TASK_REWARD_COINS,
            screenshotDataUrl = screenshotDataUrl
        )
    }

    suspend fun submitTaskProof(
        mobile: String,
        userName: String,
        taskId: String,
        taskTitle: String,
        rewardCoins: Long,
        screenshotDataUrl: String
    ): Result<DownloadTaskSubmission> {
        if (!mobileRegex.matches(mobile)) {
            return Result.failure(IllegalArgumentException("Invalid 10-digit mobile number"))
        }
        val cleanShot = screenshotDataUrl.trim()
        if (!cleanShot.startsWith("data:image/") || cleanShot.length > 250_000) {
            return Result.failure(IllegalArgumentException("Valid screenshot image required"))
        }
        val cleanTaskId = taskId.trim().ifEmpty { DownloadTaskSubmission.TASK_ID_APP_DOWNLOAD }.take(40)
        val cleanTaskTitle = taskTitle.trim().ifEmpty { DownloadTaskSubmission.TASK_TITLE_APP_DOWNLOAD }.take(80)
        val safeRewardCoins = rewardCoins.coerceIn(100L, 1_000_000L)

        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val playerId = "TC$mobile"
        val submissionId = "dl_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "${playerDocPath(uid, playerId)}/download_tasks/$submissionId"

        val submission = DownloadTaskSubmission(
            id = submissionId,
            ownerUid = uid,
            playerId = playerId,
            mobile = mobile,
            userName = userName.trim().ifEmpty { "Player ${mobile.takeLast(4)}" }.take(40),
            taskId = cleanTaskId,
            taskTitle = cleanTaskTitle,
            rewardCoins = safeRewardCoins,
            screenshotDataUrl = cleanShot,
            status = "PENDING"
        )

        return try {
            downloadTasksCollectionRef(uid, playerId)
                .document(submissionId)
                .set(submission.toCreateMap(uid))
                .await()
            Result.success(submission)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeTasks(
        onUpdate: (List<TapTask>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration? {
        if (auth.currentUser == null) return null
        val path = "tasks"
        return tasksCollectionRef()
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    onError(error.localizedMessage ?: "Tasks listener error")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents
                        .mapNotNull { it.toObject(TapTask::class.java)?.copy(id = it.id) }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    onUpdate(list)
                }
            }
    }

    suspend fun listTasks(): Result<List<TapTask>> {
        if (auth.currentUser == null) {
            return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        return try {
            val snap = tasksCollectionRef()
                .whereEqualTo("active", true)
                .get()
                .await()
            val list = snap.documents
                .mapNotNull { it.toObject(TapTask::class.java)?.copy(id = it.id) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "tasks")
            Result.failure(e)
        }
    }

    suspend fun createCustomTask(
        adminMobile: String,
        taskType: String,
        title: String,
        priceRupees: Long
    ): Result<TapTask> {
        val cleanMobile = adminMobile.trim()
        if (!TapTask.ADMIN_MOBILES.contains(cleanMobile)) {
            return Result.failure(IllegalArgumentException("ये सिर्फ Admin के लिए है!"))
        }
        val cleanType = when (taskType.trim().lowercase()) {
            TapTask.TASK_TYPE_SHOP -> TapTask.TASK_TYPE_SHOP
            TapTask.TASK_TYPE_MY -> TapTask.TASK_TYPE_MY
            else -> return Result.failure(IllegalArgumentException("सही Task Category चुनें!"))
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 80) {
            return Result.failure(IllegalArgumentException("Task का सही नाम डालो!"))
        }
        if (priceRupees <= 0L || priceRupees > 10_000L) {
            return Result.failure(IllegalArgumentException("पैसा ₹1 से ₹10,000 के बीच डालो!"))
        }

        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val taskId = "task_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "tasks/$taskId"
        val task = TapTask(
            id = taskId,
            taskType = cleanType,
            title = cleanTitle,
            priceRupees = priceRupees,
            rewardCoins = priceRupees * 100L,
            createdByUid = uid,
            adminMobile = cleanMobile,
            active = true
        )

        return try {
            tasksCollectionRef()
                .document(taskId)
                .set(task.toCreateMap(uid))
                .await()
            Result.success(task)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomTask(taskId: String): Result<Unit> {
        val cleanTaskId = taskId.trim()
        if (cleanTaskId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Task ID required"))
        }
        try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "tasks/$cleanTaskId"
        return try {
            tasksCollectionRef().document(cleanTaskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun listPlayerDownloadTasks(mobile: String): Result<List<DownloadTaskSubmission>> {
        if (!mobileRegex.matches(mobile)) {
            return Result.failure(IllegalArgumentException("Invalid 10-digit mobile number"))
        }
        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val playerId = "TC$mobile"
        val path = "${playerDocPath(uid, playerId)}/download_tasks"

        return try {
            val snap = downloadTasksCollectionRef(uid, playerId).get().await()
            val list = snap.documents
                .mapNotNull { it.toObject(DownloadTaskSubmission::class.java)?.copy(id = it.id) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun listAllDownloadTasks(): Result<List<DownloadTaskSubmission>> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val isBootstrappedAdmin =
            currentUser.email == BOOTSTRAPPED_ADMIN_EMAIL && currentUser.isEmailVerified

        return try {
            val snap = if (isBootstrappedAdmin) {
                firestore.collectionGroup("download_tasks").get().await()
            } else {
                val playersSnap = firestore.collection("users").document(currentUser.uid)
                    .collection("players").get().await()
                val all = ArrayList<DownloadTaskSubmission>()
                for (playerDoc in playersSnap.documents) {
                    val subSnap = playerDoc.reference.collection("download_tasks").get().await()
                    subSnap.documents.mapNotNullTo(all) {
                        it.toObject(DownloadTaskSubmission::class.java)?.copy(id = it.id)
                    }
                }
                return Result.success(all.sortedByDescending { it.createdAt?.seconds ?: 0L })
            }
            val list = snap.documents
                .mapNotNull { it.toObject(DownloadTaskSubmission::class.java)?.copy(id = it.id) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "collectionGroup(download_tasks)")
            Result.failure(e)
        }
    }

    suspend fun approveDownloadTask(
        targetOwnerUid: String,
        targetPlayerId: String,
        submissionId: String
    ): Result<Unit> {
        val uid = targetOwnerUid.ifBlank {
            auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        val playerRef = playerDocRef(uid, targetPlayerId)
        val submissionRef = downloadTasksCollectionRef(uid, targetPlayerId).document(submissionId)
        val path = "${playerDocPath(uid, targetPlayerId)}/download_tasks/$submissionId"

        return try {
            firestore.runTransaction { txn ->
                val subSnap = txn.get(submissionRef)
                val playerSnap = txn.get(playerRef)

                if (!subSnap.exists()) {
                    throw IllegalStateException("Download task submission not found")
                }
                if (!playerSnap.exists()) {
                    throw IllegalStateException("Player account not found")
                }
                val currentStatus = subSnap.getString("status") ?: ""
                if (currentStatus != "PENDING") {
                    throw IllegalStateException("Submission already processed")
                }

                val rewardCoins = (subSnap.getLong("rewardCoins") ?: DownloadTaskSubmission.TASK_REWARD_COINS)
                    .coerceAtLeast(1L)
                val taskTitle = subSnap.getString("taskTitle")
                    ?: DownloadTaskSubmission.TASK_TITLE_APP_DOWNLOAD
                val currentCoins = playerSnap.getLong("coins") ?: 0L

                @Suppress("UNCHECKED_CAST")
                val rawHistory = (playerSnap.get("history") as? List<Map<String, Any?>>).orEmpty()
                val newHistoryEntry = mapOf(
                    "title" to "$taskTitle Approved (+$rewardCoins Coins)",
                    "delta" to rewardCoins,
                    "time" to currentTimeLabel()
                )
                val updatedHistory = (listOf(newHistoryEntry) + rawHistory).take(30)

                txn.update(
                    submissionRef,
                    mapOf(
                        "status" to "APPROVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.update(
                    playerRef,
                    mapOf(
                        "coins" to (currentCoins + rewardCoins),
                        "history" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectDownloadTask(
        targetOwnerUid: String,
        targetPlayerId: String,
        submissionId: String
    ): Result<Unit> {
        val uid = targetOwnerUid.ifBlank {
            auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        }
        val playerRef = playerDocRef(uid, targetPlayerId)
        val submissionRef = downloadTasksCollectionRef(uid, targetPlayerId).document(submissionId)
        val path = "${playerDocPath(uid, targetPlayerId)}/download_tasks/$submissionId"

        return try {
            firestore.runTransaction { txn ->
                val subSnap = txn.get(submissionRef)
                val playerSnap = txn.get(playerRef)

                if (!subSnap.exists()) {
                    throw IllegalStateException("Download task submission not found")
                }
                if (!playerSnap.exists()) {
                    throw IllegalStateException("Player account not found")
                }
                val currentStatus = subSnap.getString("status") ?: ""
                if (currentStatus != "PENDING") {
                    throw IllegalStateException("Submission already processed")
                }

                val taskTitle = subSnap.getString("taskTitle")
                    ?: DownloadTaskSubmission.TASK_TITLE_APP_DOWNLOAD

                @Suppress("UNCHECKED_CAST")
                val rawHistory = (playerSnap.get("history") as? List<Map<String, Any?>>).orEmpty()
                val newHistoryEntry = mapOf(
                    "title" to "$taskTitle Rejected (Valid Screenshot Upload करें)",
                    "delta" to 0L,
                    "time" to currentTimeLabel()
                )
                val updatedHistory = (listOf(newHistoryEntry) + rawHistory).take(30)

                txn.update(
                    submissionRef,
                    mapOf(
                        "status" to "REJECTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.update(
                    playerRef,
                    mapOf(
                        "history" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun parseAccountFromJson(uid: String, mobile: String, jsonStr: String): PlayerAccount {
        val json = JSONObject(jsonStr)
        val playerId = "TC$mobile"
        val userName = json.optString("userName", "Player ${mobile.takeLast(4)}")
            .trim()
            .ifEmpty { "TapCoin Player" }
            .take(40)
        val coins = json.optLong("coins", 0L).coerceIn(0L, 1_000_000_000L)
        val totalTaps = json.optLong("totalTaps", 0L).coerceIn(0L, 1_000_000_000L)
        val blocked = json.optBoolean("blocked", false)
        val lastCheckinDay = json.optString("lastCheckinDay", "").take(20)
        val lastShareDay = json.optString("lastShareDay", "").take(20)
        val milestoneClaimed = json.optBoolean("milestoneClaimed", false)

        val withdrawRequests = jsonArrayToListOfMaps(json.optJSONArray("withdrawRequests"), maxItems = 50)
        val history = jsonArrayToListOfMaps(json.optJSONArray("history"), maxItems = 30)

        return PlayerAccount(
            id = playerId,
            ownerUid = uid,
            playerId = playerId,
            mobile = mobile,
            userName = userName,
            coins = coins,
            totalTaps = totalTaps,
            blocked = blocked,
            lastCheckinDay = lastCheckinDay,
            lastShareDay = lastShareDay,
            milestoneClaimed = milestoneClaimed,
            withdrawRequests = withdrawRequests,
            history = history
        )
    }

    private fun jsonArrayToListOfMaps(array: JSONArray?, maxItems: Int): List<Map<String, Any>> {
        if (array == null) return emptyList()
        val result = ArrayList<Map<String, Any>>(minOf(array.length(), maxItems))
        for (i in 0 until minOf(array.length(), maxItems)) {
            val obj = array.optJSONObject(i) ?: continue
            val map = LinkedHashMap<String, Any>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.opt(key)
                if (value != null && value !== JSONObject.NULL) {
                    when (value) {
                        is Number, is Boolean, is String -> map[key] = value
                        else -> map[key] = value.toString()
                    }
                }
            }
            result.add(map)
        }
        return result
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "pappulalsuthar26@gmail.com"
    }
}
