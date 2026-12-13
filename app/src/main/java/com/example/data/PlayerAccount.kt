package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class PlayerAccount(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val playerId: String = "",
    val mobile: String = "",
    val userName: String = "TapCoin Player",
    val coins: Long = 0L,
    val totalTaps: Long = 0L,
    val blocked: Boolean = false,
    val lastCheckinDay: String = "",
    val lastShareDay: String = "",
    val milestoneClaimed: Boolean = false,
    val withdrawRequests: List<Map<String, Any>> = emptyList(),
    val history: List<Map<String, Any>> = emptyList(),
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
            "coins" to coins.coerceIn(0L, 1_000_000_000L),
            "totalTaps" to totalTaps.coerceIn(0L, 1_000_000_000L),
            "blocked" to false,
            "lastCheckinDay" to lastCheckinDay.take(20),
            "lastShareDay" to lastShareDay.take(20),
            "milestoneClaimed" to milestoneClaimed,
            "withdrawRequests" to withdrawRequests.take(50),
            "history" to history.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun toUpdateMap(): Map<String, Any> {
        val cleanName = userName.trim().ifEmpty { "TapCoin Player" }.take(40)
        return mapOf<String, Any?>(
            "userName" to cleanName,
            "coins" to coins.coerceIn(0L, 1_000_000_000L),
            "totalTaps" to totalTaps.coerceIn(0L, 1_000_000_000L),
            "lastCheckinDay" to lastCheckinDay.take(20),
            "lastShareDay" to lastShareDay.take(20),
            "milestoneClaimed" to milestoneClaimed,
            "withdrawRequests" to withdrawRequests.take(50),
            "history" to history.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun toWebJson(): JSONObject {
        return JSONObject().apply {
            put("ownerUid", ownerUid)
            put("playerId", playerId)
            put("mobile", mobile)
            put("userName", userName)
            put("coins", coins)
            put("totalTaps", totalTaps)
            put("blocked", blocked)
            put("lastCheckinDay", lastCheckinDay)
            put("lastShareDay", lastShareDay)
            put("milestoneClaimed", milestoneClaimed)
            put("withdrawRequests", JSONArray(withdrawRequests.map { JSONObject(it) }))
            put("history", JSONArray(history.map { JSONObject(it) }))
        }
    }
}
