package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class DownloadTaskSubmission(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val playerId: String = "",
    val mobile: String = "",
    val userName: String = "TapCoin Player",
    val taskId: String = TASK_ID_APP_DOWNLOAD,
    val taskTitle: String = TASK_TITLE_APP_DOWNLOAD,
    val rewardCoins: Long = TASK_REWARD_COINS,
    val screenshotDataUrl: String = "",
    val status: String = "PENDING",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val cleanName = userName.trim().ifEmpty { "TapCoin Player" }.take(40)
        return mapOf<String, Any?>(
            "ownerUid" to uid,
            "playerId" to playerId,
            "mobile" to mobile,
            "userName" to cleanName,
            "taskId" to taskId.ifBlank { TASK_ID_APP_DOWNLOAD }.take(40),
            "taskTitle" to taskTitle.ifBlank { TASK_TITLE_APP_DOWNLOAD }.take(80),
            "rewardCoins" to rewardCoins.coerceIn(100L, 1_000_000L),
            "screenshotDataUrl" to screenshotDataUrl,
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun toWebJson(): JSONObject {
        val timeText = createdAt?.toDate()?.let { date ->
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
        } ?: "Just now"
        return JSONObject().apply {
            put("submissionId", id)
            put("ownerUid", ownerUid)
            put("playerId", playerId)
            put("mobile", mobile)
            put("userName", userName)
            put("taskId", taskId)
            put("taskTitle", taskTitle)
            put("rewardCoins", rewardCoins)
            put("screenshotDataUrl", screenshotDataUrl)
            put("status", status)
            put("time", timeText)
        }
    }

    companion object {
        const val TASK_ID_APP_DOWNLOAD = "app_download_100"
        const val TASK_TITLE_APP_DOWNLOAD = "App Download करो - 100 Coin"
        const val TASK_REWARD_COINS = 100L

        const val TASK_ID_INSTAGRAM_FOLLOW = "instagram_follow_10"
        const val TASK_TITLE_INSTAGRAM_FOLLOW = "Instagram Follow करो"
        const val TASK_REWARD_INSTAGRAM_FOLLOW = 1000L

        const val TASK_ID_SHOP_KIRANA = "shop_sharma_kirana_15"
        const val TASK_TITLE_SHOP_KIRANA = "Sharma Kirana - Follow करो"
        const val TASK_REWARD_SHOP_KIRANA = 1500L
    }
}
