package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Base64
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DiscoveryProfile
import com.example.data.LocalUserProfile

// Sleek Interface Theme Colors (Light & Professional)
val MidnightBg = ComposeColor(0xFFF3F4F9)        // Light Slate/Gray Background
val MidnightCard = ComposeColor(0xFFFFFFFF)      // Pure White Surfaces/Cards
val AmethystNeon = ComposeColor(0xFF005AC1)      // Sleek Blue Brand Accent
val AmethystDeep = ComposeColor(0xFFE8F1FF)      // Ultra-Light Blue High-Verification Accent
val SecureGreen = ComposeColor(0xFF2D8C5B)       // Green Status Indicator (100% Secure)
val CoralPink = ComposeColor(0xFFEF4444)         // Error / Close Button Coral Red
val VerificationGold = ComposeColor(0xFFFF9500)  // Golden Trust Indicator / Star
val DarkTextSecondary = ComposeColor(0xFF64748B) // Slate-500 Text Secondary

// New specific text colors to support Light theme
val SleekTextPrimary = ComposeColor(0xFF1E293B)   // Slate-800 Text Primary
val SleekTextSecondary = ComposeColor(0xFF64748B) // Slate-500 Text Secondary
val SleekBorder = ComposeColor(0xFFDCE4F5)        // Card Border Light Blue-Gray
val SleekLightGreen = ComposeColor(0xFFE7F5ED)    // Light Green Highlight Background
val SleekTextGreen = ComposeColor(0xFF144D31)     // Deep Green Highlight Text

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeriDateAppContent(viewModel: DatingViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val localProfile by viewModel.localProfile.collectAsStateWithLifecycle()
    val matchedProfiles by viewModel.matchedProfiles.collectAsStateWithLifecycle()
    val activePartner by viewModel.activeChatPartner.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isFullyVerified = localProfile?.selfieVerified == true && 
                          localProfile?.idVerified == true && 
                          localProfile?.bioVerified == true

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (activePartner == null) {
                NavigationBar(
                    containerColor = MidnightCard,
                    tonalElevation = 8.dp,
                    modifier = Modifier.border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(SleekBorder, ComposeColor.Transparent)
                        ),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                    )
                ) {
                    val items = listOf(
                        Triple("discovery", Icons.Default.Favorite, "Discovery"),
                        Triple("console", Icons.Default.Fingerprint, "Trust Hub"),
                        Triple("chat", Icons.Default.ChatBubble, "Chats"),
                        Triple("profile", Icons.Default.Person, "My Profile")
                    )
                    items.forEach { (tabId, icon, label) ->
                        val isSelected = selectedTab == tabId
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { viewModel.selectTab(tabId) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) AmethystNeon else DarkTextSecondary
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    color = if (isSelected) AmethystNeon else DarkTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = AmethystDeep.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier.testTag("nav_tab_$tabId")
                        )
                    }
                }
            }
        },
        containerColor = MidnightBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MidnightBg)
        ) {
            when (selectedTab) {
                "discovery" -> DiscoveryScreen(viewModel, isFullyVerified)
                "console" -> VerificationConsoleScreen(viewModel)
                "chat" -> ChatListAndActiveScreen(viewModel)
                "profile" -> SelfProfileScreen(viewModel)
            }
        }
    }
}

// ---------------- DISCOVERY SCREEN ----------------
@Composable
fun DiscoveryScreen(viewModel: DatingViewModel, isUserVerified: Boolean) {
    val profiles by viewModel.discoveryProfiles.collectAsStateWithLifecycle()
    var selectedProfileForDetail by remember { mutableStateOf<DiscoveryProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top App Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "VeriDate",
                    fontSize = 28.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    color = SleekTextPrimary,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Shielded Matches",
                    fontSize = 12.sp,
                    color = AmethystNeon,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isUserVerified) SecureGreen.copy(0.15f) else CoralPink.copy(0.15f))
                    .border(
                        1.dp,
                        if (isUserVerified) SecureGreen.copy(0.4f) else CoralPink.copy(0.4f),
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clickable { viewModel.selectTab("console") },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isUserVerified) Icons.Default.VerifiedUser else Icons.Default.Warning,
                        contentDescription = "Status",
                        tint = if (isUserVerified) SecureGreen else CoralPink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isUserVerified) "100% Verified" else "Unverified Account",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUserVerified) SecureGreen else CoralPink
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (profiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    ImageFallback(
                        resId = R.drawable.img_verification_shield,
                        contentDescription = "Verification Shield",
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "All Caught Up!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Check back soon for more 100% verified, real-human profiles in your secure enclave.",
                        fontSize = 14.sp,
                        color = DarkTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val activeProfile = profiles.first()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Main profile swiper card
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(32.dp))
                        .background(MidnightCard)
                        .border(
                            width = 1.dp,
                            color = SleekBorder,
                            shape = RoundedCornerShape(32.dp)
                        )
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // 1. Profile Photo Area (Top 58%)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.58f)
                        ) {
                            // Profile Image
                            val imageResId = if (activeProfile.imageResName == "img_profile_female_1") {
                                R.drawable.img_profile_female_1
                            } else {
                                R.drawable.img_profile_male_1
                            }

                            ImageFallback(
                                resId = imageResId,
                                contentDescription = activeProfile.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (!isUserVerified) Modifier.blur(16.dp) else Modifier)
                            )

                            // Secure gradient vignette overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                ComposeColor.Transparent,
                                                ComposeColor.Black.copy(alpha = 0.4f),
                                                ComposeColor.Black.copy(alpha = 0.75f)
                                            ),
                                            startY = 100f
                                        )
                                    )
                            )

                            // Profile Name, Age and Verification Tag Overlaid on Image Bottom
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${activeProfile.name}, ${activeProfile.age}",
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ComposeColor.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(AmethystDeep)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Verified Icon",
                                                tint = AmethystNeon,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "VERIFIED",
                                                color = AmethystNeon,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "Architect • ${activeProfile.distanceKm} km away",
                                    fontSize = 13.sp,
                                    color = ComposeColor.White.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // 2. High Verification Stats (Bottom 42%)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.42f)
                                .background(MidnightCard)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Header "VERIFICATION PROFILE"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "VERIFICATION PROFILE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekTextSecondary,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(SleekBorder.copy(alpha = 0.6f))
                                )
                            }

                            // 2x1 Grid for Biometrics & ID Vetted
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Biometrics Card
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AmethystDeep.copy(alpha = 0.3f))
                                        .border(1.dp, SleekBorder, RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Fingerprint,
                                                contentDescription = "Biometrics",
                                                tint = AmethystNeon,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Biometrics",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekTextPrimary
                                            )
                                        }
                                        Text(
                                            text = "FaceID Authenticated",
                                            fontSize = 9.sp,
                                            color = SleekTextSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                // ID Vetted Card
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AmethystDeep.copy(alpha = 0.3f))
                                        .border(1.dp, SleekBorder, RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContactMail,
                                                contentDescription = "ID Vetted",
                                                tint = AmethystNeon,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "ID Vetted",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekTextPrimary
                                            )
                                        }
                                        Text(
                                            text = "Passport Checked",
                                            fontSize = 9.sp,
                                            color = SleekTextSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            // Secure Account Ribbon
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SleekLightGreen)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(SecureGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = "Security Status",
                                        tint = ComposeColor.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "100% Secure Account",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekTextGreen
                                    )
                                    Text(
                                        text = "Verified LinkedIn & Human Review",
                                        fontSize = 9.sp,
                                        color = SecureGreen,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Interaction Buttons Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Dislike Button
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MidnightCard)
                                        .border(1.dp, SleekBorder, CircleShape)
                                        .clickable { viewModel.swipe(activeProfile, false) }
                                        .testTag("swipe_pass_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Pass",
                                        tint = SleekTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                // Like Button
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(AmethystNeon)
                                        .clickable { viewModel.swipe(activeProfile, true) }
                                        .testTag("swipe_like_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Like",
                                        tint = ComposeColor.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                // Star / Superlike Button
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MidnightCard)
                                        .border(1.dp, SleekBorder, CircleShape)
                                        .clickable { viewModel.swipe(activeProfile, true) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Superlike",
                                        tint = VerificationGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Security Enclave Blur Overlay
                    if (!isUserVerified) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ComposeColor.Black.copy(0.75f))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(CoralPink.copy(0.12f))
                                        .border(2.dp, CoralPink, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = "Security Vault",
                                        tint = CoralPink,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Safe Enclave Locked",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ComposeColor.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "To preserve our 100% authentic community, profile photos and swiping are restricted until you complete live facial geometry and ID scans.",
                                    fontSize = 13.sp,
                                    color = DarkTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = { viewModel.selectTab("console") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmethystNeon,
                                        contentColor = MidnightBg
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "Unlock Secure Hub",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Interactive Profile Verification Breakdown Dialog
    selectedProfileForDetail?.let { profile ->
        Dialog(onDismissRequest = { selectedProfileForDetail = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MidnightCard)
                    .border(1.dp, AmethystNeon.copy(0.3f), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Shield",
                            tint = VerificationGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Trust Audit Report",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ComposeColor.White
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Technical verification metrics for ${profile.name}",
                        fontSize = 12.sp,
                        color = DarkTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Metric 1: Biometric Pose Selfie Check
                    AuditMetricRow(
                        title = "Liveness Face Pose Scan",
                        percentage = profile.selfieMatchPct,
                        details = "Verified biometric facial geometry matching pose checks with 99%+ algorithmic accuracy.",
                        iconColor = SecureGreen
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Metric 2: Government ID Match
                    AuditMetricRow(
                        title = "Document Authenticity Scan",
                        percentage = profile.idMatchPct,
                        details = "Government-issued passport/ID scan matching optical OCR name checks and watermark verification.",
                        iconColor = SecureGreen
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Metric 3: AI Bio Quality Audit
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightBg)
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Check",
                                tint = SecureGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Profile Content Security Check",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ComposeColor.White
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = profile.bioScanStatus,
                            fontSize = 12.sp,
                            color = SecureGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Full AI scan completed to confirm botanical-free, real-human text and bot signature isolation.",
                            fontSize = 11.sp,
                            color = DarkTextSecondary,
                            lineHeight = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { selectedProfileForDetail = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmethystNeon,
                            contentColor = MidnightBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Close Audit Report", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AuditMetricRow(title: String, percentage: Double, details: String, iconColor: ComposeColor) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MidnightBg)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Check",
                    tint = iconColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ComposeColor.White
                )
            }
            Text(
                text = "$percentage%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = iconColor
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = (percentage / 100.0).toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = iconColor,
            trackColor = iconColor.copy(0.15f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = details,
            fontSize = 11.sp,
            color = DarkTextSecondary,
            lineHeight = 15.sp
        )
    }
}


// ---------------- VERIFICATION CONSOLE / TRUST HUB ----------------
@Composable
fun VerificationConsoleScreen(viewModel: DatingViewModel) {
    val localProfile by viewModel.localProfile.collectAsStateWithLifecycle()
    val isVerifyingSelfie by viewModel.isVerifyingSelfie.collectAsStateWithLifecycle()
    val isScanningID by viewModel.isScanningID.collectAsStateWithLifecycle()
    val isAuditingBio by viewModel.isAuditingBio.collectAsStateWithLifecycle()
    
    val selfieResult by viewModel.selfieResult.collectAsStateWithLifecycle()
    val idResult by viewModel.idResult.collectAsStateWithLifecycle()
    val bioResult by viewModel.bioResult.collectAsStateWithLifecycle()
    val poseInstruction by viewModel.poseInstruction.collectAsStateWithLifecycle()

    var activeModal by remember { mutableStateOf<String?>(null) } // selfie, id, bio
    
    val profile = localProfile ?: LocalUserProfile()

    // Calculate current Trust Score percentage
    var trustScore = 15
    if (profile.selfieVerified) trustScore += 30
    if (profile.idVerified) trustScore += 30
    if (profile.bioVerified) trustScore += 25

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Biometric Trust Hub",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = SleekTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Elevate your credentials. VeriDate Safe Enclave requires absolute validation.",
                fontSize = 13.sp,
                color = DarkTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Trust Score Gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MidnightCard)
                    .border(
                        1.dp,
                        SleekBorder,
                        RoundedCornerShape(24.dp)
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Current Trust Score",
                        fontSize = 14.sp,
                        color = DarkTextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$trustScore%",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Black,
                            color = if (trustScore == 100) SecureGreen else AmethystNeon
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Authentic",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (trustScore == 100) SecureGreen else AmethystNeon,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = trustScore.toFloat() / 100f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (trustScore == 100) SecureGreen else AmethystNeon,
                        trackColor = MidnightBg
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (trustScore == 100) 
                            "✓ Complete. Your profile is broadcasted with a verified gold check in the enclave." 
                            else "Complete all stages to reveal, swipe, and chat safely with other verified singles.",
                        fontSize = 12.sp,
                        color = if (trustScore == 100) SecureGreen else DarkTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Three-Step Verification Protocol",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SleekTextPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                textAlign = TextAlign.Start
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        // STEP 1: Biometric Face Pose Scan
        item {
            ConsoleStepCard(
                title = "Stage 1: Liveness Facial Scan",
                description = "Replicate a live randomized pose to verify face geometry against bot software spoofing.",
                verified = profile.selfieVerified,
                actionLabel = if (profile.selfieVerified) "Re-Scan Face" else "Capture Pose selfie",
                badgeText = "Selfie Match Check",
                onAction = {
                    viewModel.generateRandomPose()
                    activeModal = "selfie"
                },
                testTag = "stage_facial_scan"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // STEP 2: Govt ID Scan
        item {
            ConsoleStepCard(
                title = "Stage 2: Document Authenticity Scanner",
                description = "Securely check passport, driver's license or national ID against OCR database logs.",
                verified = profile.idVerified,
                actionLabel = if (profile.idVerified) "Re-Scan Document" else "Scan Gov Document",
                badgeText = "Identity Verification",
                onAction = { activeModal = "id" },
                testTag = "stage_id_scan"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // STEP 3: Profile AI Auditor (Bio check)
        item {
            ConsoleStepCard(
                title = "Stage 3: AI Linguistic Profile Audit",
                description = "Our server-side LLM engine checks your self-description, age and flags bot signatures or links.",
                verified = profile.bioVerified,
                actionLabel = if (profile.bioVerified) "Re-Audit Profile Text" else "Analyze Bio Text",
                badgeText = "Spam & Bot Shield",
                onAction = { activeModal = "bio" },
                testTag = "stage_bio_audit"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Dev tools - reset verification
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { viewModel.resetSelfVerification() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ComposeColor.White.copy(0.08f),
                    contentColor = CoralPink
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .testTag("reset_trust_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Reset Verification Credentials", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // MODAL POPUPS FOR SCANS
    if (activeModal == "selfie") {
        SelfieVerificationDialog(
            viewModel = viewModel,
            poseInstruction = poseInstruction,
            isVerifying = isVerifyingSelfie,
            selfieResult = selfieResult,
            onDismiss = { activeModal = null }
        )
    }

    if (activeModal == "id") {
        IDVerificationDialog(
            viewModel = viewModel,
            isScanning = isScanningID,
            idResult = idResult,
            onDismiss = { activeModal = null }
        )
    }

    if (activeModal == "bio") {
        Dialog(onDismissRequest = { activeModal = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MidnightCard)
                    .border(1.dp, AmethystNeon.copy(0.3f), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                var editName by remember { mutableStateOf(profile.name) }
                var editAgeStr by remember { mutableStateOf(profile.age.toString()) }
                var editBio by remember { mutableStateOf(profile.bio) }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "AI Linguistics Audit",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComposeColor.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Server-Side Gemini LLM Validation",
                        fontSize = 11.sp,
                        color = DarkTextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Dating Profile Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audit_name_input"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MidnightBg,
                            unfocusedContainerColor = MidnightBg,
                            focusedTextColor = ComposeColor.White,
                            unfocusedTextColor = ComposeColor.White,
                            focusedIndicatorColor = AmethystNeon
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = editAgeStr,
                        onValueChange = { editAgeStr = it },
                        label = { Text("Dating Profile Age") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audit_age_input"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MidnightBg,
                            unfocusedContainerColor = MidnightBg,
                            focusedTextColor = ComposeColor.White,
                            unfocusedTextColor = ComposeColor.White,
                            focusedIndicatorColor = AmethystNeon
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = editBio,
                        onValueChange = { editBio = it },
                        label = { Text("Self-Description Bio") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("audit_bio_input"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MidnightBg,
                            unfocusedContainerColor = MidnightBg,
                            focusedTextColor = ComposeColor.White,
                            unfocusedTextColor = ComposeColor.White,
                            focusedIndicatorColor = AmethystNeon
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isAuditingBio) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(
                                color = AmethystNeon,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Linguistic bot scan in progress...",
                                fontSize = 11.sp,
                                color = AmethystNeon
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    } else if (bioResult != null) {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MidnightBg)
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (bioResult!!.isApproved) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = "Status",
                                    tint = if (bioResult!!.isApproved) SecureGreen else CoralPink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (bioResult!!.isApproved) "Audit Passed! Score: ${bioResult!!.trustRating}%" else "Audit Failed! Score: ${bioResult!!.trustRating}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bioResult!!.isApproved) SecureGreen else CoralPink
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = bioResult!!.feedback,
                                fontSize = 11.sp,
                                color = DarkTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { activeModal = null },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ComposeColor.White.copy(0.08f),
                                contentColor = ComposeColor.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(text = "Close", fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                val age = editAgeStr.toIntOrNull() ?: 24
                                viewModel.executeBioAudit(editName, age, editBio)
                            },
                            enabled = !isAuditingBio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmethystNeon,
                                contentColor = MidnightBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("bio_audit_trigger")
                        ) {
                            Text(
                                text = "Run AI Audit",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleStepCard(
    title: String,
    description: String,
    verified: Boolean,
    actionLabel: String,
    badgeText: String,
    onAction: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MidnightCard)
            .border(
                1.dp,
                if (verified) SecureGreen.copy(0.4f) else SleekBorder,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
            .testTag(testTag)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(AmethystDeep.copy(alpha = 0.3f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmethystNeon
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (verified) SecureGreen.copy(0.15f) else VerificationGold.copy(0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (verified) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = "Verified status",
                            tint = if (verified) SecureGreen else VerificationGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (verified) "VERIFIED" else "PENDING",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (verified) SecureGreen else VerificationGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SleekTextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                fontSize = 12.sp,
                color = DarkTextSecondary,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (verified) SecureGreen.copy(0.15f) else AmethystNeon,
                    contentColor = if (verified) SecureGreen else MidnightBg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTag}_action_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (verified) Icons.Default.CheckCircle else Icons.Default.Fingerprint,
                        contentDescription = "Trigger",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}


// ---------------- CHAT LIST AND ACTIVE CHAT SCREEN ----------------
@Composable
fun ChatListAndActiveScreen(viewModel: DatingViewModel) {
    val activePartner by viewModel.activeChatPartner.collectAsStateWithLifecycle()

    if (activePartner != null) {
        ActiveChatScreen(viewModel, activePartner!!)
    } else {
        ChatListScreen(viewModel)
    }
}

@Composable
fun ChatListScreen(viewModel: DatingViewModel) {
    val matches by viewModel.matchedProfiles.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Enclave Channels",
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            color = SleekTextPrimary
        )
        Text(
            text = "Encrypted communication channels with fully validated profiles.",
            fontSize = 12.sp,
            color = DarkTextSecondary,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (matches.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ChatBubble,
                        contentDescription = "No Chats",
                        tint = AmethystNeon.copy(0.3f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Secure Connections Yet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Once you match with other 100% verified users, your encrypted communication channels will unlock here.",
                        fontSize = 12.sp,
                        color = DarkTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(matches) { match ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MidnightCard)
                            .border(1.dp, SleekBorder, RoundedCornerShape(16.dp))
                            .clickable { viewModel.openChat(match) }
                            .padding(14.dp)
                            .testTag("chat_channel_${match.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val imageResId = if (match.imageResName == "img_profile_female_1") {
                            R.drawable.img_profile_female_1
                        } else {
                            R.drawable.img_profile_male_1
                        }

                        Box(modifier = Modifier.size(56.dp)) {
                            ImageFallback(
                                resId = imageResId,
                                contentDescription = match.name,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                            // Glowing secure dot
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(SecureGreen)
                                    .border(2.dp, MidnightCard, CircleShape)
                                    .align(Alignment.BottomEnd)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = match.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekTextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = "Fully verified status",
                                    tint = VerificationGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Channel encryption key confirmed • Active",
                                fontSize = 11.sp,
                                color = SecureGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Open",
                            tint = DarkTextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .offset(x = 4.dp)
                                .clickable { viewModel.openChat(match) }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun ActiveChatScreen(viewModel: DatingViewModel, partner: DiscoveryProfile) {
    val messages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    var userMessageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Scroll to the bottom whenever a new message arrives
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
    ) {
        // Chat Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightCard)
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .border(
                    width = 1.dp,
                    color = SleekBorder,
                    shape = RectangleShape
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.closeChat() },
                modifier = Modifier.testTag("chat_back_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back to matches",
                    tint = SleekTextPrimary
                )
            }

            val imageResId = if (partner.imageResName == "img_profile_female_1") {
                R.drawable.img_profile_female_1
            } else {
                R.drawable.img_profile_male_1
            }

            ImageFallback(
                resId = imageResId,
                contentDescription = partner.name,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = partner.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekTextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Verified ID check",
                        tint = VerificationGold,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(SecureGreen)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Encrypted Safe Channel",
                        fontSize = 10.sp,
                        color = SecureGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Messages Box List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            items(messages) { message ->
                if (message.isSystemMessage) {
                    // System security notice
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (message.warningLevel == "Safe") SecureGreen.copy(0.08f) 
                                else CoralPink.copy(0.08f)
                            )
                            .border(
                                1.dp,
                                if (message.warningLevel == "Safe") SecureGreen.copy(0.2f) 
                                else CoralPink.copy(0.2f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Shield Guard",
                                    tint = if (message.warningLevel == "Safe") SecureGreen else CoralPink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "VERIDATE TRUST NOTIFICATION",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (message.warningLevel == "Safe") SecureGreen else CoralPink
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = message.text,
                                fontSize = 11.sp,
                                color = DarkTextSecondary,
                                lineHeight = 15.sp
                            )
                        }
                    }
                } else {
                    val isSelf = message.senderId == "self"
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (isSelf) 16.dp else 4.dp,
                                        bottomEnd = if (isSelf) 4.dp else 16.dp
                                    )
                                )
                                .background(if (isSelf) AmethystDeep else MidnightCard)
                                .border(
                                    1.dp,
                                    if (isSelf) AmethystNeon.copy(0.25f) else SleekBorder,
                                    RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (isSelf) 16.dp else 4.dp,
                                        bottomEnd = if (isSelf) 4.dp else 16.dp
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = message.text,
                                fontSize = 14.sp,
                                color = if (isSelf) ComposeColor.White else SleekTextPrimary,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }

        // Send Controls Block
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightCard)
                .padding(12.dp)
                .imePadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val softwareKeyboardController = LocalSoftwareKeyboardController.current

            TextField(
                value = userMessageText,
                onValueChange = { userMessageText = it },
                placeholder = { Text("Send secure message...", color = DarkTextSecondary) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_text"),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MidnightBg,
                    unfocusedContainerColor = MidnightBg,
                    focusedTextColor = SleekTextPrimary,
                    unfocusedTextColor = SleekTextPrimary,
                    focusedIndicatorColor = AmethystNeon,
                    unfocusedIndicatorColor = ComposeColor.Transparent
                ),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (userMessageText.isNotBlank()) {
                            viewModel.sendChatMessage(userMessageText)
                            userMessageText = ""
                            softwareKeyboardController?.hide()
                        }
                    }
                )
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AmethystNeon)
                    .clickable {
                        if (userMessageText.isNotBlank()) {
                            viewModel.sendChatMessage(userMessageText)
                            userMessageText = ""
                            softwareKeyboardController?.hide()
                        }
                    }
                    .testTag("chat_send_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send secure message",
                    tint = MidnightBg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


// ---------------- SELF PROFILE SCREEN ----------------
@Composable
fun SelfProfileScreen(viewModel: DatingViewModel) {
    val localProfile by viewModel.localProfile.collectAsStateWithLifecycle()
    val isAuditingBio by viewModel.isAuditingBio.collectAsStateWithLifecycle()
    val bioResult by viewModel.bioResult.collectAsStateWithLifecycle()

    val profile = localProfile ?: LocalUserProfile()

    var editMode by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf(profile.name) }
    var inputAge by remember { mutableStateOf(profile.age.toString()) }
    var inputBio by remember { mutableStateOf(profile.bio) }

    // Synchronize inputs when profile loads
    LaunchedEffect(profile) {
        if (!editMode) {
            inputName = profile.name
            inputAge = profile.age.toString()
            inputBio = profile.bio
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = "Secure Profile",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = ComposeColor.White
            )
            Text(
                text = "Review your cryptographic trust state and credentials.",
                fontSize = 12.sp,
                color = DarkTextSecondary,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // User Photo & Trust Seal Ring
            Box(
                modifier = Modifier.size(110.dp),
                contentAlignment = Alignment.Center
            ) {
                // Glow trust border
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    if (profile.selfieVerified) SecureGreen else CoralPink,
                                    if (profile.idVerified) SecureGreen else AmethystNeon,
                                    if (profile.bioVerified) SecureGreen else VerificationGold
                                )
                            )
                        )
                )

                // Avatar Frame Mockup
                Box(
                    modifier = Modifier
                        .size(102.dp)
                        .clip(CircleShape)
                        .background(MidnightCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profile Pic",
                        tint = AmethystNeon.copy(0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Small Shield Seal Icon Overlay
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(VerificationGold)
                        .align(Alignment.BottomEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Fully verified",
                        tint = MidnightBg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // User Info
            if (!editMode) {
                Text(
                    text = "${profile.name.ifEmpty { "Alex Mercer" }}, ${profile.age}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = ComposeColor.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = profile.bio.ifEmpty { "Your self-description will show up here." },
                    fontSize = 13.sp,
                    color = DarkTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { editMode = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmethystNeon,
                        contentColor = MidnightBg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("edit_profile_mode_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Modify Details", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            } else {
                // Edit Textfields
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MidnightCard)
                        .padding(16.dp)
                ) {
                    TextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_name"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MidnightBg,
                            unfocusedContainerColor = MidnightBg,
                            focusedTextColor = ComposeColor.White,
                            unfocusedTextColor = ComposeColor.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = inputAge,
                        onValueChange = { inputAge = it },
                        label = { Text("Age") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_age"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MidnightBg,
                            unfocusedContainerColor = MidnightBg,
                            focusedTextColor = ComposeColor.White,
                            unfocusedTextColor = ComposeColor.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = inputBio,
                        onValueChange = { inputBio = it },
                        label = { Text("Bio") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("profile_edit_bio"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MidnightBg,
                            unfocusedContainerColor = MidnightBg,
                            focusedTextColor = ComposeColor.White,
                            unfocusedTextColor = ComposeColor.White
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isAuditingBio) {
                        CircularProgressIndicator(
                            color = AmethystNeon,
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { editMode = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ComposeColor.White.copy(0.08f),
                                contentColor = ComposeColor.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        ) {
                            Text("Cancel", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val age = inputAge.toIntOrNull() ?: 24
                                viewModel.executeBioAudit(inputName, age, inputBio)
                                editMode = false
                            },
                            enabled = !isAuditingBio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmethystNeon,
                                contentColor = MidnightBg
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("profile_edit_save")
                        ) {
                            Text("Save & AI Audit", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Trust credentials card
            Text(
                text = "Cryptographic Trust Audit Checklist",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ComposeColor.White,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            Spacer(modifier = Modifier.height(12.dp))

            CredentialAuditRow(
                title = "Facial Geometry Matching State",
                verified = profile.selfieVerified,
                desc = if (profile.selfieVerified) "✓ Biometric liveness scan matches pose: '${profile.selfiePoseChecked}'" else "⚠ Outstanding selfie liveness scan required"
            )

            Spacer(modifier = Modifier.height(12.dp))

            CredentialAuditRow(
                title = "National Identity Record Matching",
                verified = profile.idVerified,
                desc = if (profile.idVerified) "✓ Document '${profile.idDocType}' verified, OCR name checks matched" else "⚠ Government ID document validation outstanding"
            )

            Spacer(modifier = Modifier.height(12.dp))

            CredentialAuditRow(
                title = "AI Text Linguistic Validation Check",
                verified = profile.bioVerified,
                desc = if (profile.bioVerified) "✓ Bio approved with Trust Rating: ${profile.bioTrustRating}%" else "⚠ AI text linguistics validation audit required"
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ZimPayments Premium Section
            var showPaymentsDialog by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (profile.premiumActive) SecureGreen.copy(0.4f) else VerificationGold.copy(0.4f), RoundedCornerShape(16.dp))
                    .testTag("premium_status_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MidnightCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (profile.premiumActive) Icons.Default.Verified else Icons.Default.Stars,
                                contentDescription = "Premium Badge",
                                tint = if (profile.premiumActive) SecureGreen else VerificationGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Enclave Gold Membership",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekTextPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (profile.premiumActive) SecureGreen.copy(0.12f) else VerificationGold.copy(0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (profile.premiumActive) "ACTIVE" else "LOCKED",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (profile.premiumActive) SecureGreen else VerificationGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (profile.premiumActive)
                            "✓ Complete access unlocked. You are verified to chat without restrictions with fully encrypted channels."
                            else "Upgrade to premium to unlock secure enclave matches and full verified communication lines. Pay securely using localized Zimbabwe methods.",
                        fontSize = 11.sp,
                        color = SleekTextPrimary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!profile.premiumActive) {
                        Button(
                            onClick = { showPaymentsDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VerificationGold,
                                contentColor = MidnightBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("upgrade_premium_btn")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Payment,
                                    contentDescription = "ZimPayments Icon",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Upgrade with ZimPayments",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { viewModel.deactivatePremium() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralPink.copy(0.1f),
                                contentColor = CoralPink
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("deactivate_premium_btn")
                        ) {
                            Text(
                                text = "Downgrade Profile",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            if (showPaymentsDialog) {
                ZimPaymentsDialog(
                    viewModel = viewModel,
                    onDismiss = { showPaymentsDialog = false }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun CredentialAuditRow(title: String, verified: Boolean, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MidnightCard)
            .border(
                1.dp,
                if (verified) SecureGreen.copy(0.12f) else CoralPink.copy(0.12f),
                RoundedCornerShape(12.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (verified) SecureGreen.copy(0.1f) else CoralPink.copy(0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (verified) Icons.Default.VerifiedUser else Icons.Default.Lock,
                contentDescription = null,
                tint = if (verified) SecureGreen else CoralPink,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ComposeColor.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 11.sp,
                color = DarkTextSecondary,
                lineHeight = 15.sp
            )
        }
    }
}

// ---------------- IMAGE FALLBACK RESOURCE DRAWER ----------------
@Composable
fun ImageFallback(resId: Int, contentDescription: String, modifier: Modifier) {
    // Standard local drawable loader
    Box(
        modifier = modifier.background(MidnightCard),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}
