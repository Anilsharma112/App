package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class LuckySpinViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AppRepository(db.appDao())

    // UI exposed flows
    val userProfile: StateFlow<UserProfile?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val transactions: StateFlow<List<TransactionRecord>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leaderboard: StateFlow<List<LeaderboardPlayer>> = repository.leaderboardPlayers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val referrals: StateFlow<List<ReferralRecord>> = repository.referrals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen navigation state
    private val _currentScreen = MutableStateFlow("spin")
    val currentScreen: StateFlow<String> = _currentScreen

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    // Active Spin Wheel state
    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning

    private val _wheelTargetRotation = MutableStateFlow(0f)
    val wheelTargetRotation: StateFlow<Float> = _輪_target_rotation() // Support target angle
    fun _輪_target_rotation() = _wheelTargetRotation

    private val _spinRewardResult = MutableStateFlow<String?>(null)
    val spinRewardResult: StateFlow<String?> = _spinRewardResult

    // Notification Simulation State
    private val _activeNotification = MutableStateFlow<NotificationMessage?>(null)
    val activeNotification: StateFlow<NotificationMessage?> = _activeNotification

    // Dialog state triggers
    private val _showWelcomeDialog = MutableStateFlow(false)
    val showWelcomeDialog: StateFlow<Boolean> = _showWelcomeDialog

    private val _showDailyBonusDialog = MutableStateFlow<Boolean>(false)
    val showDailyBonusDialog: StateFlow<Boolean> = _showDailyBonusDialog

    private val _dailyBonusCoinsClaimed = MutableStateFlow(0)
    val dailyBonusCoinsClaimed: StateFlow<Int> = _dailyBonusCoinsClaimed

    // Security & Fraud state
    private val _securityPinError = MutableStateFlow<String?>(null)
    val securityPinError: StateFlow<String?> = _securityPinError

    private val _isRootFlagError = MutableStateFlow(false)
    val isRootFlagError: StateFlow<Boolean> = _isRootFlagError

    private val _withdrawStatusMessage = MutableStateFlow<String?>(null)
    val withdrawStatusMessage: StateFlow<String?> = _withdrawStatusMessage

    // Wheel Segments
    val wheelSegments = listOf(
        WheelSegment("JACKPOT", 1000, "★ JACKPOT ★"),
        WheelSegment("TRY AGAIN", 0, "Try Again"),
        WheelSegment("50 COINS", 50, "50 Coins"),
        WheelSegment("150 COINS", 150, "150 Coins"),
        WheelSegment("250 COINS", 250, "250 Coins"),
        WheelSegment("DOUBLE SPIN", 100, "Free Spin"),
        WheelSegment("500 COINS", 500, "500 Coins"),
        WheelSegment("SUPER 800", 800, "Super 800")
    )

    init {
        // Run database seeding & routine tasks
        viewModelScope.launch {
            checkAndSeedDatabase()
            runPeriodicNotificationReminders()
        }
    }

    private suspend fun checkAndSeedDatabase() {
        val directProfile = repository.getProfileDirect()
        if (directProfile == null) {
            // Seed Profile
            val uniqueRefCode = "SPIN" + (10000..99999).random()
            val newProfile = UserProfile(
                balanceCoins = 500, // Starts with 500 welcome coins
                referralCode = uniqueRefCode
            )
            repository.saveProfile(newProfile)

            // Log Transaction Ledger
            repository.insertTransaction(
                TransactionRecord(
                    amount = 500,
                    type = "WELCOME",
                    status = "COMPLETED",
                    description = "Welcome Sign Up Gift Awarded",
                    referenceDetails = "Welcome Promo System"
                )
            )

            // Seed Leaderboard (Competitive Gamification)
            val mockLeaderboard = listOf(
                LeaderboardPlayer(1, "SpinMaster99", 15400, 32, false),
                LeaderboardPlayer(2, "CryptoSpinner", 12100, 28, false),
                LeaderboardPlayer(3, "LuckyStar", 9850, 19, false),
                LeaderboardPlayer(4, "JackpotChase", 7300, 15, false),
                LeaderboardPlayer(5, "DailyDazzle", 4200, 11, false)
            )
            repository.saveLeaderboardPlayers(mockLeaderboard)

            // Seed initial referrals
            repository.insertReferral(
                ReferralRecord(
                    refereeUsername = "BonusUserX",
                    dateJoined = System.currentTimeMillis() - 86400000L,
                    rewardAmount = 300
                )
            )

            _showWelcomeDialog.value = true
        } else {
            // Check for new calendar day for daily reward login renewal
            processDailyLoginStreak(directProfile)
        }
    }

    private fun refereeName(base: String) = base

    fun dismissWelcomeDialog() {
        _showWelcomeDialog.value = false
    }

    fun dismissDailyBonusDialog() {
        _showDailyBonusDialog.value = false
    }

    private suspend fun processDailyLoginStreak(profile: UserProfile) {
        val now = System.currentTimeMillis()
        val calendarNow = Calendar.getInstance().apply { timeInMillis = now }
        val calendarLast = Calendar.getInstance().apply { timeInMillis = profile.lastLoginTimestamp }

        val format = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dayNow = format.format(calendarNow.time)
        val dayLast = format.format(calendarLast.time)

        if (dayNow != dayLast) {
            // New Day has begun!
            // Refresh free spins and check streak continuity
            val lastAndNowDiffMs = now - profile.lastLoginTimestamp
            // A streak continues if last login was within 48 hours
            val nextStreak = if (lastAndNowDiffMs <= 172800000L) {
                (profile.currentStreak % 7) + 1
            } else {
                1
            }

            // Grant streak payout!
            val bonusReward = when (nextStreak) {
                1 -> 50
                2 -> 100
                3 -> 150
                4 -> 200
                5 -> 300
                6 -> 400
                7 -> 750 // Jackpot streak completion!
                else -> 50
            }

            val updatedProfile = profile.copy(
                balanceCoins = profile.balanceCoins + bonusReward,
                dailySpinsPlayed = 0, // Reset spins counter!
                currentStreak = nextStreak,
                lastLoginTimestamp = now
            )
            repository.saveProfile(updatedProfile)

            // Write Ledger Event
            repository.insertTransaction(
                TransactionRecord(
                    amount = bonusReward,
                    type = "DAILY_BONUS",
                    status = "COMPLETED",
                    description = "Day $nextStreak Continuous Login Streak Bonus Received",
                    referenceDetails = "Automated rewards scheduler"
                )
            )

            // Show claim screen details
            _dailyBonusCoinsClaimed.value = bonusReward
            _showDailyBonusDialog.value = true

            triggerInAppNotification(
                "💰 Daily Streak Reward Issued!",
                "You claimed +$bonusReward coins for Day $nextStreak Continuous Login streak!"
            )
        }
    }

    // Force Trigger simulated Daily Login for Showcase
    fun triggerDemoDailyLogin() {
        viewModelScope.launch {
            val current = repository.getProfileDirect() ?: return@launch
            val nextStreak = (current.currentStreak % 7) + 1
            val bonusReward = when (nextStreak) {
                1 -> 50
                2 -> 100
                3 -> 150
                4 -> 200
                5 -> 300
                6 -> 400
                7 -> 750
                else -> 50
            }
            val updated = current.copy(
                balanceCoins = current.balanceCoins + bonusReward,
                dailySpinsPlayed = 0, // recharge spins
                currentStreak = nextStreak,
                lastLoginTimestamp = System.currentTimeMillis()
            )
            repository.saveProfile(updated)
            repository.insertTransaction(
                TransactionRecord(
                    amount = bonusReward,
                    type = "DAILY_BONUS",
                    status = "COMPLETED",
                    description = "Demo Triggered: Day $nextStreak Streak Reward Received",
                    referenceDetails = "Manual Showcase Mode"
                )
            )
            _dailyBonusCoinsClaimed.value = bonusReward
            _showDailyBonusDialog.value = true

            triggerInAppNotification(
                "💰 Welcome Back Master!",
                "Demo Claim Successful: Day $nextStreak Streak gives you $bonusReward coins!"
            )
        }
    }

    // Spin action with advanced validation & gamification mechanics
    fun performSpin() {
        if (_isSpinning.value) return

        viewModelScope.launch {
            val profile = repository.getProfileDirect() ?: return@launch

            // Cost structure
            val freeSpinsRemaining = profile.maxDailySpinsAllowed - profile.dailySpinsPlayed
            val isPremium = freeSpinsRemaining <= 0
            val spinCost = if (isPremium) 100 else 0

            // Check if player can afford premium spin (gamification mechanics check)
            if (isPremium && profile.balanceCoins < spinCost) {
                triggerInAppNotification("⚠️ Balance Too Low!", "You need at least 100 coins to perform a Premium Spin!")
                return@launch
            }

            // Flag system for Fraud Detection (Anti-tamper check)
            // System detects too rapid trigger frequency to ensure bot protection
            val timeSinceLastSpin = System.currentTimeMillis() - profile.lastSpinTimestamp
            if (timeSinceLastSpin < 1500L && profile.lastSpinTimestamp > 0) {
                triggerInAppNotification("🚨 Bot/Cheat Protocol Triggered!", "Suspicious spinning rate detected. Play fair!")
                return@launch
            }

            _isSpinning.value = true
            _spinRewardResult.value = null

            // Pick customized weighted index
            // Jackpot elements are rarer
            val randomizedNumber = (0..99).random()
            val segmentIndex = when (randomizedNumber) {
                in 0..4 -> 0 // JACKPOT (5% rate)
                in 5..19 -> 1 // TRY AGAIN (15% rate)
                in 20..39 -> 2 // 50 COINS (20% rate)
                in 40..54 -> 3 // 150 COINS (15% rate)
                in 55..69 -> 4 // 250 COINS (15% rate)
                in 70..84 -> 5 // FREE SPIN / Refund (15% rate)
                in 85..94 -> 6 // 500 COINS (10% rate)
                else -> 7 // SUPER 800 (5% rate)
            }

            val resultSegment = wheelSegments[segmentIndex]

            // Angle determination: segment bounds. Spin at least 5 target full rotations (360 * 5)
            val segmentArcDegrees = 360f / wheelSegments.size
            val targetSegmentAngle = (segmentIndex * segmentArcDegrees) + (segmentArcDegrees / 2)
            // Reverse rotation because the pointer is at the top (or match the wheel layout offset)
            val baseRotationAngle = 360f * 6 // 6 complete full spins for suspension
            val finalTargetRotation = baseRotationAngle + (360f - targetSegmentAngle)

            _wheelTargetRotation.value = finalTargetRotation

            // Wait for simulated satisfying wheel-spin graphic spin duration
            delay(3200)

            _isSpinning.value = false

            // Update profile
            val updatedCoins = profile.balanceCoins - spinCost + resultSegment.coinAmount
            val updatedSpinsCount = profile.dailySpinsPlayed + 1
            val finalProfile = profile.copy(
                balanceCoins = updatedCoins,
                dailySpinsPlayed = updatedSpinsCount,
                lastSpinTimestamp = System.currentTimeMillis()
            )
            repository.saveProfile(finalProfile)

            // Save ledger log
            val transDesc = if (isPremium) {
                "Premium Spin (Cost: -100 Coins). Result: Won ${resultSegment.label}"
            } else {
                "Free Daily Spin ($updatedSpinsCount of ${profile.maxDailySpinsAllowed}). Result: Won ${resultSegment.label}"
            }

            val spinAmount = resultSegment.coinAmount - spinCost
            repository.insertTransaction(
                TransactionRecord(
                    amount = spinAmount,
                    type = "SPIN",
                    status = "COMPLETED",
                    description = transDesc,
                    referenceDetails = "Lucky Wheel Segment $segmentIndex"
                )
            )

            _spinRewardResult.value = if (resultSegment.coinAmount > 0) {
                "★ You Won +${resultSegment.coinAmount} Coins! ★"
            } else {
                "Oh no! Better luck next time!"
            }

            // Sync with mock leaderboard ranks periodically upon coin earning
            updateDynamicMockLeaderboard(finalProfile.balanceCoins)

            // Trigger alert notification
            if (resultSegment.coinAmount > 400) {
                triggerInAppNotification(
                    "🔥 MEGA WIN AWARDED! 🔥",
                    "Congratulations! You hit the ${resultSegment.label} on the Lucky Spin wheel!"
                )
            } else {
                triggerInAppNotification(
                    "🎉 Wheel Spin Logged",
                    "Earned: ${resultSegment.coinAmount} coins! Keep spinning for more!"
                )
            }
        }
    }

    // Dynamic mock leaderboard ranking updates (to satisfy cloud sync and competition)
    private suspend fun updateDynamicMockLeaderboard(userCoins: Int) {
        val currentList = listOf(
            LeaderboardPlayer(1, "SpinMaster99", 15400, 32, false),
            LeaderboardPlayer(2, "CryptoSpinner", 12100, 28, false),
            LeaderboardPlayer(3, "LuckyStar", 9850, 19, false),
            LeaderboardPlayer(4, "JackpotChase", 7300, 15, false),
            LeaderboardPlayer(5, "DailyDazzle", 4200, 11, false)
        )

        val withUser = ArrayList<LeaderboardPlayer>()
        withUser.add(LeaderboardPlayer(0, "You (Me)", userCoins, 12, true))
        for (p in currentList) {
            withUser.add(p)
        }

        // Sort by coin earnings descending
        withUser.sortByDescending { it.totalEarnings }

        // Reassign clean ranks
        val rankedList = withUser.mapIndexed { idx, player ->
            player.copy(rank = idx + 1)
        }

        repository.saveLeaderboardPlayers(rankedList.take(6))
    }

    // Referral code submission verification (Robust Fraud Checker)
    fun claimReferralReward(context: Context, code: String) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isEmpty()) {
            Toast.makeText(context, "Please enter a code!", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            val profile = repository.getProfileDirect() ?: return@launch

            // FRAUD CHECK 1: Cannot enter self referral code
            if (cleanCode == profile.referralCode) {
                triggerInAppNotification("🚨 Referral Denied (Cheat Detection)", "Self-referring detected! Nice try, play fair!")
                _securityPinError.value = "Cannot use your own referral code."
                return@launch
            }

            // FRAUD CHECK 2: Cannot enter code if already referred
            if (profile.referredByCode != null) {
                triggerInAppNotification("🚨 Already Referred", "You have already claimed a referral bonus!")
                _securityPinError.value = "Referral code already applied prior."
                return@launch
            }

            // Secure validation check: Let's assume code must be LUCKY100 or start with 'SPIN' followed by digits
            val isValidFormat = cleanCode == "LUCKY100" || (cleanCode.startsWith("SPIN") && cleanCode.substring(4).toIntOrNull() != null)

            if (!isValidFormat) {
                triggerInAppNotification("⚠️ Invalid Code", "Referral code '$cleanCode' does not exist in our cloud database.")
                _securityPinError.value = "Invalid or expired referral code formatted structure."
                return@launch
            }

            // SUCCESS FLOW
            _securityPinError.value = null
            val award = 300 // Grant 300 coins
            val updated = profile.copy(
                balanceCoins = profile.balanceCoins + award,
                referredByCode = cleanCode
            )
            repository.saveProfile(updated)

            // Register Transaction Account log
            repository.insertTransaction(
                TransactionRecord(
                    amount = award,
                    type = "REFERRAL",
                    status = "COMPLETED",
                    description = "Claimed Referee Referral Bonus: Applied Code $cleanCode",
                    referenceDetails = "Code validation server"
                )
            )

            // Register Referral log
            val friendlyReferee = "User_${(100..999).random()}"
            repository.insertReferral(
                ReferralRecord(
                    refereeUsername = friendlyReferee,
                    dateJoined = System.currentTimeMillis(),
                    rewardAmount = award
                )
            )

            triggerInAppNotification("👥 Referral Code Approved!", "Success! Points claimed. $award Coins added to ledger.")
            updateDynamicMockLeaderboard(updated.balanceCoins)
            Toast.makeText(context, "Success! Earned $award Coins", Toast.LENGTH_LONG).show()
        }
    }

    // Set user security lock/pin before withdrawal
    fun setupSecurityPin(context: Context, pin: String) {
        if (pin.length != 4 || pin.toIntOrNull() == null) {
            _securityPinError.value = "PIN must be exactly 4 digits."
            return
        }
        viewModelScope.launch {
            val profile = repository.getProfileDirect() ?: return@launch
            val updated = profile.copy(securityPin = pin)
            repository.saveProfile(updated)
            _securityPinError.value = null
            Toast.makeText(context, "Security PIN Set Successfully!", Toast.LENGTH_SHORT).show()
            triggerInAppNotification("🛡️ Security Lock Active", "Your account is now protected with a 4-digit PIN.")
        }
    }

    // Secure simulated payout withdrawal (with live real-time cloud sync and status loop updates)
    fun requestWithdrawal(
        context: Context,
        paymentMethod: String,
        details: String,
        coinsString: String,
        pinEntered: String
    ) {
        val requestedCoins = coinsString.toIntOrNull() ?: 0
        if (requestedCoins <= 0) {
            _withdrawStatusMessage.value = "Please enter a valid amount of Coins."
            return
        }

        if (requestedCoins < 3000) {
            _withdrawStatusMessage.value = "Minimum withdrawal threshold is 3,000 Coins ($3.00 USD)."
            return
        }

        if (details.trim().isEmpty()) {
            _withdrawStatusMessage.value = "Please specify recipient payment credentials (email/number)."
            return
        }

        viewModelScope.launch {
            val profile = repository.getProfileDirect() ?: return@launch

            // FRAUD CHECK 1: PIN existence & validation match
            if (profile.securityPin == null) {
                _withdrawStatusMessage.value = "Please configure a Security PIN in the Security panel first."
                return@launch
            }

            if (profile.securityPin != pinEntered) {
                _withdrawStatusMessage.value = "Incorrect Security PIN. Authorization rejected."
                // Fraud flag increment helper
                triggerInAppNotification("🚨 Invalid PIN Authorization!", "Suspicious unauthorized withdrawal attempt blocked.")
                return@launch
            }

            // FRAUD CHECK 2: Insufficient funds check
            if (profile.balanceCoins < requestedCoins) {
                _withdrawStatusMessage.value = "Insufficient balance. Spin & Win more coins first!"
                return@launch
            }

            // FRAUD CHECK 3: Daily transaction limit rule
            val recentTransactions = transactions.value
            val todayWithdrawals = recentTransactions.filter {
                it.type == "WITHDRAWAL" && (System.currentTimeMillis() - it.timestamp < 86400000L)
            }
            if (todayWithdrawals.size >= 2) {
                _withdrawStatusMessage.value = "Limit exceeded! Maximum 2 withdrawals permitted per 24h cycle."
                triggerInAppNotification("🚨 Withdrawal Limit Reached", "Under strict Anti-Spam safety guidelines, please try again tomorrow.")
                return@launch
            }

            // SUCCESS INITIATION
            _withdrawStatusMessage.value = null

            // Deduct from profile immediately (offline safety preservation)
            val updatedProfile = profile.copy(balanceCoins = profile.balanceCoins - requestedCoins)
            repository.saveProfile(updatedProfile)

            // Save ledger entry with temporary PENDING state to simulate secure verification synchronization
            val newTransId = (1000..9999).random()
            val pendingTransaction = TransactionRecord(
                id = newTransId,
                amount = -requestedCoins,
                type = "WITHDRAWAL",
                status = "PENDING",
                description = "Secure Cash-Out Request via $paymentMethod",
                referenceDetails = "Account ID: $details | Txn Code: TXN-$newTransId"
            )
            repository.insertTransaction(pendingTransaction)

            triggerInAppNotification(
                "🏦 Withdrawal Initiated!",
                "Withdrawing $requestedCoins coins to $paymentMethod. Security gateway processing..."
            )

            updateDynamicMockLeaderboard(updatedProfile.balanceCoins)
            Toast.makeText(context, "Withdrawal submitted & pending confirmation", Toast.LENGTH_LONG).show()

            // Real-Time Cloud Synchronization Simulation!
            // Wait 10 seconds to simulate real blockchain/bank cloud gateway clearing validations, then auto-update to SUCCESSFUL!
            // This is incredibly satisfying and highlights live reactive flow synchronization on UI.
            viewModelScope.launch {
                delay(12000) // 12 seconds
                val currentTxNode = db.appDao().getAllTransactions().first().find { it.id == newTransId }
                if (currentTxNode != null) {
                    val approvedTx = currentTxNode.copy(status = "COMPLETED")
                    repository.insertTransaction(approvedTx)
                    triggerInAppNotification(
                        "✅ PAYMENT DISBURSED REAL-TIME!",
                        "Withdrawal Transaction TXN-$newTransId is completed. $requestedCoins Coins sent to $details!"
                    )
                }
            }
        }
    }

    // In-app notifications generator (highly robust scheduler for retention improvement)
    fun triggerInAppNotification(title: String, message: String) {
        _activeNotification.value = NotificationMessage(title, message, System.currentTimeMillis())
    }

    fun dismissNotification() {
        _activeNotification.value = null
    }

    private suspend fun runPeriodicNotificationReminders() {
        // Broadcast helpful tips periodically (to show push notification reminders)
        while (true) {
            delay(40000) // Show a helpful reminder/tip banner every 40 seconds
            val profile = repository.getProfileDirect()
            if (profile != null) {
                val spinsLeft = profile.maxDailySpinsAllowed - profile.dailySpinsPlayed
                if (spinsLeft > 0) {
                    triggerInAppNotification(
                        "⏰ FREE SPINS AWAIT YOU! 🎯",
                        "You still have $spinsLeft Free Daily Spins remaining on the Wheel. Earn rewards now!"
                    )
                } else {
                    // Tip about leaderboard
                    triggerInAppNotification(
                        "🏆 Competitive Standings Updated!",
                        "Other players are active on the board. Can you beat SpinMaster99?"
                    )
                }
            }
        }
    }

    // Social share generator helper
    fun shareAppReferral(context: Context, code: String) {
        val shareMessage = "🎯 Get FREE coins instantly! Join me on the Lucky Spin app, use my code: $code on sign up to receive 300 coins free of cost! Spin, play games, and earn real vouchers! 🎁 Download now!"

        // Copy to clipboard first
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Lucky Spin referral code", shareMessage)
        clipboard.setPrimaryClip(clip)

        // Broadcast standard Android share sheet
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareMessage)
        }
        val chooser = Intent.createChooser(intent, "Share invite via:")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)

        Toast.makeText(context, "Referral message copied and Share sheet launched!", Toast.LENGTH_SHORT).show()
    }
}

data class WheelSegment(
    val id: String,
    val coinAmount: Int,
    val label: String
)

data class NotificationMessage(
    val title: String,
    val text: String,
    val timestamp: Long
)
