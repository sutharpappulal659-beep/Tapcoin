package com.example.data

data class TaskDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val rewardCoins: Int,
    val target: Int,
    val isDailyOnly: Boolean = false
)

data class FreeRewardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val costCoins: Int,
    val badgeTag: String
)

data class SpinSlice(
    val label: String,
    val coins: Int,
    val weight: Int
)

object TapCoinCatalog {
    const val FEATURED_REFER_CODE = "TC1005"
    const val REFERRAL_BONUS_COINS = 20
    const val DAILY_REWARD_COINS = 25
    const val CHEST_TAP_COINS = 5
    const val CHEST_DAILY_TAP_LIMIT = 10
    const val AD_PLACE_COINS = 10

    // Coin to Money: 1000 Coins = ₹10 (100 Coins = ₹1)
    const val COINS_PER_RUPEE = 100
    const val COINS_PER_10_RS = 1000
    const val RUPEES_PER_1000_COINS = 10
    const val MIN_WITHDRAW_RUPEES = 10

    val addMoneyPresets = listOf(50, 100, 200, 500)
    val withdrawRupeePresets = listOf(10, 50, 100, 250)
    val paymentMethods = listOf("UPI", "PhonePe", "Google Pay", "Paytm")

    val spinSlices = listOf(
        SpinSlice("5", 5, 22),
        SpinSlice("10", 10, 20),
        SpinSlice("15", 15, 16),
        SpinSlice("25", 25, 14),
        SpinSlice("35", 35, 10),
        SpinSlice("50", 50, 8),
        SpinSlice("75", 75, 6),
        SpinSlice("100", 100, 4)
    )

    val taskDefinitions = listOf(
        TaskDefinition(
            id = "watch_ad",
            title = "Watch Ad",
            subtitle = "Watch a short sponsored demo ad to collect instant coins",
            rewardCoins = 10,
            target = 1,
            isDailyOnly = false
        ),
        TaskDefinition(
            id = "daily_checkin",
            title = "Daily Check-in",
            subtitle = "Check in once a day to keep your treasure streak alive",
            rewardCoins = 20,
            target = 1,
            isDailyOnly = true
        ),
        TaskDefinition(
            id = "share_app",
            title = "Share App",
            subtitle = "Share TapCoin with friends via WhatsApp or quick share",
            rewardCoins = 15,
            target = 1,
            isDailyOnly = false
        ),
        TaskDefinition(
            id = "invite_friend",
            title = "Invite Friend",
            subtitle = "Send your TC invite link — both earn +20 bonus coins",
            rewardCoins = 25,
            target = 1,
            isDailyOnly = false
        ),
        TaskDefinition(
            id = "play_game",
            title = "Play Game",
            subtitle = "Tap 5 golden gems in the Treasure Mini-Game to win",
            rewardCoins = 30,
            target = 5,
            isDailyOnly = false
        )
    )

    val freeRewards = listOf(
        FreeRewardItem(
            id = "golden_frame",
            title = "Golden Crown Frame",
            subtitle = "Free cosmetic vault crest • No payment required",
            costCoins = 50,
            badgeTag = "COSMETIC"
        ),
        FreeRewardItem(
            id = "lucky_chest_skin",
            title = "Royal Chest Theme",
            subtitle = "Unlock royal treasure chest badge • 100% Free",
            costCoins = 100,
            badgeTag = "THEME"
        ),
        FreeRewardItem(
            id = "treasure_pass",
            title = "VIP Treasure Hunter Pass",
            subtitle = "Digital collector pass & vault certificate • Free",
            costCoins = 200,
            badgeTag = "PASS"
        ),
        FreeRewardItem(
            id = "free_gift_voucher",
            title = "Mystery Gift Voucher",
            subtitle = "Free in-app virtual reward voucher code • No payment",
            costCoins = 500,
            badgeTag = "VOUCHER"
        )
    )
}
