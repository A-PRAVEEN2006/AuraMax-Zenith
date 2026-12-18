package com.project1.auramax_zenith.ui

import android.text.format.DateFormat
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.project1.auramax_zenith.db.DatabaseHelper
import com.project1.auramax_zenith.ui.theme.DeepBlack
import com.project1.auramax_zenith.ui.theme.ElectricCyan
import com.project1.auramax_zenith.ui.theme.NeonPurple
import com.project1.auramax_zenith.viewmodel.AuraViewModel
import com.project1.auramax_zenith.viewmodel.Language

@Composable
fun HistoryScreen(viewModel: AuraViewModel) {
    val context = LocalContext.current
    val scans by DatabaseHelper._scansFlow.collectAsState()
    val lang by viewModel.currentLanguage.collectAsState()
    var showLangDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            DatabaseHelper(context).getAllScansFlow()
        }
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            containerColor = Color(0xFF0A0A0A),
            title = { Text(L10n.get("select_lang", lang), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Language.entries.forEach { l ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    viewModel.setLanguage(l)
                                    showLangDialog = false 
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = lang == l, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = ElectricCyan))
                            Spacer(Modifier.width(8.dp))
                            val displayName = when(l) {
                                Language.EN -> "English"
                                Language.HI -> "हिन्दी"
                                Language.BN -> "বাংলা"
                                Language.MR -> "मराठी"
                                Language.TE -> "తెలుగు"
                                Language.TA -> "தமிழ்"
                            }
                            Text(displayName, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepBlack)
        ) {
            Spacer(Modifier.height(64.dp))
            
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(
                    text = "NEURAL ARCHIVES", 
                    color = Color.White, 
                    fontSize = 32.sp, 
                    fontWeight = FontWeight.Black, 
                    letterSpacing = 4.sp
                )
                Text(
                    text = "Track your facial optimization journey", 
                    color = ElectricCyan, 
                    fontSize = 12.sp, 
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }

            Spacer(Modifier.height(32.dp))
            // Scans List
            Box(modifier = Modifier.weight(1f)) {
                if (scans.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("∅", color = Color(0xFF333333), fontSize = 48.sp)
                            Spacer(Modifier.height(16.dp))
                            Text("No records found.", color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 120.dp, start = 20.dp, end = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        items(scans) { scan ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color(0xFF0D0D0D))
                                    .border(1.dp, Brush.horizontalGradient(listOf(NeonPurple.copy(0.2f), ElectricCyan.copy(0.2f))), RoundedCornerShape(24.dp))
                                    .clickable { viewModel.loadHistoryScan(scan) }
                                    .padding(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = DateFormat.format("MMM dd, yyyy • hh:mm a", scan.dateTimestamp).toString().uppercase(),
                                            color = Color.Gray,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "AURA INDEX",
                                            color = Color.White.copy(0.6f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = String.format("%.1f", scan.overallScore),
                                            color = ElectricCyan,
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    
                                    val tierKey = when {
                                        scan.overallScore >= 8.5f -> "tier_god"
                                        scan.overallScore >= 7.2f -> "tier_high"
                                        scan.overallScore >= 6.0f -> "tier_mid"
                                        scan.overallScore >= 5.0f -> "tier_average"
                                        else -> "tier_poor"
                                    }
                                    val tier = L10n.get(tierKey, lang)
                                    val tierColor = when {
                                        scan.overallScore >= 8.8f -> Color(0xFFCCFF00) // VibrantLime
                                        scan.overallScore >= 7.8f -> ElectricCyan
                                        else -> NeonPurple
                                    }
                                    
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(tier.uppercase(), color = tierColor, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                        Spacer(Modifier.height(12.dp))
                                        Text("→", color = Color.DarkGray, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ABSOLUTE TOP RIGHT LANGUAGE ICON
        IconButton(
            onClick = { showLangDialog = true },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 48.dp, end = 16.dp)
        ) {
            NeuralLanguageIcon()
        }
    }
}

@Composable
fun NeuralLanguageIcon() {
    Canvas(modifier = Modifier.size(32.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2.5f

        // Outer Glow Circle
        drawCircle(
            brush = Brush.radialGradient(listOf(ElectricCyan.copy(alpha = 0.3f), Color.Transparent)),
            radius = size.minDimension / 2
        )

        // Main Ring
        drawCircle(
            brush = Brush.sweepGradient(listOf(NeonPurple, ElectricCyan, NeonPurple)),
            radius = radius,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Central Node
        drawCircle(
            color = Color.White,
            radius = 3.dp.toPx()
        )

        // Connectivity Lines
        drawLine(
            color = ElectricCyan,
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = ElectricCyan,
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx()
        )
    }
}
