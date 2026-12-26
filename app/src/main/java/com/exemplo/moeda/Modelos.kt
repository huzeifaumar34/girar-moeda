package com.exemplo.moeda

import androidx.compose.ui.graphics.Color
import kotlin.math.*

enum class Tipo(
    val nome: String, val cara: Int?, val coroa: Int?,
    val borda: Color, val sombra: Color, val fundo: Color
) {
    CLASSICA("Clássica", null, null, Color(0xFF9A6A0C), Color(0xFF6B4703), Color(0xFF1C4C4C)),
    LEAO("Leão", R.drawable.leao, R.drawable.dama, Color(0xFFA87D16), Color(0xFF5E4305), Color(0xFF4A1216)),
    AGUIA("Águia", R.drawable.aguia, R.drawable.serpente, Color(0xFFA9824E), Color(0xFF4F3B22), Color(0xFF242C47))
}

/** altura 0..1; lado é fração da largura; eixo é a inclinação do giro em graus */
data class Quadro(val angulo: Float, val altura: Float = 0f, val eixo: Float = 0f, val lado: Float = 0f)

private const val PIF = PI.toFloat()
private fun parabola(u: Float) = 4 * u * (1 - u)
private fun frear(u: Float) = 1 - (1 - u).pow(1.6f)

enum class Animacao(val duracao: Int, val batidas: List<Float>) {
    CLASSICA(2300, listOf(0.8f)),
    ALTA(2800, listOf(0.85f)),
    PIAO(3600, listOf(0.6f, 0.97f)),
    LENTA(4200, listOf(0.88f)),
    QUIQUES(3000, listOf(0.55f, 0.82f, 0.99f)),
    TORTA(2600, listOf(0.82f));

    fun quadro(p: Float, de: Float, ate: Float): Quadro {
        val d = ate - de
        val fim = batidas.first()
        val u = (p / fim).coerceAtMost(1f)
        val v = ((p - fim) / (1 - fim)).coerceIn(0f, 1f)
        val balanco = 14f * sin(3 * PIF * v) * (1 - v)
        val pulinho = 0.09f * sin(PIF * v)
        return when (this) {
            CLASSICA -> Quadro(de + d * frear(u) + balanco, if (p < fim) 0.75f * parabola(u) else pulinho)
            // Meias-voltas extras em número par preservam o resultado
            ALTA -> Quadro(de + (d + 1800f) * frear(u) + balanco, if (p < fim) parabola(u) else pulinho)
            // Gira em pé e depois bamboleia até deitar
            PIAO -> Quadro(
                de + (d + 720f) * frear(u) + 42f * (1 - v) * sin(PIF * min(v * 8, 1f) / 2),
                if (p < 0.15f) 0.2f * parabola(p / 0.15f) else 0f,
                if (p < fim) 90f else 90f + 1440f * v * v
            )
            LENTA -> Quadro(
                de + d * (u + 0.13f * sin(2 * PIF * u)) + balanco,
                if (p < fim) 1 - (2 * u - 1).pow(4) else pulinho
            )
            QUIQUES -> Quadro(
                de + d * frear(p),
                when {
                    p < 0.55f -> 0.8f * parabola(p / 0.55f)
                    p < 0.82f -> 0.3f * parabola((p - 0.55f) / 0.27f)
                    else -> 0.1f * parabola(((p - 0.82f) / 0.18f).coerceAtMost(1f))
                }
            )
            TORTA -> Quadro(
                de + d * frear(u) + balanco,
                if (p < fim) 0.8f * parabola(u) else pulinho,
                35f * (1 - u),
                0.18f * sin(2 * PIF * u)
            )
        }
    }
}
