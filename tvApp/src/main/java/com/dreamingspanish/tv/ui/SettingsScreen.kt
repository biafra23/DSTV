package com.dreamingspanish.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.dreamingspanish.tv.ui.components.PremiumBadge
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.viewmodel.AuthSettingsViewModel
import com.dreamingspanish.tv.viewmodel.AuthStep
import org.koin.compose.viewmodel.koinViewModel
import java.util.Locale

@Composable
fun SettingsScreen(
    versionString: String,
    viewModel: AuthSettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val user = uiState.session.user

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 36.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Text(
            text = "Account & Settings",
            color = DreamingColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        // Account / Authentication Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DreamingColors.SurfaceElevated)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Dreaming Spanish Account",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            if (uiState.session.isSignedIn && user != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = user.name ?: user.username ?: "Dreaming Spanish Member",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (user.isPremium) {
                                PremiumBadge()
                            }
                        }
                        user.email?.let { email ->
                            Text(
                                text = email,
                                color = DreamingColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "Total Input: %.1f hours  •  Plan: %s",
                                user.totalInputHours,
                                if (user.isPremium) "Premium" else "Free"
                            ),
                            color = DreamingColors.OrangeBright,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = viewModel::signOut,
                        colors = ButtonDefaults.colors(
                            containerColor = DreamingColors.Danger.copy(alpha = 0.8f),
                            contentColor = Color.White,
                            focusedContainerColor = DreamingColors.Danger,
                            focusedContentColor = Color.White
                        )
                    ) {
                        Text("Sign Out")
                    }
                }
            } else {
                Text(
                    text = "Sign in with your Dreaming Spanish email using a one-time verification code to unlock Premium videos, My List, and input hour syncing.",
                    color = DreamingColors.TextSecondary,
                    fontSize = 14.sp
                )

                if (uiState.authStep == AuthStep.ENTER_EMAIL) {
                    OutlinedTextField(
                        value = uiState.emailInput,
                        onValueChange = viewModel::onEmailChanged,
                        label = { Text("Email address", color = DreamingColors.TextSecondary) },
                        placeholder = { Text("you@example.com", color = DreamingColors.TextMuted) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = DreamingColors.OrangePrimary,
                            unfocusedBorderColor = DreamingColors.SurfaceFocused,
                            focusedContainerColor = DreamingColors.Surface,
                            unfocusedContainerColor = DreamingColors.Surface
                        ),
                        modifier = Modifier.fillMaxWidth(0.65f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = viewModel::requestLoginCode,
                            enabled = !uiState.isSubmitting,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.OrangePrimary,
                                contentColor = Color.White,
                                focusedContainerColor = DreamingColors.OrangeBright,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Send Verification Code")
                        }
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(
                                color = DreamingColors.OrangePrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.height(22.dp).width(22.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Enter the verification code emailed to ${uiState.emailInput}",
                        color = DreamingColors.OrangeBright,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = uiState.codeInput,
                        onValueChange = { raw ->
                            viewModel.onCodeChanged(raw.filter { it.isDigit() }.take(8))
                        },
                        label = { Text("Verification code", color = DreamingColors.TextSecondary) },
                        placeholder = { Text("1234", color = DreamingColors.TextMuted) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = DreamingColors.OrangePrimary,
                            unfocusedBorderColor = DreamingColors.SurfaceFocused,
                            focusedContainerColor = DreamingColors.Surface,
                            unfocusedContainerColor = DreamingColors.Surface
                        ),
                        modifier = Modifier.fillMaxWidth(0.35f)
                    )

                    // TV D-pad quick number pad (0-9 + backspace + clear)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").forEach { digit ->
                            Button(
                                onClick = {
                                    if (uiState.codeInput.length < 8) {
                                        viewModel.onCodeChanged(uiState.codeInput + digit)
                                    }
                                },
                                colors = ButtonDefaults.colors(
                                    containerColor = DreamingColors.Surface,
                                    contentColor = Color.White,
                                    focusedContainerColor = DreamingColors.OrangePrimary,
                                    focusedContentColor = Color.White
                                )
                            ) {
                                Text(digit, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                if (uiState.codeInput.isNotEmpty()) {
                                    viewModel.onCodeChanged(uiState.codeInput.dropLast(1))
                                }
                            },
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.Surface,
                                contentColor = DreamingColors.TextSecondary,
                                focusedContainerColor = DreamingColors.Danger,
                                focusedContentColor = Color.White
                            )
                        ) {
                            Text("⌫")
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = viewModel::verifyLoginCode,
                            enabled = !uiState.isSubmitting,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.OrangePrimary,
                                contentColor = Color.White,
                                focusedContainerColor = DreamingColors.OrangeBright,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Verify & Sign In")
                        }
                        Button(
                            onClick = viewModel::requestLoginCode,
                            enabled = !uiState.isSubmitting,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.Surface,
                                contentColor = Color.White,
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Resend Code")
                        }
                        Button(
                            onClick = viewModel::backToEmailStep,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.Surface,
                                contentColor = DreamingColors.TextSecondary,
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Change Email")
                        }
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(
                                color = DreamingColors.OrangePrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.height(22.dp).width(22.dp)
                            )
                        }
                    }
                }
            }

            uiState.statusMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DreamingColors.TealAccent.copy(alpha = 0.18f))
                        .padding(12.dp)
                ) {
                    Text(text = msg, color = DreamingColors.TealAccent, fontSize = 14.sp)
                }
            }

            uiState.errorMessage?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DreamingColors.Danger.copy(alpha = 0.18f))
                        .padding(12.dp)
                ) {
                    Text(text = err, color = DreamingColors.Danger, fontSize = 14.sp)
                }
            }
        }

        // Language Catalog Selection
        if (uiState.availableLanguages.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DreamingColors.SurfaceElevated)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Preferences",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Learning Language",
                        color = DreamingColors.TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.availableLanguages.forEach { lang ->
                            TvFilterChip(
                                label = lang.name,
                                selected = uiState.activeLanguage.equals(lang.code, ignoreCase = true),
                                onClick = { viewModel.selectLanguage(lang.code) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Show Subtitles",
                            color = DreamingColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Display Spanish subtitles if available (Not recommended for immersion)",
                            color = DreamingColors.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                    TvFilterChip(
                        label = if (uiState.showSubtitles) "ON" else "OFF",
                        selected = uiState.showSubtitles,
                        onClick = { viewModel.setShowSubtitles(!uiState.showSubtitles) }
                    )
                }
            }
        }

        // Storage & About
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DreamingColors.SurfaceElevated)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Storage & About",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Dreaming Spanish TV",
                        color = DreamingColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = versionString,
                        color = DreamingColors.TextMuted,
                        fontSize = 13.sp
                    )
                }
                Button(
                    onClick = viewModel::clearLocalHistory,
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.Surface,
                        contentColor = Color.White,
                        focusedContainerColor = DreamingColors.OrangePrimary,
                        focusedContentColor = Color.White
                    )
                ) {
                    Text("Clear Local Watch Cache")
                }
            }
        }
    }
}
