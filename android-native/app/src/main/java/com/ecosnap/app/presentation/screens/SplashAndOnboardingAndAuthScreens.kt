package com.ecosnap.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecosnap.app.core.theme.EcoColors
import kotlinx.coroutines.launch

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColors.PrimaryGreen),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = "EcoSnap Logo",
                        tint = EcoColors.PrimaryGreen,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "EcoSnap & Segregate",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Snap. Sort. Sustain.",
                color = EcoColors.SoftGreenBg,
                fontSize = 16.sp
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
        }
    }
}

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = listOf(
        Triple("📸", "Snap & Identify Waste", "Use on-device LiteRT AI to classify Plastic, Paper, Glass, Metal, Cardboard, Organic, Battery, and E-Waste in milliseconds."),
        Triple("🗺️", "Discover Nearby Centers", "Locate verified BBMP dry waste hubs, e-waste recyclers, and donation depots around your live GPS location."),
        Triple("🌱", "Track Your Carbon Impact", "Earn EcoPoints, maintain daily recycling streaks, unlock badges, and request door-step waste pickups.")
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onFinish) {
                Text("Skip", color = EcoColors.PrimaryGreen, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { idx ->
            val (emoji, title, desc) = pages[idx]
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(120.dp),
                    shape = CircleShape,
                    color = EcoColors.SoftGreenBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 54.sp)
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    desc,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.Center) {
                repeat(pages.size) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (pagerState.currentPage == i) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) EcoColors.PrimaryGreen else Color.LightGray)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (pagerState.currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
            ) {
                Text(
                    if (pagerState.currentPage < pages.lastIndex) "Next" else "Get Started",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onContinueAsGuest: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    var isLoginMode by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Text("← Back", color = EcoColors.PrimaryGreen)
            }
        }
        Text(
            if (isLoginMode) "Login to EcoSnap" else "Register for EcoSnap",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(20.dp))

        if (!errorMessage.isNullOrBlank()) {
            Text(errorMessage, color = EcoColors.RedError, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (!infoMessage.isNullOrBlank()) {
            Text(infoMessage, color = EcoColors.PrimaryGreen, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        }

        if (!isLoginMode) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            Button(
                onClick = {
                    if (isLoginMode) onLogin(email, password) else onRegister(email, password, name)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EcoColors.PrimaryGreen)
            ) {
                Text(if (isLoginMode) "Login" else "Register", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onContinueAsGuest,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EcoColors.TealAccent)
        ) {
            Text("Continue as Guest (Offline / Demo Mode)")
        }

        Spacer(Modifier.height(10.dp))
        TextButton(
            onClick = { isLoginMode = !isLoginMode },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(if (isLoginMode) "Need an account? Register" else "Have an account? Login")
        }

        if (isLoginMode) {
            TextButton(
                onClick = { onResetPassword(email) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Forgot Password?", color = EcoColors.TextMuted)
            }
        }
    }
}
