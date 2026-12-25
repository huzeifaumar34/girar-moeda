package com.exemplo.moeda

import android.media.*
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barra = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(barra, barra)
        setContent { Tela() }
    }
}

// Som metálico gerado no próprio app
private fun criarTim(): AudioTrack {
    val taxa = 44100
    val amostras = ShortArray(taxa / 2) { i ->
        val t = i.toDouble() / taxa
        val onda = sin(2 * PI * 2100 * t) + 0.6 * sin(2 * PI * 3350 * t) + 0.35 * sin(2 * PI * 5200 * t)
        (onda / 1.95 * exp(-9 * t) * 14000).toInt().toShort()
    }
    return AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
        .setAudioFormat(
            AudioFormat.Builder().setSampleRate(taxa)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
        )
        .setBufferSizeInBytes(amostras.size * 2)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
        .apply { write(amostras, 0, amostras.size) }
}

@Composable
private fun Tela() {
    var angulo by rememberSaveable { mutableFloatStateOf(0f) }
    var caras by rememberSaveable { mutableIntStateOf(0) }
    var coroas by rememberSaveable { mutableIntStateOf(0) }
    var resultado by rememberSaveable { mutableStateOf("Toque em Girar") }
    var girando by remember { mutableStateOf(false) }
    var altura by remember { mutableFloatStateOf(0f) }
    val escopo = rememberCoroutineScope()
    val view = LocalView.current
    val tim = remember { criarTim() }
    DisposableEffect(Unit) { onDispose { tim.release() } }

    fun tocar() {
        tim.stop(); tim.reloadStaticData(); tim.play()
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun girar() {
        if (girando) return
        girando = true
        resultado = "Girando…"
        escopo.launch {
            val cara = Random.nextBoolean()
            val inicio = (angulo / 180f).roundToInt()
            var fim = inicio + 12
            if ((fim % 2 == 0) != cara) fim++
            val de = inicio * 180f
            val ate = fim * 180f
            var bateu = false
            animate(0f, 1f, animationSpec = tween(2300, easing = LinearEasing)) { p, _ ->
                if (p < 0.8f) {
                    val u = p / 0.8f
                    altura = 4 * u * (1 - u)
                    angulo = de + (ate - de) * (1 - (1 - u).pow(1.6f))
                } else {
                    if (!bateu) { bateu = true; tocar() }
                    val v = (p - 0.8f) / 0.2f
                    altura = 0.09f * sin(PI.toFloat() * v)
                    angulo = ate + 14f * sin(3 * PI.toFloat() * v) * (1 - v)
                }
            }
            angulo = (fim % 2) * 180f
            altura = 0f
            if (cara) { caras++; resultado = "Cara" } else { coroas++; resultado = "Coroa" }
            girando = false
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF1C4C4C), Color(0xFF071718))))
            .safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Cara $caras     Coroa $coroas", color = Color(0xFFB9D3CF), fontSize = 18.sp)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            val lado = minOf(maxWidth * 0.8f, maxHeight * 0.6f)
            val subida = maxHeight - lado
            Canvas(Modifier.size(lado, 24.dp)) {
                val w = size.width * 0.75f * (1 - 0.5f * altura)
                drawOval(
                    Color.Black.copy(alpha = 0.45f * (1 - 0.7f * altura)),
                    Offset((size.width - w) / 2, 0f), Size(w, size.height)
                )
            }
            Moeda(
                angulo,
                Modifier.padding(bottom = 16.dp).size(lado)
                    .offset(y = -(subida - 16.dp) * altura)
            )
        }
        Text(
            resultado, color = Color(0xFFFFE08A), fontSize = 36.sp,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 24.dp)
        )
        Button(
            onClick = ::girar, enabled = !girando,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE8B536), contentColor = Color(0xFF2B1C00)
            ),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) { Text("Girar", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}
