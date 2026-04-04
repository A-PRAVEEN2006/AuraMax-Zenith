package com.project1.auramax_zenith.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun HistoryScreen(viewModel: AuraViewModel) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper(context) }
    val scans by dbHelper.getAllScansFlow().collectAsState(initial = emptyList())
    val lang by viewModel.currentLanguage.collectAsState()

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
                                scan.overallScore >= 8.8f -> "tier_god"
                                scan.overallScore >= 7.8f -> "tier_high"
                                scan.overallScore >= 6.8f -> "tier_mid"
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
