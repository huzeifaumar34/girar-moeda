package com.exemplo.moeda

import android.media.*
import android.content.Context
import android.hardware.*
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
    var escolha by rememberSaveable { mutableIntStateOf(0) }
    var angulo by rememberSaveable { mutableFloatStateOf(0f) }
    var resultado by rememberSaveable { mutableStateOf("Toque na moeda") }
    var girando by remember { mutableStateOf(false) }
    var quadro by remember { mutableStateOf(Quadro(0f)) }
    var ultima by remember { mutableIntStateOf(-1) }
    val tipo = Tipo.entries[escolha]
    val escopo = rememberCoroutineScope()
    val view = LocalView.current
    val contexto = LocalContext.current
    val tim = remember { criarTim() }
    DisposableEffect(Unit) { onDispose { tim.release() } }

    fun girar() {
        if (girando) return
        girando = true
        resultado = "…"
        escopo.launch {
            val cara = Random.nextBoolean()
            val inicio = (angulo / 180f).roundToInt()
            var fim = inicio + 12
            if ((fim % 2 == 0) != cara) fim++
            val anim = Animacao.entries.indices.filter { it != ultima }.random()
            ultima = anim
            val a = Animacao.entries[anim]
            var batidas = 0
            animate(0f, 1f, animationSpec = tween(a.duracao, easing = LinearEasing)) { p, _ ->
                quadro = a.quadro(p, inicio * 180f, fim * 180f)
                angulo = quadro.angulo
                if (batidas < a.batidas.size && p >= a.batidas[batidas]) {
                    batidas++
                    tim.stop(); tim.reloadStaticData(); tim.play()
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
            angulo = (fim % 2) * 180f
            quadro = Quadro(angulo)
            resultado = if (cara) "Cara" else "Coroa"
            girando = false
        }
    }

    // Sacudir o celular também gira
    val aoSacudir by rememberUpdatedState(::girar)
    DisposableEffect(Unit) {
        val sensores = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        var ultimoToque = 0L
        val ouvinte = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val (x, y, z) = e.values
                val agora = SystemClock.elapsedRealtime()
                if (sqrt(x * x + y * y + z * z) > 24f && agora - ultimoToque > 1000) {
                    ultimoToque = agora
                    aoSacudir()
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensores.registerListener(ouvinte, it, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { sensores.unregisterListener(ouvinte) }
    }

    val centro by animateColorAsState(tipo.fundo, label = "fundo")
    Column(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(centro, Color(0xFF050608))))
            .safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth()
                .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -12f) aoSacudir() } },
            contentAlignment = Alignment.BottomCenter
        ) {
            val lado = minOf(maxWidth * 0.85f, maxHeight * 0.65f)
            val repouso = (maxHeight - lado) / 2
            Canvas(Modifier.padding(bottom = (repouso - 20.dp).coerceAtLeast(0.dp)).size(lado, 24.dp)) {
                val w = size.width * 0.75f * (1 - 0.5f * quadro.altura)
                drawOval(
                    Color.Black.copy(alpha = 0.5f * (1 - 0.7f * quadro.altura)),
                    Offset((size.width - w) / 2, 0f), Size(w, size.height)
                )
            }
            Moeda(
                angulo, tipo,
                Modifier.padding(bottom = repouso)
                    .offset(x = maxWidth * quadro.lado, y = -repouso * quadro.altura)
                    .size(lado)
                    .pointerInput(Unit) { detectTapGestures { aoSacudir() } },
                quadro.eixo
            )
        }
        Text(
            resultado, color = Color(0xFFFFE08A), fontSize = 40.sp,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Tipo.entries.forEachIndexed { i, t ->
                Box(
                    Modifier.size(76.dp)
                        .border(2.dp, if (i == escolha) Color(0xFFE8B536) else Color.Transparent, CircleShape)
                        .clip(CircleShape)
                        .clickable(enabled = !girando) {
                            escolha = i; angulo = 0f; quadro = Quadro(0f); resultado = t.nome
                        }.padding(4.dp)
                ) { Moeda(0f, t, Modifier.fillMaxSize()) }
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = ::girar, enabled = !girando,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE8B536), contentColor = Color(0xFF2B1C00)
            ),
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) { Text("Girar", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}
