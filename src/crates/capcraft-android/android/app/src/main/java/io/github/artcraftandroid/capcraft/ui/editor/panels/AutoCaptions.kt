package io.github.artcraftandroid.capcraft.ui.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.artcraftandroid.capcraft.ui.common.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.SpeechListener
import io.github.artcraftandroid.capcraft.core.SpeechModel
import io.github.artcraftandroid.capcraft.core.TimelineView
import io.github.artcraftandroid.capcraft.core.captionModels
import io.github.artcraftandroid.capcraft.core.cancelSpeech
import io.github.artcraftandroid.capcraft.core.downloadSpeechModel
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * A look for the captions: fill, outline, plate and shadow, a face - and for the 3D templates the
 * extruded look (gradient face, coloured rim, outer bevel line, halo glow and cast depth) plus a
 * 3D entrance/out/loop animation, all from the 3D Logo Studio presets.
 */
internal class CaptionLook(
    val name: String,
    val color: String = "#ffffff",
    val stroke: String? = null,
    val plate: String? = null,
    val shadow: Boolean = false,
    val family: String? = null,
    val weight: Int = 700,
    val gradient: String? = null,
    val outline: String? = null,
    val outlineWidth: Int = 32,
    val glow: String? = null,
    val glowStrength: Int = 70,
    val glowRange: Int = 45,
    val cast: String? = null,
    val castDistance: Int = 16,
    val castBlur: Int = 5,
    val castAngle: Int = 60,
    val threeD: Boolean = false,
    val anim: String? = null,
)

private val CAPTION_LOOKS = listOf(
    CaptionLook("Default"),
    CaptionLook("Outline", stroke = "#000000"),
    CaptionLook("Yellow", color = "#ffd60a", stroke = "#000000", family = "Montserrat", weight = 900),
    CaptionLook("Boxed", plate = "#000000"),
    CaptionLook("Pink", plate = "#ff2d55"),
    CaptionLook("Bold", shadow = true, family = "Anton", weight = 400),
    CaptionLook("Clean", color = "#000000", plate = "#ffffff"),
    CaptionLook("Soft", shadow = true, family = "Montserrat", weight = 700),
)

/** A 3D caption look from the 3D Logo Studio palette: [light, main, shade] face, bevel line and glow. */
private fun look3d(
    name: String,
    light: String,
    main: String,
    shade: String,
    family: String,
    stroke: String = shade,
    outline: String? = main,
    outlineWidth: Int = 34,
    glow: String? = null,
    glowStrength: Int = 70,
    glowRange: Int = 45,
    cast: String? = shade,
    anim: String = "Giro 3D",
    weight: Int = 400,
) = CaptionLook(
    name = name, color = light, gradient = main, stroke = stroke, family = family, weight = weight,
    outline = outline, outlineWidth = outlineWidth, glow = glow, glowStrength = glowStrength, glowRange = glowRange,
    cast = cast, castDistance = 16, castBlur = 5, castAngle = 60, threeD = true, anim = anim,
)

/** The 3D caption templates, from the 3D Logo Studio text style presets. */
internal val CAPTION_3D_LOOKS = listOf(
    look3d("Lila oro", "#e7c7ff", "#a855ff", "#4b1d9e", "Bowlby One SC", stroke = "#5b21b6", outline = "#ffcb3d", glow = "#e7c7ff", cast = "#2a1259", anim = "Giro 3D"),
    look3d("Marmol oro", "#ffffff", "#f4ece0", "#ffc21a", "Abril Fatface", stroke = "#ffc21a", outline = "#8a6514", glow = "#ffd76a", cast = "#1a1305", anim = "Profundidad 3D", outlineWidth = 28),
    look3d("Plata fuego", "#eef4fb", "#c7d3e0", "#ff5a1f", "Archivo Black", stroke = "#ff5a1f", outline = "#ffffff", glow = "#ff7a2e", cast = "#1b0d08", anim = "Giro tarjeta 3D"),
    look3d("Plata oro", "#f4f7fb", "#ffc21a", "#14161c", "Archivo Black", stroke = "#14161c", outline = "#f4f7fb", glow = "#ffd76a", cast = "#14161c", anim = "Voltereta cubo 3D"),
    look3d("Oro rosa", "#ffe3da", "#ff9a86", "#f4f8ff", "Bowlby One SC", stroke = "#f4f8ff", outline = "#ffffff", glow = "#ffd0c2", cast = "#6b2b22", anim = "Balanceo 3D"),
    look3d("Oro ranchero", "#ffe7a6", "#ffb81f", "#8a4a12", "Bowlby One SC", stroke = "#8a4a12", outline = "#5a2d08", glow = "#ffcf5a", cast = "#2a1404", anim = "Aparicion 3D"),
    look3d("Rosa fiesta", "#ffd6eb", "#ff2f96", "#c4126b", "Bowlby One SC", stroke = "#c4126b", outline = "#ffffff", glow = "#ff6eb8", cast = "#4a0625", anim = "Giro 3D"),
    look3d("Rojo noche", "#ff9aa8", "#e0102f", "#5c0614", "Archivo Black", stroke = "#5c0614", outline = "#ff5a6a", glow = "#ff2a44", cast = "#1f0106", anim = "Caida 3D"),
    look3d("Turquesa", "#c8fff8", "#0fc9c0", "#087a78", "Archivo Black", stroke = "#087a78", outline = "#e8fffd", glow = "#2ff0e6", cast = "#032e2d", anim = "Profundidad 3D"),
    look3d("Oro lujo", "#fff0b8", "#ffc21a", "#a0620c", "Abril Fatface", stroke = "#a0620c", outline = "#6a3d05", glow = "#ffd95a", cast = "#1c1002", anim = "Giro tarjeta 3D"),
    look3d("Cromo", "#ffffff", "#e6eef8", "#8c99a8", "Archivo Black", stroke = "#8c99a8", outline = "#4a5563", glow = "#e6f2ff", cast = "#10151c", anim = "Volteo 3D"),
    look3d("Neon rosa", "#ffd6ee", "#ff2e9a", "#4a0d33", "Bowlby One SC", stroke = "#4a0d33", outline = "#ff2e9a", glow = "#ff2e9a", glowStrength = 90, glowRange = 55, cast = "#2a0518", anim = "Aparicion 3D"),
    look3d("Hielo", "#f0fbff", "#aee6ff", "#57a8dc", "Bebas Neue", stroke = "#57a8dc", outline = "#ffffff", glow = "#9be7ff", cast = "#0a3550", anim = "Caida 3D"),
    look3d("Holografico", "#ffb3e6", "#8fe9ff", "#9a6bff", "Righteous", stroke = "#9a6bff", outline = "#ffffff", glow = "#8fe9ff", cast = "#2a145c", anim = "Balanceo 3D"),
    look3d("Matrix", "#c7ffb8", "#39ff14", "#0a2e14", "Rubik Mono One", stroke = "#0a2e14", outline = "#0a2e14", glow = "#39ff14", glowStrength = 85, cast = "#021004", anim = "Voltereta cubo 3D"),
    look3d("Lava", "#ffe08a", "#ff6a1f", "#2a130c", "Anton", stroke = "#2a130c", outline = "#7a1f00", glow = "#ff3d00", glowStrength = 90, cast = "#120604", anim = "Aparicion 3D"),
    look3d("Synthwave", "#ffe66d", "#ff3ec8", "#2a1266", "Monoton", stroke = "#2a1266", outline = "#2a1266", glow = "#ff3ec8", glowStrength = 85, cast = "#0e0428", anim = "Giro continuo 3D"),
    look3d("Neon azul", "#b8e6ff", "#1280ff", "#0a2a55", "Archivo Black", stroke = "#0a2a55", outline = "#1280ff", glow = "#1280ff", glowStrength = 90, cast = "#041226", anim = "Giro 3D"),
    look3d("Neon verde", "#c7ffd9", "#12d95f", "#0a2e1a", "Archivo Black", stroke = "#0a2e1a", outline = "#12d95f", glow = "#12d95f", glowStrength = 90, cast = "#03140a", anim = "Giro 3D"),
    look3d("Neon amarillo", "#fff4a8", "#ffd21f", "#3a2c05", "Anton", stroke = "#3a2c05", outline = "#ffd21f", glow = "#ffd21f", glowStrength = 90, cast = "#1a1302", anim = "Giro 3D"),
    look3d("Zafiro", "#9bc2ff", "#1447f5", "#0a2180", "Bowlby One SC", stroke = "#0a2180", outline = "#0a2180", glow = "#4d7dff", cast = "#030a2a", anim = "Profundidad 3D"),
    look3d("Rubi", "#ff9db0", "#e60f38", "#6e0818", "Bowlby One SC", stroke = "#6e0818", outline = "#3a020b", glow = "#ff3355", cast = "#1a0105", anim = "Giro tarjeta 3D"),
    look3d("Esmeralda", "#9af5cc", "#0bbf76", "#066b43", "Archivo Black", stroke = "#066b43", outline = "#033d26", glow = "#1ee89a", cast = "#021f13", anim = "Balanceo 3D"),
    look3d("Amatista", "#d5b8ff", "#7f3dff", "#4b1fb5", "Bowlby One SC", stroke = "#4b1fb5", outline = "#2a1070", glow = "#9d6bff", cast = "#150833", anim = "Giro 3D"),
    look3d("Galaxia", "#ffb3f0", "#8f6bff", "#2a145c", "Righteous", stroke = "#2a145c", outline = "#2a145c", glow = "#b388ff", cast = "#0e0522", anim = "Flotacion 3D"),
    look3d("Retro pop", "#ffe27a", "#ff6b3d", "#149ca3", "Bebas Neue", stroke = "#149ca3", outline = "#102a2c", glow = "#ffb347", cast = "#0b2a2c", anim = "Aparicion 3D"),
    look3d("Navidad", "#ffe58a", "#d4142a", "#0e7a4a", "Abril Fatface", stroke = "#0e7a4a", outline = "#0e7a4a", glow = "#ffd447", cast = "#041f12", anim = "Caida 3D"),
    look3d("Madera", "#f0d2b2", "#c98f5c", "#6b3d20", "Abril Fatface", stroke = "#6b3d20", outline = "#4a2712", cast = "#1e0f06", anim = "Volteo 3D"),
    look3d("Oceano", "#c8fbff", "#0f97c4", "#0b5f8a", "Archivo Black", stroke = "#0b5f8a", outline = "#063a57", glow = "#3fd0ff", cast = "#021926", anim = "Profundidad 3D"),
    look3d("Lavanda", "#ece4ff", "#a47cff", "#6244c4", "Bowlby One SC", stroke = "#6244c4", outline = "#3a247e", glow = "#c4b0ff", cast = "#150b33", anim = "Oscilacion 3D"),
    look3d("Menta", "#e0fff5", "#4fe0b4", "#1c8a70", "Righteous", stroke = "#1c8a70", outline = "#0d5746", glow = "#7ff5d0", cast = "#04241d", anim = "Pulsacion 3D"),
    look3d("Rojo imperial", "#ffc21a", "#e00f2e", "#7a0818", "Bowlby One SC", stroke = "#7a0818", outline = "#4a030c", glow = "#ff3b30", cast = "#1e0105", anim = "Giro tarjeta 3D"),
    look3d("Azul electrico", "#8fe4ff", "#0f6dff", "#0a359e", "Archivo Black", stroke = "#0a359e", outline = "#051b55", glow = "#2b8cff", cast = "#030f2e", anim = "Balanceo 3D"),
)

private val ALL_CAPTION_LOOKS = CAPTION_LOOKS + CAPTION_3D_LOOKS

/** The engine's title packages, set from the caption templates. */
private const val P_WORDS = "capcraft.word-reveal"
private const val P_OUTLINE = "capcraft.text-outline"
private const val P_GLOW = "capcraft.text-glow"
private const val P_SHADOW = "capcraft.text-shadow"
private const val P_3D = "capcraft.text-3d"
private val CAPTION_PACKAGES = setOf(P_OUTLINE, P_GLOW, P_SHADOW, "capcraft.text-curve", P_3D)

/** A caption's resting placement, which the animation keys lead to and from. */
private data class CaptionBase(val scale: Double, val x: Double, val y: Double, val rotation: Double, val opacity: Double)

/** One 3D caption animation: the keys per caption and the 3D turn the engine's package adds. */
private data class Caption3DAnim(
    val name: String,
    val mode: Int,
    val ease: List<Double>,
    val seconds: Double = 1.4,
    val loop: Boolean = false,
    val out: Boolean = false,
    val keys: (CaptionBase) -> List<Triple<String, Double, Double>>,
)

private val C_SETTLE = listOf(0.16, 1.0, 0.3, 1.0)
private val C_LEAVE = listOf(0.7, 0.0, 0.84, 0.0)
private val C_CLASSIC = listOf(0.42, 0.0, 0.58, 1.0)

private fun crun(property: String, vararg stops: Pair<Double, Double>) = stops.map { (at, v) -> Triple(property, at, v) }
private fun creverse(of: Caption3DAnim) = { b: CaptionBase -> of.keys(b).map { (p, at, v) -> Triple(p, 1.0 - at, v) } }

private val CAPTION_3D_ANIMS: List<Caption3DAnim> = run {
    val ins = listOf(
        Caption3DAnim("Giro 3D", 0, C_SETTLE) { b -> crun("rotation", 0.0 to b.rotation - 18, 1.0 to b.rotation) + crun("scale", 0.0 to b.scale * 0.86, 1.0 to b.scale) + crun("opacity", 0.0 to 0.0, 0.35 to b.opacity) },
        Caption3DAnim("Volteo 3D", 1, C_SETTLE) { b -> crun("offsetY", 0.0 to b.y + 0.12, 1.0 to b.y) + crun("scale", 0.0 to b.scale * 0.9, 1.0 to b.scale) + crun("opacity", 0.0 to 0.0, 0.35 to b.opacity) },
        Caption3DAnim("Giro tarjeta 3D", 2, C_SETTLE) { b -> crun("rotation", 0.0 to b.rotation - 24, 0.6 to b.rotation + 3, 1.0 to b.rotation) + crun("scale", 0.0 to b.scale * 0.78, 1.0 to b.scale) + crun("opacity", 0.0 to 0.0, 0.25 to b.opacity) },
        Caption3DAnim("Voltereta cubo 3D", 3, C_SETTLE) { b -> crun("rotation", 0.0 to b.rotation - 80, 1.0 to b.rotation) + crun("offsetX", 0.0 to b.x - 0.08, 1.0 to b.x) + crun("scale", 0.0 to b.scale * 0.88, 1.0 to b.scale) + crun("opacity", 0.0 to 0.0, 0.3 to b.opacity) },
        Caption3DAnim("Profundidad 3D", 4, C_SETTLE) { b -> crun("scale", 0.0 to b.scale * 0.3, 0.72 to b.scale * 1.05, 1.0 to b.scale) + crun("offsetY", 0.0 to b.y - 0.04, 0.72 to b.y + 0.008, 1.0 to b.y) + crun("opacity", 0.0 to 0.0, 0.5 to b.opacity) },
        Caption3DAnim("Balanceo 3D", 5, C_SETTLE) { b -> crun("rotation", 0.0 to b.rotation - 32, 0.62 to b.rotation + 4, 1.0 to b.rotation) + crun("offsetX", 0.0 to b.x - 0.12, 1.0 to b.x) + crun("scale", 0.0 to b.scale * 0.9, 1.0 to b.scale) + crun("opacity", 0.0 to 0.0, 0.4 to b.opacity) },
        Caption3DAnim("Aparicion 3D", 6, C_SETTLE) { b -> crun("scale", 0.0 to b.scale * 0.35, 0.58 to b.scale * 1.14, 0.8 to b.scale * 0.97, 1.0 to b.scale) + crun("opacity", 0.0 to 0.0, 0.22 to b.opacity) },
        Caption3DAnim("Caida 3D", 7, C_SETTLE) { b -> crun("offsetY", 0.0 to b.y - 0.55, 0.68 to b.y + 0.04, 0.85 to b.y - 0.015, 1.0 to b.y) + crun("rotation", 0.0 to b.rotation - 38, 0.7 to b.rotation + 6, 1.0 to b.rotation) + crun("opacity", 0.0 to 0.0, 0.32 to b.opacity) },
        Caption3DAnim("Flotacion 3D", 18, C_CLASSIC, seconds = 1.4, loop = true) { b -> crun("offsetY", 0.0 to b.y, 0.25 to b.y - 0.022, 0.5 to b.y, 0.75 to b.y + 0.022, 1.0 to b.y) },
        Caption3DAnim("Oscilacion 3D", 19, C_CLASSIC, seconds = 1.4, loop = true) { b -> crun("rotation", 0.0 to b.rotation, 0.25 to b.rotation - 5, 0.5 to b.rotation, 0.75 to b.rotation + 5, 1.0 to b.rotation) },
        Caption3DAnim("Pulsacion 3D", 20, C_CLASSIC, seconds = 1.2, loop = true) { b -> crun("scale", 0.0 to b.scale, 0.5 to b.scale * 1.06, 1.0 to b.scale) },
        Caption3DAnim("Giro continuo 3D", 16, C_CLASSIC, seconds = 1.8, loop = true) { _ -> emptyList() },
        Caption3DAnim("Giro vertical 3D", 17, C_CLASSIC, seconds = 1.8, loop = true) { _ -> emptyList() },
    )
    fun out(name: String, mode: Int, of: String): Caption3DAnim {
        val base = ins.first { it.name == of }
        return Caption3DAnim(name, mode, C_LEAVE, out = true, keys = creverse(base))
    }
    ins + listOf(
        out("Salida giro 3D", 8, "Giro 3D"),
        out("Salida volteo 3D", 9, "Volteo 3D"),
        out("Salida tarjeta 3D", 10, "Giro tarjeta 3D"),
        out("Salida cubo 3D", 11, "Voltereta cubo 3D"),
        out("Salida profundidad 3D", 12, "Profundidad 3D"),
        out("Salida balanceo 3D", 13, "Balanceo 3D"),
        out("Salida aparicion 3D", 14, "Aparicion 3D"),
        out("Salida caida 3D", 15, "Caida 3D"),
    )
}

private fun captionAnim(name: String?): Caption3DAnim =
    CAPTION_3D_ANIMS.firstOrNull { it.name == name } ?: CAPTION_3D_ANIMS.first()

private fun captionBase(clip: JSONObject) = CaptionBase(
    clip.optDouble("scale", 1.0), clip.optDouble("offsetX", 0.0), clip.optDouble("offsetY", 0.0),
    clip.optDouble("rotation", 0.0), clip.optDouble("opacity", 1.0),
)

/** A `#rrggbb` colour as the engine's packages pack it. */
private fun packColour(hex: String): Double =
    runCatching { ((android.graphics.Color.parseColor(hex).toLong() and 0xFFFFFF) shl 8 or 0xFF).toDouble() }.getOrDefault(255.0)

private fun animSpanSec(anim: Caption3DAnim, duration: Double): Double {
    val dur = duration.coerceAtLeast(0.1)
    return if (anim.loop) {
        val rounds = (dur / anim.seconds.coerceAtLeast(0.2)).toInt().coerceIn(1, 60).coerceAtLeast(1)
        dur / rounds
    } else kotlin.math.min(0.45, dur * 0.55)
}

/** The caption's effect chain with [look]'s style packages, any 3D turn last, other packages kept. */
private fun captionChain(clip: JSONObject, look: CaptionLook, anim: Caption3DAnim?, base: CaptionBase, duration: Double): JSONArray {
    val old = clip.optJSONArray("videoEffects") ?: JSONArray()
    val words = JSONArray()
    val rest = JSONArray()
    for (i in 0 until old.length()) {
        val link = old.getJSONObject(i)
        val id = link.optString("id")
        if (id in CAPTION_PACKAGES) continue
        if (id == P_WORDS) words.put(link) else rest.put(link)
    }
    val next = JSONArray()
    for (i in 0 until words.length()) next.put(words.get(i))
    if (look.outline != null) next.put(JSONObject().put("id", P_OUTLINE).put("params", JSONObject().put("color", packColour(look.outline)).put("width", look.outlineWidth)))
    if (look.glow != null) next.put(JSONObject().put("id", P_GLOW).put("params", JSONObject().put("color", packColour(look.glow)).put("strength", look.glowStrength).put("range", look.glowRange)))
    if (look.cast != null) next.put(JSONObject().put("id", P_SHADOW).put("params", JSONObject().put("color", packColour(look.cast)).put("opacity", 82).put("blur", look.castBlur).put("distance", look.castDistance).put("angle", look.castAngle)))
    for (i in 0 until rest.length()) next.put(rest.get(i))
    if (look.threeD && anim != null) {
        next.put(
            JSONObject().put("id", P_3D).put(
                "params",
                JSONObject().put("mode", anim.mode).put("span", animSpanSec(anim, duration)).put("perspective", 100)
                    .put("pivot_x", (0.5 + base.x).coerceIn(0.05, 0.95)).put("pivot_y", (0.5 + base.y).coerceIn(0.05, 0.95)),
            ),
        )
    }
    return next
}

private val KEYED = listOf("opacity", "scale", "offsetX", "offsetY", "rotation", "stretchX", "stretchY")

/** Keys for [anim] on the caption [id]: cleared first, then an in, an out or loops across the clip. */
private fun captionAnimationOps(clip: JSONObject, clipId: String, anim: Caption3DAnim, duration: Double, batch: JSONArray) {
    for (p in KEYED) batch.put(JSONObject().put("op", "clearClipKeys").put("clipId", clipId).put("property", p))
    val base = captionBase(clip)
    val dur = duration.coerceAtLeast(0.1)
    fun lay(from: Double, span: Double) {
        anim.keys(base).forEach { (property, at, value) ->
            batch.put(
                JSONObject().put("op", "setClipKey").put("clipId", clipId).put("property", property)
                    .put("at", (from + at * span).coerceIn(0.0, 1.0)).put("value", value).put("ease", JSONArray(anim.ease)),
            )
        }
    }
    if (anim.loop) {
        val rounds = (dur / anim.seconds.coerceAtLeast(0.2)).toInt().coerceIn(1, 60).coerceAtLeast(1)
        for (i in 0 until rounds) lay(i.toDouble() / rounds, 1.0 / rounds)
    } else {
        val span = (animSpanSec(anim, dur) / dur).coerceIn(0.02, 1.0)
        if (anim.out) lay(1.0 - span, span) else lay(0.0, span)
    }
}

/** The timeline's captions, as Auto captions and the caption files keep their ids. */
private fun captionIds(vm: EditorViewModel): List<String> =
    runCatching { vm.session?.extra("capcraftCaptions")?.takeIf { it.isNotBlank() }?.let(::JSONArray) }.getOrNull()
        ?.let { ids -> (0 until ids.length()).map { ids.optString(it) } }
        ?.filter { vm.clipJson(it) != null }
        .orEmpty()

/** [look] put on every caption, in one step; true when there were any. */
private fun dressCaptions(vm: EditorViewModel, look: CaptionLook): Boolean {
    val batch = JSONArray()
    val anim = if (look.threeD) captionAnim(look.anim) else null
    captionIds(vm).forEach { id ->
        val clip = vm.clipJson(id) ?: return@forEach
        val text = clip.optJSONObject("text") ?: return@forEach
        val dur = clip.optDouble("duration", 1.0)
        val base = captionBase(clip)
        text.put("color", look.color)
        text.put("gradient", look.gradient ?: "")
        if (look.stroke != null) {
            text.put("strokeWidth", if (look.threeD) 0.006 else 0.004)
            text.put("strokeColor", look.stroke)
        } else {
            text.put("strokeWidth", 0.0)
        }
        text.put("background", look.plate ?: "")
        text.put("shadow", look.shadow)
        look.family?.let { text.put("fontFamily", it) }
        text.put("fontWeight", look.weight)
        batch.put(JSONObject().put("op", "updateClip").put("clipId", id).put("patch", JSONObject().put("text", text).put("videoEffects", captionChain(clip, look, anim, base, dur))))
        if (anim != null) captionAnimationOps(clip, id, anim, dur, batch) else for (p in KEYED) batch.put(JSONObject().put("op", "clearClipKeys").put("clipId", id).put("property", p))
    }
    if (batch.length() > 0) vm.edit { applyBatch(batch.toString()) }
    return batch.length() > 0
}

/** [anim] put on every caption whatever its look, keeping the look's fill and effect packages. */
private fun animateCaptions(vm: EditorViewModel, anim: Caption3DAnim): Boolean {
    val batch = JSONArray()
    captionIds(vm).forEach { id ->
        val clip = vm.clipJson(id) ?: return@forEach
        val dur = clip.optDouble("duration", 1.0)
        val base = captionBase(clip)
        val old = clip.optJSONArray("videoEffects") ?: JSONArray()
        val next = JSONArray()
        for (i in 0 until old.length()) {
            val link = old.getJSONObject(i)
            if (link.optString("id") != P_3D) next.put(link)
        }
        next.put(
            JSONObject().put("id", P_3D).put(
                "params",
                JSONObject().put("mode", anim.mode).put("span", animSpanSec(anim, dur)).put("perspective", 100)
                    .put("pivot_x", (0.5 + base.x).coerceIn(0.05, 0.95)).put("pivot_y", (0.5 + base.y).coerceIn(0.05, 0.95)),
            ),
        )
        batch.put(JSONObject().put("op", "updateClip").put("clipId", id).put("patch", JSONObject().put("videoEffects", next)))
        captionAnimationOps(clip, id, anim, dur, batch)
    }
    if (batch.length() > 0) vm.edit { applyBatch(batch.toString()) }
    return batch.length() > 0
}

/** One 3D look put on a single title clip from the text panel, with its 3D turn and keys. */
internal fun apply3dTitle(vm: EditorViewModel, clipId: String, look: CaptionLook, style: JSONObject): JSONObject {
    val clip = vm.clipJson(clipId) ?: return style
    val next = JSONObject(style.toString())
    next.put("color", look.color)
    next.put("gradient", look.gradient ?: "")
    if (look.stroke != null) {
        next.put("strokeWidth", 0.006)
        next.put("strokeColor", look.stroke)
    } else {
        next.put("strokeWidth", 0.0)
    }
    next.put("background", look.plate ?: "")
    next.put("shadow", false)
    look.family?.let { next.put("fontFamily", it) }
    next.put("fontWeight", look.weight)
    val anim = captionAnim(look.anim)
    val dur = clip.optDouble("duration", 3.0)
    val base = captionBase(clip)
    val batch = JSONArray()
    batch.put(
        JSONObject().put("op", "updateClip").put("clipId", clipId)
            .put("patch", JSONObject().put("text", next).put("videoEffects", captionChain(clip, look, anim, base, dur))),
    )
    captionAnimationOps(clip, clipId, anim, dur, batch)
    vm.command(JSONObject().put("op", "batch").put("commands", batch), "word-art")
    return next
}

/** Takes the 3D turn's keys off a title when a classic look takes its place. */
internal fun clear3dTitleKeys(vm: EditorViewModel, clipId: String) {
    val batch = JSONArray()
    for (p in KEYED) batch.put(JSONObject().put("op", "clearClipKeys").put("clipId", clipId).put("property", p))
    if (batch.length() > 0) vm.command(JSONObject().put("op", "batch").put("commands", batch), "word-art")
}

/**
 * Caption templates: the 3D looks from the 3D Logo Studio presets (letters, colours, bevel, glow,
 * depth and a 3D animation together), the classic looks, and the 3D animations on their own. One
 * tap puts the choice on every caption at once. The looks always show, so the styles can be
 * browsed before any caption is made.
 */
@Composable
fun CaptionTemplatesPanel(vm: EditorViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf("") }
    val any = remember(vm.timeline?.revision) { captionIds(vm).isNotEmpty() }
    fun needCaptions() {
        vm.message = "Primero crea subtítulos (Subtítulos > Automáticos, Escribir o Importar)"
    }
    PanelFrame("Caption templates", vm, height = 340.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (!any) {
                Text(
                    "Aún no hay subtítulos: crea uno y toca aquí un estilo 3D para aplicarlo a todos.",
                    style = Type.Small.copy(color = Palette.Accent),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3D", "Clásicos", "Animación 3D").forEachIndexed { i, label ->
                    val on = tab == i
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) Palette.Accent else Color(0xFF3A3A3A))
                            .clickable { tab = i }.padding(horizontal = 12.dp, vertical = 7.dp),
                    ) { Text(label, style = Type.Small.copy(color = if (on) Palette.OnAccent else Palette.Text, fontWeight = FontWeight.Bold)) }
                }
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> CAPTION_3D_LOOKS.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { l ->
                                Caption3DChip(l, chosen == l.name, Modifier.weight(1f)) {
                                    chosen = l.name
                                    if (any) dressCaptions(vm, l) else needCaptions()
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    1 -> CAPTION_LOOKS.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { l ->
                                LookChip(l, chosen == l.name) {
                                    chosen = l.name
                                    if (any) dressCaptions(vm, l) else needCaptions()
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.size(78.dp)) }
                        }
                    }
                    else -> CAPTION_3D_ANIMS.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { a ->
                                val on = chosen == "anim:" + a.name
                                Box(
                                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(8.dp))
                                        .background(if (on) Palette.Accent else Color(0xFF3A3A3A))
                                        .border(if (on) 2.dp else 0.dp, Color.White, RoundedCornerShape(8.dp))
                                        .clickable {
                                            chosen = "anim:" + a.name
                                            if (any) animateCaptions(vm, a) else needCaptions()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(a.name, style = Type.Small.copy(color = if (on) Palette.OnAccent else Palette.Text, fontWeight = FontWeight.Bold), maxLines = 2)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

/** A 3D template's tile: "Aa" in the look's gradient, rim, outline and glow, with its name under. */
@Composable
private fun Caption3DChip(l: CaptionLook, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val faces = rememberFontFaces().toMap()
    val face = l.family?.let { faces[it] }
    val top = runCatching { Color(android.graphics.Color.parseColor(l.color)) }.getOrDefault(Color.White)
    val bottom = runCatching { Color(android.graphics.Color.parseColor(l.gradient ?: l.color)) }.getOrDefault(top)
    val stroke = l.stroke?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(Color.Black) }
    val outline = l.outline?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(Color.White) }
    val glow = l.glow?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(Color.White) }
    Column(
        modifier.height(84.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF3A3A3A))
            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.height(42.dp), contentAlignment = Alignment.Center) {
            val base = Type.BodyStrong.copy(fontSize = 22.sp, fontFamily = face, fontWeight = FontWeight(l.weight))
            if (glow != null) {
                Text("Aa", style = base.copy(color = glow.copy(alpha = 0.85f), shadow = androidx.compose.ui.graphics.Shadow(glow, androidx.compose.ui.geometry.Offset.Zero, 16f)))
            }
            if (outline != null) {
                Text("Aa", style = base.copy(color = outline, drawStyle = Stroke(width = 10f, join = androidx.compose.ui.graphics.StrokeJoin.Round)))
            }
            if (stroke != null) {
                Text("Aa", style = base.copy(color = stroke, drawStyle = Stroke(width = 5f, join = androidx.compose.ui.graphics.StrokeJoin.Round)))
            }
            Text("Aa", style = base.copy(brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(top, bottom))))
        }
        Text(l.name, style = Type.Tiny.copy(color = Palette.Text), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 3.dp))
    }
}

/** The language a caption model hears, as the sheet names it. */
private fun languageOf(m: SpeechModel): String = when (m.id) {
    "tiny" -> "Auto detect (fast)"
    "base" -> "Auto detect"
    "base.en" -> "English"
    else -> m.label
}

/**
 * Auto captions, laid out as the reference's sheet over a dimmed preview: what is heard, the
 * spoken language, a look for the captions, and one Generate button. Everything runs on the
 * phone; a model is downloaded the first time it is chosen. With [lyrics] it is Auto lyrics: the
 * voice is cleaned out of the music first, so what is sung is heard.
 */
@Composable
fun AutoCaptionsSheet(vm: EditorViewModel, lyrics: Boolean = false) {
    val scope = rememberCoroutineScope()
    var models by remember { mutableStateOf<List<SpeechModel>>(emptyList()) }
    var model by remember { mutableIntStateOf(0) }
    var choosing by remember { mutableStateOf(false) }
    var look by remember { mutableIntStateOf(0) }
    var job by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    // set by a finished download, so generating follows on its own
    var then by remember { mutableStateOf(false) }
    val existing = remember(vm.timeline?.revision) { runCatching { vm.session?.captionCount()?.toInt() }.getOrNull() ?: 0 }
    var replace by remember { mutableStateOf(true) }
    // the captions in English too, under what is said
    var english by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        models = withContext(Threads.thumbnails) {
            runCatching { captionModels().filter { it.id == "tiny" || it.id == "base" || it.id == "base.en" } }.getOrDefault(emptyList())
        }
    }
    DisposableEffect(Unit) { onDispose { if (job != null) runCatching { cancelSpeech() } } }

    /** The chosen look put on every caption the timeline lists. */
    fun dress() {
        if (look != 0) ALL_CAPTION_LOOKS.getOrNull(look)?.let { dressCaptions(vm, it) }
    }

    val listener = remember {
        object : SpeechListener {
            override fun onProgress(fraction: Float, stage: String) {
                scope.launch(Dispatchers.Main) {
                    val label = when (stage) {
                        "download" -> "Downloading"
                        "unpack" -> "Unpacking"
                        "read" -> "Reading the sound"
                        "load" -> "Loading"
                        // lyrics: the voice parted from the music before it is heard
                        "work" -> "Separating the voice"
                        else -> "Recognizing"
                    }
                    job = label to fraction
                }
            }

            override fun onDone(result: TimelineView?) {
                scope.launch(Dispatchers.Main) {
                    job = null
                    if (result != null) {
                        vm.applyView(result)
                        dress()
                        vm.panel = null
                        vm.message = "Captions added"
                    } else {
                        then = true
                        refresh++
                    }
                }
            }

            override fun onFailed(message: String) {
                scope.launch(Dispatchers.Main) {
                    job = null
                    vm.message = message
                }
            }
        }
    }

    fun generate() {
        val m = models.getOrNull(model) ?: return
        if (!m.downloaded) {
            job = "Downloading" to 0f
            runCatching { downloadSpeechModel(m.id, m.family, listener) }.onFailure { job = null; vm.message = it.userMessage }
            return
        }
        val s = vm.session ?: return
        job = "Reading the sound" to 0f
        scope.launch(Threads.commands) {
            runCatching {
                if (lyrics) s.autoLyrics(m.id, replace && existing > 0, listener)
                else if (english && !m.id.endsWith(".en")) s.bilingualCaptions(m.id, replace && existing > 0, listener)
                else s.autoCaptions(m.id, replace && existing > 0, listener)
            }
                .onFailure { e -> launch(Dispatchers.Main) { job = null; vm.message = e.userMessage } }
        }
    }
    LaunchedEffect(models) {
        if (then && models.getOrNull(model)?.downloaded == true) {
            then = false
            generate()
        }
    }

    Box(Modifier.fillMaxSize()) {
        // the dimmed picture behind; a tap there closes the sheet
        Box(
            Modifier.fillMaxSize().background(Color(0x99000000))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (job == null) vm.panel = null },
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).background(Palette.DockSelected)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 14.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) {
                Text(if (lyrics) "Auto lyrics" else "Auto captions", style = Type.BodyStrong.copy(fontSize = 17.sp, color = Palette.Text))
                Box(
                    Modifier.align(Alignment.CenterEnd).size(40.dp).clickable {
                        if (job != null) runCatching { cancelSpeech() }
                        vm.panel = null
                    },
                    contentAlignment = Alignment.CenterEnd,
                ) { Glyph(LucideIcons.X, Palette.Text, size = 24.dp, description = "Close") }
            }
            Card {
                SheetRow(LucideIcons.ScanText, "Generate from", "All sound", chevron = false) {}
            }
            Spacer(Modifier.height(12.dp))
            Card {
                val m = models.getOrNull(model)
                SheetRow(LucideIcons.Languages, "Spoken language", m?.let(::languageOf) ?: "…", chevron = true, open = choosing) { choosing = !choosing }
                if (choosing) {
                    models.forEachIndexed { i, option ->
                        Row(
                            Modifier.fillMaxWidth().height(44.dp).clickable { model = i; choosing = false }.padding(start = 48.dp, end = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(languageOf(option), style = Type.Body.copy(color = if (i == model) Palette.Accent else Palette.Text), modifier = Modifier.weight(1f))
                            Text(
                                mb(option.sizeBytes) + if (option.downloaded) "" else "  ↓",
                                style = Type.Small.copy(color = Palette.TextSecondary),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Card {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(LucideIcons.Captions, Palette.Text, size = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Style", style = Type.Body.copy(fontSize = 16.sp, color = Palette.Text))
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ALL_CAPTION_LOOKS.forEachIndexed { i, l -> LookChip(l, i == look) { look = i } }
                }
            }
            if (!lyrics && models.getOrNull(model)?.id?.endsWith(".en") == false) {
                Spacer(Modifier.height(12.dp))
                Card {
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).clickable {
                                english = !english
                                // the fast model mishears other languages too often to put them into English
                                if (english && models.getOrNull(model)?.id == "tiny") models.indexOfFirst { it.id == "base" }.takeIf { it >= 0 }?.let { model = it }
                            }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.Languages, Palette.Text, size = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Add English translation", style = Type.Body.copy(fontSize = 16.sp, color = Palette.Text), modifier = Modifier.weight(1f))
                        Switch(english)
                    }
                }
            }
            if (existing > 0) {
                Spacer(Modifier.height(12.dp))
                Card {
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).clickable { replace = !replace }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.Replace, Palette.Text, size = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Replace current captions", style = Type.Body.copy(fontSize = 16.sp, color = Palette.Text), modifier = Modifier.weight(1f))
                        Switch(replace)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            val running = job
            Box(
                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(8.dp)).background(if (running == null) Palette.Accent else Color(0xFF3A3A3A))
                    .clickable(enabled = running == null && models.isNotEmpty()) { generate() },
                contentAlignment = Alignment.Center,
            ) {
                if (running != null) {
                    // the share done fills the button from the left
                    Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(running.second.coerceIn(0f, 1f)).height(46.dp).background(Palette.Accent.copy(alpha = 0.55f)))
                }
                val m = models.getOrNull(model)
                Text(
                    when {
                        running != null -> "${running.first} ${(running.second * 100).toInt()}%"
                        m != null && !m.downloaded -> "Download and generate (${mb(m.sizeBytes)})"
                        else -> "Generate"
                    },
                    style = Type.BodyStrong.copy(fontSize = 16.sp, color = if (running == null) Palette.OnAccent else Palette.Text),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (running != null) "Tap the cross to stop" else "Made on this phone; nothing is uploaded.",
                style = Type.Tiny.copy(color = Palette.TextSecondary),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/** A rounded card on the sheet. */
@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF2E2E2E))) { content() }
}

/** One setting on the sheet: an icon, its name, and what it is set to, with a chevron when it opens. */
@Composable
private fun SheetRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, chevron: Boolean, open: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).clickable(enabled = chevron, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(icon, Palette.Text, size = 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, style = Type.Body.copy(fontSize = 16.sp, color = Palette.Text), modifier = Modifier.weight(1f))
        Text(value, style = Type.Body.copy(color = Palette.TextSecondary))
        if (chevron) {
            Spacer(Modifier.width(4.dp))
            Glyph(if (open) LucideIcons.ChevronDown else LucideIcons.ChevronRight, Palette.TextSecondary, size = 18.dp)
        }
    }
}

/** A caption look's tile: sample words drawn in it, ringed when chosen. */
@Composable
private fun LookChip(l: CaptionLook, selected: Boolean, onClick: () -> Unit) {
    val faces = rememberFontFaces().toMap()
    Box(
        Modifier.size(78.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF3A3A3A))
            .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (l.name == "Default") {
            Text("Default", style = Type.Body.copy(color = Palette.Text))
            return@Box
        }
        val colour = runCatching { Color(android.graphics.Color.parseColor(l.color)) }.getOrDefault(Color.White)
        if (l.gradient != null) {
            val bottom = runCatching { Color(android.graphics.Color.parseColor(l.gradient)) }.getOrDefault(colour)
            val outline = l.outline?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(Color.White) }
            val glow = l.glow?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(Color.White) }
            val base = Type.BodyStrong.copy(fontSize = 24.sp, fontWeight = FontWeight(l.weight), fontFamily = l.family?.let { faces[it] })
            if (glow != null) {
                Text("Aa", style = base.copy(color = glow.copy(alpha = 0.85f), shadow = androidx.compose.ui.graphics.Shadow(glow, androidx.compose.ui.geometry.Offset.Zero, 16f)))
            }
            if (outline != null) {
                Text("Aa", style = base.copy(color = outline, drawStyle = Stroke(width = 8f)))
            }
            if (l.stroke != null) {
                val sc = runCatching { Color(android.graphics.Color.parseColor(l.stroke)) }.getOrDefault(Color.Black)
                Text("Aa", style = base.copy(color = sc, drawStyle = Stroke(width = 4f)))
            }
            Text("Aa", style = base.copy(brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(colour, bottom))))
            Text(l.name, style = Type.Tiny.copy(color = Palette.Text, fontSize = 9.sp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 2.dp))
            return@Box
        }
        Box(
            Modifier.clip(RoundedCornerShape(3.dp)).background(l.plate?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Color.Transparent)
                .padding(horizontal = 4.dp, vertical = 1.dp),
        ) {
            val base = Type.BodyStrong.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight(l.weight),
                fontFamily = l.family?.let { faces[it] },
                shadow = if (l.shadow) androidx.compose.ui.graphics.Shadow(Color(0xCC000000), androidx.compose.ui.geometry.Offset(2f, 3f), 6f) else null,
            )
            if (l.stroke != null) {
                Text("Hi there", style = base.copy(color = Color(android.graphics.Color.parseColor(l.stroke)), drawStyle = Stroke(width = 5f), shadow = null))
            }
            Text("Hi there", style = base.copy(color = colour))
        }
    }
}

/** A small on/off switch drawn as the editor's others are. */
@Composable
private fun Switch(on: Boolean) {
    Box(
        Modifier.size(40.dp, 24.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Palette.Accent else Color(0xFF555555)).padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(18.dp).clip(CircleShape).background(Color.White)) }
}

private fun mb(bytes: ULong): String = "%.0f MB".format(bytes.toLong() / 1_048_576.0)
