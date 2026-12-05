package com.seaside.showcase.ui.onboard

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seaside.showcase.core.LocalStrings
import com.seaside.showcase.liquid.LiquidButton
import com.seaside.showcase.liquid.LiquidChip
import com.seaside.showcase.liquid.liquid
import com.seaside.showcase.ui.theme.ContentInk
import com.seaside.showcase.ui.theme.ContentOnAccent
import com.seaside.showcase.ui.theme.ThemeStyle
import com.seaside.showcase.ui.i18n.AppPrefs
import com.seaside.showcase.util.PerfReport
import com.seaside.showcase.util.measurePerformance
import kotlinx.coroutines.launch

/** 引导与体检共用的强调色。 */
private val Accent = Color(0xFF21A6B0)

/**
 * 首次启动的一次性引导 + 性能体检。
 *
 * 步骤：① 体检（跑一段真实的满屏模糊压力画面并采帧）→ 给出分数与建议风格；
 * ② Dock 的用法；③ 明信片与更新在哪。整层拦触摸，点背景不会漏到下面。
 */
@Composable
fun FirstRunGuide(onFinish: () -> Unit) {
    val strings = LocalStrings.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<PerfReport?>(null) }
    var applied by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        // 遮罩：同时吞掉所有触摸，避免误点到下面的 Dock。
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (running) 0.34f else 0.62f))
                .pointerInput(Unit) { detectTapGestures { } }
        )

        // 体检期间的“压力画面”：满屏模糊 + 缓慢位移，代表玻璃真实的采样代价。
        if (running) {
            val t = rememberInfiniteTransition(label = "probe")
            val shift by t.animateFloat(
                initialValue = -0.25f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "shift"
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = shift * size.width }
                    .blur(28.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0E7C86), Color(0xFFC58A3C), Color(0xFF3F5C6B))
                        )
                    )
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .liquid(RoundedCornerShape(28.dp), surface = Color.Black.copy(alpha = 0.62f), elevation = 24.dp)
                .padding(22.dp)
        ) {
            when (step) {
                0 -> {
                    Text(
                        strings.guidePerfTitle,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        strings.guidePerfBody,
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )
                    Spacer(Modifier.height(16.dp))

                    val r = report
                    if (r == null) {
                        LiquidButton(
                            onClick = {
                                if (running) return@LiquidButton
                                running = true
                                scope.launch {
                                    report = measurePerformance(context)
                                    running = false
                                }
                            },
                            tint = Accent,
                            modifier = Modifier.fillMaxWidth(),
                            height = 52.dp
                        ) {
                            Text(
                                if (running) strings.guideAssessing else strings.guideAssess,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Metric("${r.score}", strings.guideScore, Modifier.weight(1f))
                            Metric("%.1fms".format(r.p90FrameMs), "p90", Modifier.weight(1f))
                            Metric("${r.jankPct}%", strings.guideJank, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            strings.guideVerdict(r.tier, r.ramMb, r.cores, r.prefersGlass),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        if (!applied) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidChip(
                                    strings.guideApply(
                                        if (r.prefersGlass) strings.styleGlass else strings.styleFlat
                                    ),
                                    true,
                                    Accent
                                ) {
                                    AppPrefs.applyStyle(
                                        if (r.prefersGlass) ThemeStyle.GLASS else ThemeStyle.MATERIAL_YOU
                                    )
                                    applied = true
                                }
                                LiquidChip(strings.guideKeep, false, Accent) { applied = true }
                            }
                        } else {
                            LiquidButton(
                                onClick = { step = 1 },
                                tint = Accent,
                                modifier = Modifier.fillMaxWidth(),
                                height = 52.dp
                            ) {
                                Text(strings.guideNext, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                1 -> {
                    StepHeader(strings.guideDockTitle, strings.guideDockBody)
                    Spacer(Modifier.height(18.dp))
                    LiquidButton(
                        onClick = { step = 2 },
                        tint = Accent,
                        modifier = Modifier.fillMaxWidth(),
                        height = 52.dp
                    ) {
                        Text(strings.guideNext, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                else -> {
                    StepHeader(strings.guideTipsTitle, strings.guideTipsBody)
                    Spacer(Modifier.height(18.dp))
                    LiquidButton(
                        onClick = {
                            AppPrefs.completeGuide()
                            onFinish()
                        },
                        tint = Accent,
                        modifier = Modifier.fillMaxWidth(),
                        height = 52.dp
                    ) {
                        Text(strings.guideDone, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(3) { i ->
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (i == step) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (i == step) 0.9f else 0.3f))
                    )
                }
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, body: String) {
    Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Text(body, color = Color.White.copy(alpha = 0.76f), fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
private fun Metric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(vertical = 12.dp, horizontal = 14.dp)
    ) {
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}


