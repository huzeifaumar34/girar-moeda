package com.exemplo.moeda

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.*

private val Claro = Color(0xFFFFF0B3)
private val Ouro = Color(0xFFE8B536)
private val Escuro = Color(0xFF9A6A0C)
private val Sombra = Color(0xFF6B4703)

/** angulo em graus: múltiplos pares de 180 mostram cara, ímpares mostram coroa */
@Composable
fun Moeda(angulo: Float, tipo: Tipo, modifier: Modifier = Modifier, eixo: Float = 0f) {
    val frente = tipo.cara?.let { ImageBitmap.imageResource(it) }
    val verso = tipo.coroa?.let { ImageBitmap.imageResource(it) }
    Canvas(modifier) {
        val r = size.minDimension * 0.44f
        val rad = Math.toRadians(angulo.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val achatar = max(abs(c), 0.03f)
        val espessura = r * 0.14f * s

        // Borda serrilhada, inclinada conforme o eixo do giro
        for (i in 0..24) {
            val d = espessura * (i / 24f - 0.5f)
            inclinar(eixo, achatar, d) {
                drawCircle(if (i % 4 < 2) tipo.borda else tipo.sombra, r, center)
            }
        }
        inclinar(eixo, achatar, if (c >= 0) -espessura / 2 else espessura / 2) {
            val img = if (c >= 0) frente else verso
            if (img == null) face(r, c >= 0)
            else drawImage(
                img,
                dstOffset = IntOffset((center.x - r).toInt(), (center.y - r).toInt()),
                dstSize = IntSize((2 * r).toInt(), (2 * r).toInt()),
                filterQuality = FilterQuality.High
            )
            val x = center.x + s * r * 1.6f
            drawCircle(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                    start = Offset(x - r * 0.5f, center.y - r * 0.3f),
                    end = Offset(x + r * 0.5f, center.y + r * 0.3f)
                ), r, center
            )
        }
    }
}

// Achata a moeda numa direção qualquer sem girar o desenho da face
private fun DrawScope.inclinar(eixo: Float, k: Float, d: Float, bloco: DrawScope.() -> Unit) {
    withTransform({
        rotate(eixo, center)
        translate(0f, d)
        scale(1f, k, center)
        rotate(-eixo, center)
    }, bloco)
}

private fun DrawScope.ponto(graus: Float, raio: Float): Offset {
    val a = Math.toRadians(graus.toDouble())
    return center + Offset(cos(a).toFloat() * raio, sin(a).toFloat() * raio)
}

private fun DrawScope.face(r: Float, cara: Boolean) {
    val luz = center - Offset(r * 0.35f, r * 0.45f)
    drawCircle(Brush.radialGradient(listOf(Claro, Ouro, Escuro), luz, r * 1.9f), r, center)
    for (i in 0 until 120) {
        drawLine(Sombra, ponto(i * 3f, r * 0.93f), ponto(i * 3f, r), r * 0.018f)
    }
    drawCircle(Claro, r * 0.91f, center, style = Stroke(r * 0.025f))
    drawCircle(Sombra, r * 0.87f, center, style = Stroke(r * 0.015f))
    for (i in 0 until 48) drawCircle(Claro, r * 0.017f, ponto(i * 7.5f, r * 0.81f))

    if (cara) perfil(r) else coroa(r)

    val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = r * 0.18f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        letterSpacing = 0.2f
    }
    val texto = if (cara) "CARA" else "COROA"
    val y = center.y + r * 0.68f
    drawContext.canvas.nativeCanvas.apply {
        tinta.color = 0xFFFFF0B3.toInt()
        drawText(texto, center.x + r * 0.012f, y + r * 0.012f, tinta)
        tinta.color = 0xFF6B4703.toInt()
        drawText(texto, center.x, y, tinta)
    }
}

// Desenha com sombra e luz deslocadas, para dar relevo
private fun DrawScope.relevo(r: Float, p: Path) {
    translate(r * 0.022f, r * 0.028f) { drawPath(p, Sombra) }
    translate(-r * 0.012f, -r * 0.012f) { drawPath(p, Claro) }
    drawPath(p, Brush.verticalGradient(listOf(Ouro, Escuro), center.y - r * 0.6f, center.y + r * 0.6f))
}

private fun DrawScope.perfil(r: Float) {
    fun x(v: Float) = center.x + v * r
    fun y(v: Float) = center.y + v * r
    val p = Path().apply {
        moveTo(x(-0.30f), y(0.45f))
        quadraticTo(x(-0.10f), y(0.32f), x(-0.14f), y(0.14f))
        cubicTo(x(-0.50f), y(-0.10f), x(-0.38f), y(-0.62f), x(0.02f), y(-0.60f))
        quadraticTo(x(0.29f), y(-0.57f), x(0.29f), y(-0.30f)) // testa
        lineTo(x(0.43f), y(-0.08f)) // nariz
        lineTo(x(0.31f), y(-0.05f))
        lineTo(x(0.34f), y(0.03f)) // lábios
        lineTo(x(0.29f), y(0.07f))
        lineTo(x(0.31f), y(0.12f))
        quadraticTo(x(0.31f), y(0.25f), x(0.13f), y(0.23f)) // queixo
        quadraticTo(x(0.11f), y(0.35f), x(0.32f), y(0.45f))
        close()
    }
    relevo(r, p)
    drawCircle(Sombra, r * 0.028f, Offset(x(0.18f), y(-0.22f)))
    for (i in 0..2) {
        val cabelo = Path().apply {
            moveTo(x(0.20f - i * 0.04f), y(-0.45f + i * 0.04f))
            quadraticTo(x(-0.34f + i * 0.07f), y(-0.56f + i * 0.12f), x(-0.18f + i * 0.05f), y(0.02f))
        }
        drawPath(cabelo, Sombra, style = Stroke(r * 0.022f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.coroa(r: Float) {
    fun o(x: Float, y: Float) = center + Offset(x * r, y * r)
    // Ramos de louro
    for (lado in listOf(-1f, 1f)) for (i in 0..7) {
        val a = 90f - lado * (38f + i * 17f)
        val q = ponto(a, r * 0.66f)
        rotate(a + lado * 55f, q) {
            drawOval(Sombra, q - Offset(r * 0.08f, r * 0.028f), androidx.compose.ui.geometry.Size(r * 0.16f, r * 0.065f))
            drawOval(Ouro, q - Offset(r * 0.085f, r * 0.035f), androidx.compose.ui.geometry.Size(r * 0.15f, r * 0.055f))
        }
    }
    val pontas = listOf(-0.42f to -0.25f, 0f to -0.42f, 0.42f to -0.25f)
    val p = Path().apply {
        fun l(x: Float, y: Float) = lineTo(o(x, y).x, o(x, y).y)
        moveTo(o(-0.34f, 0.18f).x, o(-0.34f, 0.18f).y)
        l(-0.42f, -0.25f); l(-0.19f, -0.05f); l(0f, -0.42f)
        l(0.19f, -0.05f); l(0.42f, -0.25f); l(0.34f, 0.18f)
        close()
        addRect(androidx.compose.ui.geometry.Rect(o(-0.36f, 0.21f), o(0.36f, 0.34f)))
    }
    relevo(r, p)
    for ((x, y) in pontas) {
        drawCircle(Sombra, r * 0.065f, o(x + 0.01f, y - 0.03f))
        drawCircle(Claro, r * 0.052f, o(x, y - 0.04f))
    }
    for (i in -2..2) drawCircle(Claro, r * 0.035f, o(i * 0.14f, 0.275f))
}
