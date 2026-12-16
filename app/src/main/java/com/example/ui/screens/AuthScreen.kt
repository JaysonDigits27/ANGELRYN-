package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import com.example.data.APP_TAGLINE
import com.example.data.BRAND_IDENTITY
import com.example.data.DeveloperProfile
import com.example.data.FOUNDER_DISPLAY_CREDIT
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PureWhite

@Composable
fun AngelrynLogoEmblem(sizeDp: Int = 84) {
    Surface(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(LiteraryGold, LavenderAccent)),
                shape = RoundedCornerShape((sizeDp * 0.28f).dp)
            ),
        color = DeepNavy,
        shadowElevation = 6.dp
    ) {
        AsyncImage(
            model = R.drawable.img_angelryn_icon_fg,
            contentDescription = "ANGELRYN official logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGuidelines by remember { mutableStateOf(false) }
    var showDeveloperProfile by remember { mutableStateOf(false) }

    if (showDeveloperProfile) {
        BackHandler { showDeveloperProfile = false }
        DeveloperProfileScreen(
            developerProfile = DeveloperProfile(),
            privateDetails = null,
            isDeveloperOwner = false,
            onBack = { showDeveloperProfile = false }
        )
        return
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(750L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepNavy, Color(0xFF1A2954), Color(0xFF282056))
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_literary_banner,
                    contentDescription = "ANGELRYN literary illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 36.dp)
                        .height(185.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                AngelrynLogoEmblem(sizeDp = 82)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LavenderAccent.copy(alpha = 0.24f)
            ) {
                Text(
                    text = "$BRAND_IDENTITY  •  SOCIAL POETRY & LITERATURE",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFDCD3FF),
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "ANGELRYN",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                letterSpacing = 3.sp,
                color = PureWhite
            )

            Text(
                text = APP_TAGLINE,
                fontFamily = LoraSerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 16.sp,
                color = Color(0xFFD8CEFF)
            )

            Spacer(modifier = Modifier.height(22.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Enter the Literary Community",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Sign in with your Google account to share poems, publish books, design quote cards, watch spoken-word videos, and connect with writers worldwide.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    GoogleSignInButton(
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = { msg -> errorMessage = msg }
                    )

                    errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        TextButton(onClick = { showGuidelines = true }) {
                            Text("Community Guidelines & Copyright Charter")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Publisher & Founder: $FOUNDER_DISPLAY_CREDIT",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7BEDB),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showGuidelines) {
        CommunityGuidelinesDialog(
            onDismiss = { showGuidelines = false },
            onCheckDeveloperProfile = { showDeveloperProfile = true }
        )
    }
}
