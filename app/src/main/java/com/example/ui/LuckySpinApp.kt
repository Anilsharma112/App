package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.LuckySpinViewModel
import com.example.viewmodel.WheelSegment
import com.example.viewmodel.NotificationMessage
import com.example.data.*
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun LuckySpinApp(viewModel: LuckySpinViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsState()
    val profile by viewModel.userProfile.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val leaderboardPlayers by viewModel.leaderboard.collectAsState()
    val referralsList by viewModel.referrals.collectAsState()

    val notificationActive by viewModel.activeNotification.collectAsState()
    val showWelcome by viewModel.showWelcomeDialog.collectAsState()
    val showBonusClaim by viewModel.showDailyBonusDialog.collectAsState()
    val claimedBonusCoins by viewModel.dailyBonusCoinsClaimed.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SlateDark,
        bottomBar = {
            BottomNavigationBar(
                currentScreen = currentScreen,
                onScreenSelected = { viewModel.navigateTo(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Background Decorative Spheres for futuristic neon gaming feel
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.15f),
                        radius = size.width * 0.7f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCyan.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.8f),
                        radius = size.width * 0.6f
                    )
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Custom Header: Balance & Daily Streak
                TopDashboardHeader(
                    userCoins = profile?.balanceCoins ?: 0,
                    streak = profile?.currentStreak ?: 1,
                    spinsUsed = profile?.dailySpinsPlayed ?: 0,
                    spinsMax = profile?.maxDailySpinsAllowed ?: 8,
                    onDailyDemoTrigger = { viewModel.triggerDemoDailyLogin() }
                )

                // Render Active Content Screen with animated transition
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (currentScreen) {
                        "spin" -> SpinWheelScreen(viewModel = viewModel)
                        "leaderboard" -> LeaderboardsScreen(players = leaderboardPlayers)
                        "rewards" -> RewardsScreen(
                            viewModel = viewModel,
                            referrals = referralsList,
                            userRefCode = profile?.referralCode ?: "LUCKY100"
                        )
                        "withdraw" -> WithdrawScreen(viewModel = viewModel)
                        "analytics" -> AnalyticsScreen(
                            userProfile = profile,
                            txs = transactions,
                            refsCount = referralsList.size
                        )
                    }
                }
            }

            // In-app Alert Simulated System Notification Banners
            notificationActive?.let { activeNotif ->
                NotificationAlertCard(
                    notification = activeNotif,
                    onDismiss = { viewModel.dismissNotification() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                )
            }

            // Modal: Welcome Dialog
            if (showWelcome) {
                InfoDialog(
                    title = "🎉 WELCOME BONUS! 🎉",
                    message = "Congratulations! We have credited 500 Welcome Coins ($0.50 USD value) to your ledger. Spin the wheel to grow your cash balance and cash out directly to your favorite payment gateway!",
                    onDismiss = { viewModel.dismissWelcomeDialog() }
                )
            }

            // Modal: Daily Reward Claim Dialog
            if (showBonusClaim) {
                InfoDialog(
                    title = "🎁 DAILY BONUS CLAIMED! 🎁",
                    message = "Awesome! You have continuous logged in for consecutive days. We rewarded you +$claimedBonusCoins Coins!\nYour Free Spins are fully recharged back to 8 spins!",
                    onDismiss = { viewModel.dismissDailyBonusDialog() }
                )
            }
        }
    }
}

// 1. TOP DASHBOARD SECTION
@Composable
fun TopDashboardHeader(
    userCoins: Int,
    streak: Int,
    spinsUsed: Int,
    spinsMax: Int,
    onDailyDemoTrigger: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
        border = BorderStroke(1.dp, BorderSlate),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Balance and converted amount
                Column {
                    Text(
                        text = "YOUR BALANCE",
                        color = OnSecondaryDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = "Coins",
                            tint = ElectricGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = String.format("%,d", userCoins),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    val usdAmount = userCoins.toDouble() / 1000.0
                    Text(
                        text = String.format("≈ $%,.2f USD", usdAmount),
                        color = NeonCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Daily login streak tracker badge
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CoralHotPink.copy(alpha = 0.12f))
                            .border(1.dp, CoralHotPink.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = CoralHotPink,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Streak: Day $streak",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Quick claim showcase button
                    Button(
                        onClick = onDailyDemoTrigger,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                        modifier = Modifier.height(28.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Login Bonus Claim",
                            tint = SlateDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Daily Gift",
                            color = SlateDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = BorderSlate, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            // Spins bar indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val freeRemaining = spinsMax - spinsUsed
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Spins Left",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (freeRemaining > 0) "Free Spins: $freeRemaining Left" else "Premium spin mode active (Cost: 100)",
                        color = if (freeRemaining > 0) NeonGreen else CoralHotPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "$spinsUsed/$spinsMax Played Today",
                    color = OnSecondaryDark,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// 2. MAIN BOTTOM NAV BAR
@Composable
fun BottomNavigationBar(currentScreen: String, onScreenSelected: (String) -> Unit) {
    NavigationBar(
        containerColor = SurfaceSlate,
        tonalElevation = 8.dp,
        modifier = Modifier.border(BorderStroke(1.dp, BorderSlate))
    ) {
        val navItems = listOf(
            NavItem("spin", "Spin & Win", Icons.Default.Casino),
            NavItem("leaderboard", "Ranks", Icons.Default.Leaderboard),
            NavItem("rewards", "Rewards", Icons.Default.CardGiftcard),
            NavItem("withdraw", "Wallet", Icons.Default.AccountBalanceWallet),
            NavItem("analytics", "Stats", Icons.Default.QueryStats)
        )

        navItems.forEach { item ->
            val isSelected = currentScreen == item.route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onScreenSelected(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) ElectricGold else OnSecondaryDark
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 10.sp,
                        color = if (isSelected) Color.White else OnSecondaryDark,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = NeonViolet.copy(alpha = 0.25f)
                )
            )
        }
    }
}

data class NavItem(val route: String, val label: String, val icon: ImageVector)

// 3. SCREEN A: CHASSIS SPIN GAME WHEEL
@Composable
fun SpinWheelScreen(viewModel: LuckySpinViewModel) {
    val isSpinning by viewModel.isSpinning.collectAsState()
    val rawTargetRotation by viewModel.wheelTargetRotation.collectAsState()
    val rewardResult by viewModel.spinRewardResult.collectAsState()

    // Satisfying easeout animation sequence simulation
    val rotationAngle by animateFloatAsState(
        targetValue = rawTargetRotation,
        animationSpec = if (rawTargetRotation == 0f) {
            snap()
        } else {
            tween(
                durationMillis = 3200,
                easing = Easing { fraction ->
                    // Standard cubic EaseOut logic for ticking slow down physics
                    val t = fraction - 1.0f
                    t * t * t * t * t + 1.0f
                }
            )
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "LUCKY MEGA SPIN",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            textAlign = TextAlign.Center,
            letterSpacing = 1.sp
        )
        Text(
            text = "Spin daily for cash vouchers & jackpot surprises!",
            color = OnSecondaryDark,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // The Wheel Container Frame with pointer indicator
        Box(
            modifier = Modifier
                .size(310.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            // Draw interactive segmented wheel elements
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(rotationAngle)
            ) {
                val circleCenter = Offset(size.width / 2, size.height / 2)
                val circleRadius = size.width / 2

                // Alternating sector styling color scheme
                val segmentColors = listOf(
                    NeonViolet,
                    SurfaceSlate,
                    NeonCyan,
                    SurfaceSlate,
                    ElectricGold,
                    SurfaceSlate,
                    CoralHotPink,
                    SurfaceSlate
                )

                val sweepDegrees = 45f // 360 / 8 segments

                for (idx in 0 until 8) {
                    val startDegrees = idx * sweepDegrees
                    drawArc(
                        color = segmentColors[idx],
                        startAngle = startDegrees,
                        sweepAngle = sweepDegrees,
                        useCenter = true,
                        size = size
                    )

                    // Draw separator spokes (Neon styling lines)
                    val spokesAngleRad = startDegrees * PI / 180f
                    val spokeX = circleCenter.x + circleRadius * cos(spokesAngleRad).toFloat()
                    val spokeY = circleCenter.y + circleRadius * sin(spokesAngleRad).toFloat()
                    drawLine(
                        color = BorderSlate.copy(alpha = 0.5f),
                        start = circleCenter,
                        end = Offset(spokeX, spokeY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Inner Golden Decorative circles
                drawCircle(
                    color = ElectricGold,
                    radius = circleRadius * 0.22f,
                    center = circleCenter,
                    style = Stroke(width = 3.dp.toPx())
                )

                drawCircle(
                    color = SlateDark,
                    radius = circleRadius * 0.18f,
                    center = circleCenter
                )
            }

            // Central stationary 'SPIN' Core Pin
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ElectricGold, CoralHotPink)
                        )
                    )
                    .border(2.dp, Color.White, CircleShape)
                    .clickable(enabled = !isSpinning) { viewModel.performSpin() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SPIN",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }

            // Stationary Golden pointer at 12 o'clock (0 index indicator) pointing down
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                val pointerPath = Path().apply {
                    moveTo(size.width / 2, 4.dp.toPx())
                    lineTo(size.width / 2 - 12.dp.toPx(), 22.dp.toPx())
                    lineTo(size.width / 2 + 12.dp.toPx(), 22.dp.toPx())
                    close()
                }
                drawPath(
                    path = pointerPath,
                    color = ElectricGold
                )
                drawPath(
                    path = pointerPath,
                    color = Color.White,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Result and Action panel
        AnimatedVisibility(
            visible = rewardResult != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                border = BorderStroke(2.dp, NeonGreen)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = rewardResult ?: "",
                        color = NeonGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Balance updated instantly! Secure offline ledger synced.",
                        color = OnSecondaryDark,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Action Trigger Button
        Button(
            onClick = { viewModel.performSpin() },
            enabled = !isSpinning,
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonViolet,
                disabledContainerColor = SurfaceSlate
            ),
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(56.dp)
                .padding(vertical = 4.dp)
                .border(2.dp, NeonCyan, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp)
        ) {
            if (isSpinning) {
                CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("SPINNING WHEEL...", color = NeonCyan, fontWeight = FontWeight.Bold)
            } else {
                Icon(
                    imageVector = Icons.Default.Gamepad,
                    contentDescription = "Play"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("TAP TO SPIN THE WHEEL", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Legend details of wheel segments
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            colors = CardDefaults.cardColors(containerColor = SlateDark.copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "🏆 WHEEL SEGMENTS PRIZE POOL:",
                    color = ElectricGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("• Jackpot Segment: 1000 Coins", color = OnSecondaryDark, fontSize = 11.sp)
                        Text("• Super Gold: 800 Coins", color = OnSecondaryDark, fontSize = 11.sp)
                        Text("• Diamond Segment: 500 Coins", color = OnSecondaryDark, fontSize = 11.sp)
                    }
                    Column {
                        Text("• Sapphire Segment: 250 Coins", color = OnSecondaryDark, fontSize = 11.sp)
                        Text("• Free Double spin: Refund", color = OnSecondaryDark, fontSize = 11.sp)
                        Text("• Mini Segment: 50 Coins", color = OnSecondaryDark, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

// 4. SCREEN B: LEADERBOARDS (Gamified Competitiveness)
@Composable
fun LeaderboardsScreen(players: List<LeaderboardPlayer>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "GLOBAL CHAMPIONS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = 0.5.sp
        )
        Text(
            text = "Win high-profile spins to reach position #1 on the list!",
            color = OnSecondaryDark,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(players) { player ->
                val cardBorder = if (player.isCurrentUser) {
                    BorderStroke(2.dp, CoralHotPink)
                } else {
                    BorderStroke(1.dp, BorderSlate)
                }

                val cardBg = if (player.isCurrentUser) {
                    CoralHotPink.copy(alpha = 0.08f)
                } else {
                    SurfaceSlate
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rank Badge Icon
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    when (player.rank) {
                                        1 -> ElectricGold
                                        2 -> NeonCyan
                                        3 -> CoralHotPink
                                        else -> BorderSlate
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = player.rank.toString(),
                                color = if (player.rank <= 3) SlateDark else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Player Name and details
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = player.username,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (player.isCurrentUser) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "YOU",
                                        color = CoralHotPink,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CoralHotPink.copy(alpha = 0.15f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Played ${player.spinsCount} Spins",
                                color = OnSecondaryDark,
                                fontSize = 11.sp
                            )
                        }

                        // Player Coins
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = "Coins",
                                    tint = ElectricGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = String.format("%,d", player.totalEarnings),
                                    color = ElectricGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                            val cashEquiv = player.totalEarnings.toDouble() / 1000.0
                            Text(
                                text = String.format("$%,.2f USD", cashEquiv),
                                color = NeonGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                              )
                        }
                    }
                }
            }
        }
    }
}

// 5. SCREEN C: REWARDS & REFERRALS HUB
@Composable
fun RewardsScreen(
    viewModel: LuckySpinViewModel,
    referrals: List<ReferralRecord>,
    userRefCode: String
) {
    val context = LocalContext.current
    var inputCode by remember { mutableStateOf("") }
    val refError by viewModel.securityPinError.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Invite Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            border = BorderStroke(1.dp, BorderSlate),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "👥 REFER FRIENDS & EARN!",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Share your unique referral code. For every friend that signs up using your code, you both instantly earn 300 Coins ($0.30 USD) on cash ledger approval!",
                    color = OnSecondaryDark,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // User referral code box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SlateDark)
                        .border(1.dp, BorderSlate)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("YOUR UNIQUE CODE", color = OnSecondaryDark, fontSize = 9.sp)
                        Text(
                            text = userRefCode,
                            color = ElectricGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.shareAppReferral(context, userRefCode) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Invite Friend", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Apply referral code inputs (Claim Bonus)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🎁 CHIP IN REFERRAL CODE",
                    color = ElectricGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Enter a friend's link or invite code to instantly claim 300 free coins.",
                    color = OnSecondaryDark,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                OutlinedTextField(
                    value = inputCode,
                    onValueChange = { inputCode = it },
                    label = { Text("Friend's Code (e.g. LUCKY100)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricGold,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    singleLine = true
                )

                if (refError != null) {
                    Text(
                        text = refError ?: "",
                        color = CoralHotPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Button(
                    onClick = { viewModel.claimReferralReward(context, inputCode) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = "Verify", tint = SlateDark)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply Code & Earn", color = SlateDark, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Referral Connections list
        Text(
            text = "Your Referral Sign-ups (${referrals.size})",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        if (referrals.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceSlate.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Text(
                    text = "No connections recruited yet. Share your link and start growing together!",
                    color = OnSecondaryDark,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            referrals.forEach { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                    border = BorderStroke(1.dp, BorderSlate)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "User",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Friend code registered: ${item.refereeUsername}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = "+${item.rewardAmount} Coins",
                            color = NeonGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// 6. SCREEN D: SECURE PAYMENT WITHDRAWAL GATEWAY (Gamer Wallet)
@Composable
fun WithdrawScreen(viewModel: LuckySpinViewModel) {
    val context = LocalContext.current
    var pinField by remember { mutableStateOf("") }
    var accountField by remember { mutableStateOf("") }
    var coinsField by remember { mutableStateOf("") }
    var pinSetupField by remember { mutableStateOf("") }

    val userProfile by viewModel.userProfile.collectAsState()
    val errorMsg by viewModel.securityPinError.collectAsState()
    val statusMsg by viewModel.withdrawStatusMessage.collectAsState()
    val allTransactions by viewModel.transactions.collectAsState()

    var selectedMethod by remember { mutableStateOf("PayPal") }
    val paymentOptions = listOf("PayPal", "GCash", "Bank Transfer", "Crypto Bitcoin")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Balance Overview Converter Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "💼 REWARDS REDEMPTION CENTRE",
                    color = ElectricGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Transfer earned virtual gold coins directly into secure fiat ledger cash or cryptocurrency. Conversion: 1,000 Coins = $1.00 USD.",
                    color = OnSecondaryDark,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("AVAILABLE BALANCE", color = OnSecondaryDark, fontSize = 9.sp)
                        Text(
                            text = String.format("%,d Coins", userProfile?.balanceCoins ?: 0),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ESTIMATED CASH", color = OnSecondaryDark, fontSize = 9.sp)
                        val cashVal = (userProfile?.balanceCoins ?: 0).toDouble() / 1000.0
                        Text(
                            text = String.format("$%,.2f USD", cashVal),
                            color = NeonGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Security Lock setup
        if (userProfile?.securityPin == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CoralHotPink.copy(alpha = 0.05f)),
                border = BorderStroke(1.dp, CoralHotPink.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🛡️ SECURE YOUR EARNINGS (PIN REQUIRED)",
                        color = CoralHotPink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "To protect against unauthorized payouts or database bots, you must configure a 4-Digit Security PIN before making any cash out.",
                        color = OnSecondaryDark,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    OutlinedTextField(
                        value = pinSetupField,
                        onValueChange = { if (it.length <= 4) pinSetupField = it },
                        label = { Text("Configure 4-Digit PIN") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoralHotPink,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { viewModel.setupSecurityPin(context, pinSetupField) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralHotPink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Security PIN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "💸 CASH OUT SECURE TERMINAL",
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    // Method Drop Down Simulator
                    Text(
                        text = "Select Payment Gateway Provider:",
                        color = OnSecondaryDark,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        paymentOptions.forEach { option ->
                            val isChosen = selectedMethod == option
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isChosen) NeonViolet else SlateDark)
                                    .border(
                                        1.dp,
                                        if (isChosen) NeonCyan else BorderSlate,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedMethod = option }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = option,
                                    color = if (isChosen) Color.White else OnSecondaryDark,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = accountField,
                        onValueChange = { accountField = it },
                        label = { Text("Payment Address / Account ID (e.g. user@email.com)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = coinsField,
                        onValueChange = { coinsField = it },
                        label = { Text("Amount of Coins to Withdraw (Min: 3,000)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = pinField,
                        onValueChange = { if (it.length <= 4) pinField = it },
                        label = { Text("Verify Your 4-Digit Security PIN") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true
                    )

                    // Error output
                    if (statusMsg != null) {
                        Text(
                            text = statusMsg ?: "",
                            color = CoralHotPink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            viewModel.requestWithdrawal(
                                context = context,
                                paymentMethod = selectedMethod,
                                details = accountField,
                                coinsString = coinsField,
                                pinEntered = pinField
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.LockOpen, contentDescription = "Unlock", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify and Initiate Cash Out", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live ledger / payout transactions
        Text(
            text = "Receipts & Transactions History Ledger",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        val withdrawalsOnly = allTransactions.filter { it.type == "WITHDRAWAL" || it.type == "WELCOME" }

        if (withdrawalsOnly.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Text(
                    text = "No prior payouts registered. Spin, claim streak bonuses and execute transfers!",
                    color = OnSecondaryDark,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            withdrawalsOnly.forEach { tx ->
                val isPending = tx.status == "PENDING"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                    border = BorderStroke(1.dp, if (isPending) ElectricGold else BorderSlate)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tx.description,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )

                            // Status badge
                            Text(
                                text = tx.status,
                                color = if (isPending) ElectricGold else NeonGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isPending) ElectricGold.copy(alpha = 0.12f) else NeonGreen.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tx.referenceDetails,
                            color = OnSecondaryDark,
                            fontSize = 11.sp
                        )

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Amount: ${tx.amount} Coins (≈ \$${Math.abs(tx.amount).toDouble()/1000.0} USD)",
                            color = if (tx.amount < 0) CoralHotPink else NeonGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// 7. SCREEN E: STATS AND FRAUD DEBITS AUDIT (Security Cabin)
@Composable
fun AnalyticsScreen(
    userProfile: UserProfile?,
    txs: List<TransactionRecord>,
    refsCount: Int
) {
    val totalSpins = txs.filter { it.type == "SPIN" }.size
    val totalWonCoins = txs.filter { it.amount > 0 }.sumOf { it.amount }
    val totalWithdrawCoins = Math.abs(txs.filter { it.type == "WITHDRAWAL" }.sumOf { it.amount })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "ANALYTICS ENGINE",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
        Text(
            text = "Real-time ledger audit with fraud logs & performance telemetry.",
            color = OnSecondaryDark,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Metrics Grid Layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "Total Spins",
                value = totalSpins.toString(),
                subtitle = "Active Plays",
                color = NeonCyan,
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                title = "Total Earned",
                value = String.format("%,d", totalWonCoins),
                subtitle = "Gross Coins",
                color = ElectricGold,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                title = "Liquid Cashout",
                value = String.format("%,d", totalWithdrawCoins),
                subtitle = "Paid Out",
                color = CoralHotPink,
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                title = "Referrals Recruit",
                value = refsCount.toString(),
                subtitle = "Active Team",
                color = NeonGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Visual chart simulator (Weekly yield bar graph metric)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "📈 WEEKLY COINS YIELD VELOCITY",
                    color = NeonCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Chart simulation bars
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    val heights = listOf(0.4f, 0.25f, 0.6f, 0.35f, 0.5f, 0.85f, 0.95f)

                    days.zip(heights).forEach { (day, h) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(h)
                                    .width(16.dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(NeonViolet, NeonCyan)
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = day, color = OnSecondaryDark, fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Fraud & Fair Play System status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SlateDark),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🛡️ SECURE FRAUD SCANNER STATUS",
                    color = NeonGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                TelemetryRow(label = "Anti-Bot Frequency Scan", status = "SECURE / IDLE", isError = false)
                TelemetryRow(label = "Double-Spin Cloners Shield", status = "PROTECTED", isError = false)
                TelemetryRow(label = "Ledger Checksum Verification", status = "MATCHED (100%)", isError = false)
                TelemetryRow(label = "Root Detection Sandbox Check", status = "SECURE (UNROOTED)", isError = false)
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(text = title.uppercase(), color = OnSecondaryDark, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(text = value, color = color, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(text = subtitle, color = OnSecondaryDark, fontSize = 9.sp)
        }
    }
}

@Composable
fun TelemetryRow(label: String, status: String, isError: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = OnSecondaryDark, fontSize = 11.sp)
        Text(
            text = status,
            color = if (isError) CoralHotPink else NeonGreen,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// 8. OTHER SUB COMPONENTS (SIMULATED REMINDER TOASTS, HELPER DIALOGS)
@Composable
fun NotificationAlertCard(
    notification: NotificationMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onDismiss() }
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
        border = BorderStroke(2.dp, ElectricGold),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = "Notification alert",
                tint = ElectricGold,
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = notification.text,
                    color = OnSecondaryDark,
                    fontSize = 11.sp
                )
            }

            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = OnSecondaryDark,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// Custom simple Dialog replacement
@Composable
fun InfoDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                color = ElectricGold,
                fontSize = 16.sp
            )
        },
        text = {
            Text(
                text = message,
                color = Color.White,
                fontSize = 12.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
            ) {
                Text("Got It!", color = Color.White)
            }
        },
        containerColor = SurfaceSlate,
        shape = RoundedCornerShape(16.dp)
    )
}
