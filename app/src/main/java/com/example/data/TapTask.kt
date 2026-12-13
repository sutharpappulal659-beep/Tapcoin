package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class TapTask(
    @DocumentId val id: String = "",
    val taskType: String = TASK_TYPE_MY,
    val title: String = "",
    val priceRupees: Long = 10L,
    val rewardCoins: Long = 1000L,
    val createdByUid: String = "",
    val adminMobile: String = ADMIN_MOBILE,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val cleanType = if (taskType == TASK_TYPE_SHOP) TASK_TYPE_SHOP else TASK_TYPE_MY
        val cleanTitle = title.trim().take(80)
        val safeRupees = priceRupees.coerceIn(1L, 10_000L)
        val safeCoins = (safeRupees * 100L).coerceIn(100L, 1_000_000L)
        return mapOf<String, Any?>(
            "taskType" to cleanType,
            "title" to cleanTitle,
            "priceRupees" to safeRupees,
            "rewardCoins" to safeCoins,
            "createdByUid" to uid,
            "adminMobile" to adminMobile,
            "active" to active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun toWebJson(): JSONObject {
        val cleanType = if (taskType == TASK_TYPE_SHOP) TASK_TYPE_SHOP else TASK_TYPE_MY
        return JSONObject().apply {
            put("taskId", id)
            put("taskType", cleanType)
            put("title", title)
            put("name", title)
            put("priceRupees", priceRupees)
            put("price", priceRupees)
            put("rewardCoins", rewardCoins)
            put("active", active)
            put("createdAtSec", createdAt?.seconds ?: 0L)
        }
    }

    companion object {
        const val ADMIN_MOBILE = "9166552595"
        val ADMIN_MOBILES = setOf("9166552595", "9799671613")
        const val TASK_TYPE_MY = "my"
        const val TASK_TYPE_SHOP = "shop"
    }
}
