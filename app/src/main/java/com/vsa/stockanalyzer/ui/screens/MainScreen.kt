package com.vsa.stockanalyzer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vsa.stockanalyzer.domain.model.VsaAnalysisResult
import com.vsa.stockanalyzer.domain.model.VsaSignal
import com.vsa.stockanalyzer.domain.model.VsaSignalType
import com.vsa.stockanalyzer.ui.components.VsaCandlestickChart
import com.vsa.stockanalyzer.ui.theme.AccentAmber
import com.vsa.stockanalyzer.ui.theme.BearishRed
import com.vsa.stockanalyzer.ui.theme.BorderDark
import com.vsa.stockanalyzer.ui.theme.BullishGreen
import com.vsa.stockanalyzer.ui.theme.CardDark
import com.vsa.stockanalyzer.ui.theme.SurfaceDark
import com.vsa.stockanalyzer.ui.theme.TextPrimary
import com.vsa.stockanalyzer.ui.theme.TextSecondary
import com.vsa.stockanalyzer.ui.viewmodel.StockViewModel

@Composable
fun MainScreen(vm: StockViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    var showHandbook by remember { mutableStateOf(false) }

    val quickSymbols = listOf("HPG", "FPT", "VCB", "SSI", "MWG", "AAPL", "NVDA")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VSA Stock Analyzer",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Volume Spread Analysis & Wyckoff",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = { showHandbook = true }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = "Cẩm nang VSA",
                    tint = AccentAmber
                )
            }
        }

        // Search Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { vm.updateQuery(it) },
                placeholder = { Text("Nhập mã CP (VD: HPG, FPT, AAPL...)", fontSize = 13.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    vm.analyzeSymbol()
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BullishGreen,
                    unfocusedBorderColor = BorderDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    vm.analyzeSymbol()
                },
                colors = ButtonDefaults.buttonColors(containerColor = BullishGreen),
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = "Phân tích", tint = Color.Black)
            }
        }

        // Quick Select Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickSymbols.forEach { sym ->
                FilterChip(
                    selected = state.result?.symbol == sym,
                    onClick = {
                        focusManager.clearFocus()
                        vm.analyzeSymbol(sym)
                    },
                    label = { Text(sym, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BullishGreen)
            }
        } else if (state.result != null) {
            val res = state.result!!
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { SummaryCard(res) }
                item {
                    VsaCandlestickChart(
                        candles = res.candles,
                        sma20 = res.sma20,
                        volumeMa20 = res.volumeMa20,
                        signals = res.signals
                    )
                }
                item {
                    Text(
                        text = "Tín hiệu VSA phát hiện (${res.signals.size})",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (res.signals.isEmpty()) {
                    item {
                        Text(
                            text = "Không có tín hiệu VSA nổi bật trong giai đoạn này.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    items(res.signals) { signal ->
                        SignalCard(signal)
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        } else if (state.error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = state.error!!, color = BearishRed)
            }
        }
    }

    if (showHandbook) {
        VsaHandbookDialog(onDismiss = { showHandbook = false })
    }
}

@Composable
private fun SummaryCard(res: VsaAnalysisResult) {
    val last = res.candles.lastOrNull()
    val prev = res.candles.getOrNull(res.candles.lastIndex - 1)
    val changePct = if (last != null && prev != null && prev.close > 0) {
        ((last.close - prev.close) / prev.close) * 100.0
    } else 0.0

    val scoreColor = when {
        res.overallScore >= 65 -> BullishGreen
        res.overallScore >= 45 -> AccentAmber
        else -> BearishRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardDark, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = res.symbol,
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = res.dataSourceNote,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (last != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (last.close >= 1000) String.format("%,.0f", last.close) else String.format("%.2f", last.close),
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val sign = if (changePct >= 0) "+" else ""
                    Text(
                        text = "$sign${String.format("%.2f", changePct)}%",
                        color = if (changePct >= 0) BullishGreen else BearishRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pha Wyckoff: ${res.currentPhase.title}",
                color = AccentAmber,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Điểm VSA: ${res.overallScore}/100",
                color = scoreColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { res.overallScore / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = scoreColor,
            trackColor = BorderDark
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = res.recommendation,
            color = TextPrimary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun SignalCard(signal: VsaSignal) {
    val badgeColor = if (signal.type.isBullish) BullishGreen else BearishRed
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardDark, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(badgeColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = signal.type.shortCode,
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = signal.type.displayName,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = signal.date,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = signal.detailReason,
            color = TextPrimary.copy(alpha = 0.9f),
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun VsaHandbookDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = {
            Text(
                text = "Cẩm nang tín hiệu VSA",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(VsaSignalType.entries) { type ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceDark, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "[${type.shortCode}] ${type.displayName}",
                            color = if (type.isBullish) BullishGreen else BearishRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = type.handbookSummary,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = BullishGreen)
            }
        }
    )
}
