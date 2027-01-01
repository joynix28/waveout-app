// SPDX-License-Identifier: MIT
package io.github.joynix28.waveout.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Le verre liquide : ce qui passe derrière est vu à travers une lentille dont le bord courbe l'image.
 * Réservé à ce qui flotte (la barre du bas, le lecteur réduit), jamais au contenu, comme le demandent les règles d'Apple.
 * Android 13 et plus : la lentille. Android 12 : un flou. Avant, ou coupé dans les réglages : une couleur pleine.
 */
@Stable
class Glass(internal val layer: GraphicsLayer, val on: Boolean) { internal var origin by mutableStateOf(Offset.Zero) }

@Composable
fun rememberGlass(wanted: Boolean): Glass { val layer = rememberGraphicsLayer(); val on = wanted && Build.VERSION.SDK_INT >= 31; return remember(layer, on) { Glass(layer, on) } }

/** À poser sur ce que l'on verra à travers ; le verre lui-même n'en fait pas partie. */
fun Modifier.behindGlass(g: Glass): Modifier = if (!g.on) this else onGloballyPositioned { g.origin = it.positionInRoot() }.drawWithContent { g.layer.record { this@drawWithContent.drawContent() }; drawLayer(g.layer) }

@Composable
fun Modifier.glass(g: Glass, corner: Dp, tint: Color, solid: Color): Modifier {
    val lens = rememberGraphicsLayer(); val dark = LocalDark.current
    var at by remember { mutableStateOf(Offset.Zero) }
    val look = remember { Look2() }
    val base = onGloballyPositioned { at = it.positionInRoot() }.clip(RoundedCornerShape(corner))
    if (!g.on) return base.drawBehind { drawRect(solid) }
    return base.drawBehind {
        val r = corner.toPx().coerceAtMost(size.minDimension / 2)
        lens.record { translate(g.origin.x - at.x, g.origin.y - at.y) { drawLayer(g.layer) } }
        lens.renderEffect = look.effect(size, r, 22.dp.toPx(), 5.dp.toPx())
        drawLayer(lens)
        drawRect(tint)
        // La lumière accroche le bord du haut.
        drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.35f else 0.9f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = if (dark) 0.14f else 0.4f))), size = size, cornerRadius = CornerRadius(r), style = Stroke(1.2.dp.toPx()))
    }
}

/** L'effet n'est refait que si la taille change. */
private class Look2 {
    private var of = Size.Zero
    private var kept: androidx.compose.ui.graphics.RenderEffect? = null
    private val shader: Any? = if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(LENS) }.getOrNull() else null
    fun effect(size: Size, radius: Float, depth: Float, blur: Float): androidx.compose.ui.graphics.RenderEffect? {
        if (size != of) { of = size; kept = if (Build.VERSION.SDK_INT >= 31) make(size, radius, depth, blur) else null }
        return kept
    }
    @RequiresApi(31)
    private fun make(size: Size, radius: Float, depth: Float, blur: Float): androidx.compose.ui.graphics.RenderEffect {
        val soft = RenderEffect.createBlurEffect(if (shader == null) blur * 3 else blur, if (shader == null) blur * 3 else blur, Shader.TileMode.CLAMP)
        if (Build.VERSION.SDK_INT < 33 || shader == null) return soft.asComposeRenderEffect()
        val s = shader as RuntimeShader
        s.setFloatUniform("size", size.width, size.height); s.setFloatUniform("radius", radius); s.setFloatUniform("depth", depth)
        return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(s, "content"), soft).asComposeRenderEffect()
    }
}

private const val LENS = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float depth;
float box(float2 p, float2 b) { float2 q = abs(p) - b + radius; return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - radius; }
half4 main(float2 p) {
    float2 c = size * 0.5;
    float2 q = p - c;
    float e = clamp(1.0 + box(q, c) / depth, 0.0, 1.0);
    float2 n = float2(box(q + float2(1.0, 0.0), c) - box(q - float2(1.0, 0.0), c), box(q + float2(0.0, 1.0), c) - box(q - float2(0.0, 1.0), c));
    n = n / max(length(n), 0.001);
    float2 s = p - n * (e * e * e) * depth * 1.1;
    float2 split = n * e * e * 2.5;
    half4 m = content.eval(s);
    half3 k = half3(content.eval(s - split).r, m.g, content.eval(s + split).b);
    k += half3(0.16 * pow(e, 5.0) * max(0.0, dot(n, float2(-0.5, -0.86))));
    return half4(k, 1.0);
}
"""
