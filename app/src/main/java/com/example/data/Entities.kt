package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "current_user",
    val balanceCoins: Int = 500, // Welcome coins (500 coins = $0.50 USD)
    val dailySpinsPlayed: Int = 0,
    val maxDailySpinsAllowed: Int = 8,
    val currentStreak: Int = 1,
    val lastLoginTimestamp: Long = System.currentTimeMillis(),
    val lastSpinTimestamp: Long = 0L,
    val referralCode: String = "LUCKY100",
    val referredByCode: String? = null,
    val securityPin: String? = null
)

@Entity(tableName = "transactions")
data class TransactionRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Int, // Positive for earnings, negative for withdrawals
    val type: String, // "WELLCOME", "SPIN", "DAILY_BONUS", "REFERRAL", "WITHDRAWAL"
    val timestamp: Long = System.currentTimeMillis(),
    val status: String, // "COMPLETED", "PENDING", "FAILED"
    val description: String,
    val referenceDetails: String // Description of payment or event details
)

@Entity(tableName = "leaderboard")
data class LeaderboardPlayer(
    @PrimaryKey val rank: Int,
    val username: String,
    val totalEarnings: Int,
    val spinsCount: Int,
    val isCurrentUser: Boolean = false
)

@Entity(tableName = "referrals")
data class ReferralRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val refereeUsername: String,
    val dateJoined: Long = System.currentTimeMillis(),
    val rewardAmount: Int = 300 // 300 Coins reward
)
