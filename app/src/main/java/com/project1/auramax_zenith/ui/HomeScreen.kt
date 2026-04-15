package com.project1.auramax_zenith.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project1.auramax_zenith.ui.theme.DeepBlack
import com.project1.auramax_zenith.ui.theme.ElectricCyan
import com.project1.auramax_zenith.ui.theme.NeonPurple
import com.project1.auramax_zenith.viewmodel.AuraViewModel
import com.project1.auramax_zenith.viewmodel.Language


@Composable
fun HomeScreen(
    viewModel: AuraViewModel,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit
) {
    val context = LocalContext.current
    val lang by viewModel.currentLanguage.collectAsState()
    val gender by viewModel.currentGender.collectAsState()
    var showLangDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshRecentScans(context)
    }

    if (gender == null) {
        AlertDialog(
            onDismissRequest = {}, // Force selection
            containerColor = Color(0xFF0D0D0D),
            title = {
                Text(
                    L10n.get("select_gender", lang),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
            },
            text = {
                Column {
                    Text(L10n.get("gender_msg", lang), color = Color.Gray, fontSize = 14.sp)
                    Spacer(Modifier.height(32.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(120.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF151515))
                                .border(1.dp, ElectricCyan.copy(0.4f), RoundedCornerShape(24.dp))
                                .clickable { viewModel.setGender(com.project1.auramax_zenith.viewmodel.Gender.MALE) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("♂", color = ElectricCyan, fontSize = 32.sp)
                                Text(L10n.get("male", lang), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(120.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF151515))
                                .border(1.dp, NeonPurple.copy(0.4f), RoundedCornerShape(24.dp))
                                .clickable { viewModel.setGender(com.project1.auramax_zenith.viewmodel.Gender.FEMALE) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("♀", color = NeonPurple, fontSize = 32.sp)
                                Text(L10n.get("female", lang), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "home_anim")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(3000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "pulse"
    )
    val rotate by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing)),
        label = "rotate"
    )

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            containerColor = Color(0xFF0A0A0A),
            title = { Text(L10n.get("select_lang", lang), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    com.project1.auramax_zenith.viewmodel.Language.values().forEach { l ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    viewModel.setLanguage(l)
                                    showLangDialog = false 
                                }
                                .padding(vertical = 12.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = lang == l,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = ElectricCyan)
                            )
                            Spacer(Modifier.width(8.dp))
                            val displayName = when(l) {
                                com.project1.auramax_zenith.viewmodel.Language.EN -> "English"
                                com.project1.auramax_zenith.viewmodel.Language.HI -> "हिन्दी"
                                com.project1.auramax_zenith.viewmodel.Language.BN -> "বাংলা"
                                com.project1.auramax_zenith.viewmodel.Language.MR -> "मराठी"
                                com.project1.auramax_zenith.viewmodel.Language.TE -> "తెలుగు"
                                com.project1.auramax_zenith.viewmodel.Language.TA -> "தமிழ்"
                            }
                            Text(displayName, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(DeepBlack)
    ) {
        // Aura Background Glows
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.size(400.dp).align(Alignment.TopStart).offset(x = (-100).dp, y = (-100).dp).blur(100.dp).background(NeonPurple.copy(alpha = 0.15f), CircleShape))
            Box(modifier = Modifier.size(400.dp).align(Alignment.BottomEnd).offset(x = 100.dp, y = 100.dp).blur(100.dp).background(ElectricCyan.copy(alpha = 0.15f), CircleShape))
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(60.dp))

            // Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AURAMAX", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = 8.sp)
                    Text("ZENITH EDITION", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 12.sp)
                }
            }

            Spacer(Modifier.height(48.dp))

            // Main Spatial Orb
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
                // Spinning Glass Ring
                Box(modifier = Modifier.size(210.dp).rotate(rotate).border(1.5.dp, Brush.sweepGradient(listOf(ElectricCyan, Color.Transparent, NeonPurple, Color.Transparent, ElectricCyan)), CircleShape))
                // Pulsing glow
                Box(modifier = Modifier.size(160.dp).scale(pulse).blur(20.dp).background(NeonPurple.copy(alpha = 0.25f), CircleShape))
                // Central Core
                Box(modifier = Modifier.size(110.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF8A2BE2), Color(0xFF4B0082)))), contentAlignment = Alignment.Center) {
                    Text(if(gender == com.project1.auramax_zenith.viewmodel.Gender.FEMALE) "ZEN-F" else "ZEN-M", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                }
            }

            Spacer(Modifier.height(60.dp))

            // Spatial Action Tiles (Scan & Upload)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Scan Tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(160.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF1A1A1A))
                        .border(1.dp, ElectricCyan.copy(0.3f), RoundedCornerShape(32.dp))
                        .clickable { onOpenCamera() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📷", fontSize = 40.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(L10n.get("camera_btn", lang).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 1.sp)
                        Text(if(gender == com.project1.auramax_zenith.viewmodel.Gender.FEMALE) "1 PHOTO" else "2 PHOTOS", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }

                // Upload Tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(160.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFF1A1A1A))
                        .border(1.dp, NeonPurple.copy(0.3f), RoundedCornerShape(32.dp))
                        .clickable { onOpenGallery() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🖼️", fontSize = 40.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(L10n.get("upload_btn", lang).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 1.sp)
                        Text("GALLERY", color = NeonPurple, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Multi-language switch link
            Text(
                text = "${L10n.get("select_lang", lang)} • 🌐",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.clickable { showLangDialog = true }.padding(8.dp)
            )
            
            // Gender switch (manual reset)
            Text(
                text = "CHANGE GENDER",
                color = Color.DarkGray,
                fontSize = 10.sp,
                modifier = Modifier.clickable { viewModel.setGender(if(gender == com.project1.auramax_zenith.viewmodel.Gender.MALE) com.project1.auramax_zenith.viewmodel.Gender.FEMALE else com.project1.auramax_zenith.viewmodel.Gender.MALE) }.padding(4.dp)
            )
        }
    }
}
