package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val HOLO_VARIANT_KEY_PREFIX = "style_"

enum class HoloEffectType {
    PARTICLE_WAVE,
    HEADLIGHT_HALOGEN,
    HEADLIGHT_XENON,
    HEADLIGHT_LED,
    AMBIENT_STRIP,
    WHEEL_SPIN,
    TURBO_FLOW,
    DIAG_PULSE
}

data class HologramStyleVariant(
    val id: String,
    val labelCs: String,
    val subtitleCs: String,
    val badgeText: String,
    val componentTitleCs: String,
    val accentColor: Color,
    val secondaryColor: Color = accentColor,
    val effectType: HoloEffectType = HoloEffectType.PARTICLE_WAVE,
    val spectrumValues: List<Float> = listOf(0.35f, 0.55f, 0.48f, 0.72f, 0.85f, 0.65f, 0.78f, 0.92f)
)

private data class HoloSpark(
    val baseX: Float,
    val baseY: Float,
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val colorMix: Float
)

private val CyanHolo = Color(0xFF00E5FF)
private val EmeraldHolo = Color(0xFF22E568)
private val AmberHolo = Color(0xFFFFB74D)
private val WarmHalogen = Color(0xFFFFC247)
private val XenonCyan = Color(0xFF33D4FF)
private val LedWhiteCyan = Color(0xFFE0FFFF)
private val VioletHolo = Color(0xFFB966FF)
private val OrangeHolo = Color(0xFFFF8A1F)
private val BlueHolo = Color(0xFF2998FF)

fun styleSectionTitleFor(partKey: String): String = when (partKey) {
    "kar_predni_naraznik", "kar_zadni_naraznik" -> "STYL NÁRAZNÍKU"
    "kar_kapota" -> "STYL MASKY / KAPOTY"
    "kar_svetla" -> "TYP OSVĚTLENÍ"
    "kar_kola" -> "STYL KOL"
    "int_dvere_ambient" -> "AMBIENTNÍ PODSVÍCENÍ"
    "int_palubka" -> "PODSVÍCENÍ PALUBKY"
    "int_volant" -> "STYL VOLANTU"
    "int_radio" -> "MULTIMÉDIA / RÁDIO"
    "int_sedacky" -> "PROFIL SEDAČEK"
    else -> "KONFIGURACE DÍLU"
}

fun variantsForPart(partKey: String): List<HologramStyleVariant> = when (partKey) {
    // --- KAROSERIE (dle nahraných schémat Octavia Mk1) ---
    "kar_predni_naraznik" -> listOf(
        HologramStyleVariant(
            id = "facelift",
            labelCs = "1. Čistý Facelift",
            subtitleCs = "Sériový čistý vzhled po faceliftu",
            badgeText = "OEM",
            componentTitleCs = "Čistý Facelift nárazník",
            accentColor = CyanHolo,
            secondaryColor = BlueHolo,
            spectrumValues = listOf(0.42f, 0.52f, 0.58f, 0.64f, 0.62f, 0.68f, 0.72f, 0.74f)
        ),
        HologramStyleVariant(
            id = "rs",
            labelCs = "2. RS verze (vRS)",
            subtitleCs = "Sportovní Škoda Octavia vRS nárazník",
            badgeText = "vRS",
            componentTitleCs = "RS verze nárazník",
            accentColor = EmeraldHolo,
            secondaryColor = CyanHolo,
            spectrumValues = listOf(0.55f, 0.72f, 0.68f, 0.86f, 0.90f, 0.82f, 0.88f, 0.94f)
        ),
        HologramStyleVariant(
            id = "rs_lip",
            labelCs = "3. RS + lízátko",
            subtitleCs = "RS nárazník + sportovní spodní lízátko",
            badgeText = "RS+",
            componentTitleCs = "RS + sportovní lízátko",
            accentColor = Color(0xFF4CF0D0),
            secondaryColor = EmeraldHolo,
            spectrumValues = listOf(0.62f, 0.78f, 0.84f, 0.94f, 0.98f, 0.90f, 0.95f, 1.0f)
        )
    )
    "kar_svetla" -> listOf(
        HologramStyleVariant(
            id = "halogen",
            labelCs = "1. Facelift (Halogen)",
            subtitleCs = "Teplé světlo H4 / OEM parabola (3000K)",
            badgeText = "3000K",
            componentTitleCs = "Facelift Halogen",
            accentColor = WarmHalogen,
            secondaryColor = Color(0xFFFF9100),
            effectType = HoloEffectType.HEADLIGHT_HALOGEN,
            spectrumValues = listOf(0.28f, 0.45f, 0.58f, 0.62f, 0.50f, 0.44f, 0.52f, 0.56f)
        ),
        HologramStyleVariant(
            id = "xenon",
            labelCs = "2. Xenon (OEM D2S)",
            subtitleCs = "Studené čočkové světlo 6000K",
            badgeText = "6000K",
            componentTitleCs = "Xenon OEM D2S",
            accentColor = XenonCyan,
            secondaryColor = Color(0xFF9BE7FF),
            effectType = HoloEffectType.HEADLIGHT_XENON,
            spectrumValues = listOf(0.45f, 0.66f, 0.78f, 0.84f, 0.76f, 0.82f, 0.88f, 0.90f)
        ),
        HologramStyleVariant(
            id = "led_angel",
            labelCs = "3. Tuning LED Angel Eyes",
            subtitleCs = "Upravené světlomety + DRL LED kroužky",
            badgeText = "DRL",
            componentTitleCs = "Tuning LED Angel Eyes + DRL",
            accentColor = LedWhiteCyan,
            secondaryColor = XenonCyan,
            effectType = HoloEffectType.HEADLIGHT_LED,
            spectrumValues = listOf(0.65f, 0.82f, 0.94f, 0.98f, 0.92f, 0.96f, 1.0f, 1.0f)
        )
    )
    "kar_kapota" -> listOf(
        HologramStyleVariant("facelift", "1. Sériová Facelift", "Vertikální OEM žebrování Škoda", "OEM", "Sériová maska Facelift", BlueHolo, CyanHolo),
        HologramStyleVariant("honeycomb", "2. Sportovní Honeycomb", "Černá voštinová maska (včelí plástev)", "SPORT", "Honeycomb maska", EmeraldHolo, CyanHolo)
    )
    "kar_kola" -> listOf(
        HologramStyleVariant("17_sport", "1. 17\" Sportovní Alu", "Letní sada 225/45 R17 · 5×100", "R17", "17\" Sportovní Alu (225/45 R17)", EmeraldHolo, CyanHolo, HoloEffectType.WHEEL_SPIN),
        HologramStyleVariant("15_triton", "2. 15\" Zimní Triton", "Zimní profil 195/65 R15 M+S", "R15", "15\" Triton (195/65 R15 M+S)", CyanHolo, VioletHolo, HoloEffectType.WHEEL_SPIN)
    )
    "kar_zadni_naraznik" -> listOf(
        HologramStyleVariant("facelift", "1. Čistý Facelift", "Klasický hladký zadní nárazník", "OEM", "Čistý Facelift zadní", OrangeHolo, AmberHolo),
        HologramStyleVariant("pdc", "2. Senzory na couvání (PDC)", "Integrované 4× parkovací senzory", "PDC", "Zadní nárazník PDC", CyanHolo, OrangeHolo),
        HologramStyleVariant("difuzor", "3. Difuzor & výfuk vlevo", "Sportovní zadní difuzor + výřez vlevo", "RS", "Sportovní difuzor vlevo", EmeraldHolo, OrangeHolo)
    )

    // --- MOTOR ---
    "motor_baterie" -> listOf(
        HologramStyleVariant("60ah", "60 Ah", "Standardní autobaterie 12V", "60Ah", "Baterie 60 Ah", CyanHolo, EmeraldHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("74ah", "74 Ah TDI", "Zesílená pro 1.9 TDI starty", "74Ah", "Baterie 74 Ah", EmeraldHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("agm", "AGM Start", "Vysoký startovací proud & životnost", "AGM", "Baterie AGM", Color(0xFF4CF0A0), CyanHolo, HoloEffectType.DIAG_PULSE)
    )
    "motor_sani" -> listOf(
        HologramStyleVariant("paper", "OEM Filtr", "Papírová vložka · interval 15k km", "OEM", "Sání OEM", AmberHolo, OrangeHolo, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("cotton", "Bavlněný", "Pratelný filtr s vyšším průtokem", "FLOW", "Sání High-Flow", OrangeHolo, CyanHolo, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("sport", "Cold Air", "Sportovní studené sání vzduchu", "SPORT", "Sport Sání", EmeraldHolo, OrangeHolo, HoloEffectType.TURBO_FLOW)
    )
    "motor_vstriky" -> listOf(
        HologramStyleVariant("81kw", "Série 81 kW", "Originální vstřikovače TDI", "OEM", "Vstřiky 81 kW", BlueHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("sprint520", "Sprint 520", "Vyšší dávka paliva (Stage 1)", "S1", "Trysky Sprint 520", CyanHolo, BlueHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("race783", "Race 783", "Výkonné tuningové vstřikovače", "S2", "Trysky Race 783", EmeraldHolo, CyanHolo, HoloEffectType.DIAG_PULSE)
    )
    "motor_turbo" -> listOf(
        HologramStyleVariant("vnt15", "VNT-15", "Sériové turbo s variabilními lopatkami", "OEM", "Turbo VNT-15", OrangeHolo, AmberHolo, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("gt1749vb", "GT1749VB", "Zesílené turbo z ARL 110 kW", "110kW", "Turbo GT1749VB", CyanHolo, OrangeHolo, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("hybrid", "Hybrid", "Kované kolo kompresoru + Stage 2", "HYB", "Turbo Hybrid", EmeraldHolo, CyanHolo, HoloEffectType.TURBO_FLOW)
    )
    "motor_chladic" -> listOf(
        HologramStyleVariant("std", "Standard", "OEM hliníkový chladič G12", "OEM", "Chladič OEM", WarmHalogen, CyanHolo, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("dual", "Dvouvětrák", "Sestava pro klimatizaci / tažné", "DUAL", "Chladič Dual-Fan", CyanHolo, WarmHalogen, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("fmic", "FMIC +", "Zvětšený intercooler & chlazení", "FMIC", "Chlazení FMIC+", EmeraldHolo, CyanHolo, HoloEffectType.TURBO_FLOW)
    )
    "motor_olej" -> listOf(
        HologramStyleVariant("5w40", "5W-40", "Doporučený pevný interval 10–15k km", "15k", "Olej 5W-40", AmberHolo, WarmHalogen, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("5w30", "5W-30 LL", "Prodloužená specifikace VW 507", "LL", "Olej 5W-30 LL", CyanHolo, AmberHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("10w60", "10W-60", "Vysoká teplotní zátěž & sport", "RACE", "Olej 10W-60", OrangeHolo, AmberHolo, HoloEffectType.DIAG_PULSE)
    )
    "motor_expanzka" -> listOf(
        HologramStyleVariant("g12", "G12", "Klasická růžová chladicí kapalina", "G12", "Směs G12", WarmHalogen, OrangeHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("g12p", "G12+", "Vyšší antikorozní ochrana", "G12+", "Směs G12+", EmeraldHolo, WarmHalogen, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("g13", "G13", "Moderní ekologická směs VW", "G13", "Směs G13", CyanHolo, EmeraldHolo, HoloEffectType.DIAG_PULSE)
    )

    // --- PODVOZEK ---
    "podv_predni" -> listOf(
        HologramStyleVariant("std", "Sériová", "Komfortní uložení ramen", "OEM", "Přední Náprava", CyanHolo, BlueHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("tt", "RS / TT", "Plné silentbloky ramen Audi TT", "RS", "Náprava RS / TT", EmeraldHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("sport", "Sport", "Zesílený stabilizátor & čepy", "SPORT", "Sport Náprava", AmberHolo, CyanHolo, HoloEffectType.DIAG_PULSE)
    )
    "podv_zadni" -> listOf(
        HologramStyleVariant("std", "Sériová", "Klasická zadní torzní příčka", "OEM", "Zadní Náprava", BlueHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("hd", "Combi HD", "Zesílené pružiny pro zatížení", "HD", "Náprava HD", AmberHolo, BlueHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("sport", "Sport", "Snížené uložení + zadní stab.", "SPORT", "Sport Zadní", EmeraldHolo, BlueHolo, HoloEffectType.DIAG_PULSE)
    )
    "podv_brzdy" -> listOf(
        HologramStyleVariant("280", "280 mm", "Sériové kotouče 1.9 TDI 81 kW", "280", "Brzdy 280 mm", Color(0xFFFF6B6B), AmberHolo, HoloEffectType.WHEEL_SPIN),
        HologramStyleVariant("288", "288 mm", "Zesílené přední třmeny FS-III", "288", "Brzdy 288 mm", OrangeHolo, Color(0xFFFF6B6B), HoloEffectType.WHEEL_SPIN),
        HologramStyleVariant("312", "312 mm RS", "Velké kotouče Škoda Octavia RS", "312 RS", "Brzdy 312 mm RS", EmeraldHolo, CyanHolo, HoloEffectType.WHEEL_SPIN)
    )
    "podv_tlumice" -> listOf(
        HologramStyleVariant("std", "Komfort", "Sériové tlumiče a pružiny", "OEM", "Tlumiče OEM", AmberHolo, OrangeHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("b4", "Bilstein B4", "OEM+ stabilita a jistota", "B4", "Bilstein B4", CyanHolo, AmberHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("coil", "Stavitelný", "Výškově stavitelný podvozek", "COIL", "Coilover Sada", EmeraldHolo, CyanHolo, HoloEffectType.DIAG_PULSE)
    )
    "podv_vyfuk" -> listOf(
        HologramStyleVariant("oem", "Sériový", "Tichý provoz s katalyzátorem", "OEM", "Výfuk OEM", WarmHalogen, OrangeHolo, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("inox", "Nerez", "Vyšší odolnost proti korozi", "INOX", "Nerez Výfuk", CyanHolo, WarmHalogen, HoloEffectType.TURBO_FLOW),
        HologramStyleVariant("sport", "Sportovní", "Průchozí tlumič & sytý zvuk", "SPORT", "Sport Výfuk", EmeraldHolo, CyanHolo, HoloEffectType.TURBO_FLOW)
    )
    "podv_rizeni" -> listOf(
        HologramStyleVariant("std", "Standard", "Komfortní tovární sbíhavost", "OEM", "Geometrie OEM", EmeraldHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("rs", "RS Geo", "Ostřejší reakce při nájezdu", "RS", "RS Geometrie", CyanHolo, EmeraldHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("track", "Sport +", "Mírný negativní odklon kol", "SPORT", "Sport Geometrie", VioletHolo, CyanHolo, HoloEffectType.DIAG_PULSE)
    )

    // --- INTERIÉR ---
    "int_volant" -> listOf(
        HologramStyleVariant("4spoke", "4-ramenný", "Klasický sériový volant Škoda", "OEM", "Volant 4-ram.", BlueHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("3rs", "3-ramenný RS", "Sportovní kožený volant RS", "RS", "Volant 3-ram. RS", EmeraldHolo, BlueHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("multi", "Multifunkce", "Ovládání rádia a palubního PC", "MF", "Volant Multifunkce", CyanHolo, BlueHolo, HoloEffectType.DIAG_PULSE)
    )
    "int_palubka" -> listOf(
        HologramStyleVariant("green", "Zelená OEM", "Originální Škoda zelené podsvícení", "OEM", "Podsvícení OEM", EmeraldHolo, CyanHolo, HoloEffectType.AMBIENT_STRIP),
        HologramStyleVariant("white", "Bílá LED", "Moderní čistě bílé budíky", "LED", "Bílé LED Budíky", LedWhiteCyan, CyanHolo, HoloEffectType.AMBIENT_STRIP),
        HologramStyleVariant("cyan", "Cyan HUD", "Sladěné s motivem OctaHUD", "HUD", "Cyan HUD Panel", CyanHolo, Color(0xFFFF3B47), HoloEffectType.AMBIENT_STRIP)
    )
    "int_dvere_ambient" -> listOf(
        HologramStyleVariant("off", "Vypnuto", "Originální dveře bez lišt", "OFF", "Bez Ambientu", Color(0xFF7B8FA6), Color(0xFF455A70), HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("green", "Zelená LED", "Decentní zelené ambientní lišty", "LED", "Ambient Zelená", EmeraldHolo, Color(0xFF4CF0A0), HoloEffectType.AMBIENT_STRIP),
        HologramStyleVariant("cyan", "Cyan / RGB", "Dynamic neon efekt na dveřích", "RGB", "Ambient Cyan", CyanHolo, EmeraldHolo, HoloEffectType.AMBIENT_STRIP)
    )
    "int_radio" -> listOf(
        HologramStyleVariant("oem", "Symphony", "Původní tovární 1-DIN rádio", "OEM", "Škoda Symphony", BlueHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("bt1din", "1-DIN BT", "Základní Bluetooth autorádio", "BT", "Rádio 1-DIN BT", CyanHolo, BlueHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("podofo", "Podofo DSP", "1024×600 displej · OctaHUD & DSP", "HUD", "Podofo OctaHUD", EmeraldHolo, CyanHolo, HoloEffectType.AMBIENT_STRIP)
    )
    "int_sedacky" -> listOf(
        HologramStyleVariant("cloth", "Látka OEM", "Standardní komfortní sedačky", "OEM", "Sedačky Látka", VioletHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("heated", "Vyhřívané", "5stupňový výhřev předních sedadel", "HEAT", "Vyhřívané Sedačky", WarmHalogen, VioletHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("recaro", "RS Recaro", "Polokožené sportovní bočnice", "RS", "Sedačky RS Recaro", EmeraldHolo, VioletHolo, HoloEffectType.DIAG_PULSE)
    )
    "int_obd" -> listOf(
        HologramStyleVariant("kline", "K-Line", "Základní vyčtení chybových kódů", "K", "OBD K-Line", WarmHalogen, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("elm", "ELM327 BT", "Živá telemetrie pro OctaHUD", "BT", "OBD ELM327 BT", EmeraldHolo, CyanHolo, HoloEffectType.DIAG_PULSE),
        HologramStyleVariant("vcds", "VCDS HEX", "Pokročilé kódování & logování", "HEX", "VCDS HEX-V2", CyanHolo, BlueHolo, HoloEffectType.DIAG_PULSE)
    )
    else -> listOf(
        HologramStyleVariant("std", "Série", "Originální konfigurace", "OEM", "Standard", CyanHolo),
        HologramStyleVariant("plus", "Komfort", "Rozšířená konfigurace", "PLUS", "Komfort", EmeraldHolo),
        HologramStyleVariant("rs", "RS / Sport", "Sportovní úprava", "RS", "Sport", OrangeHolo)
    )
}

/**
 * Unified holographic energy particle burst, laser scan wave, and variant-specific beam/FX layer
 * matching the user's reference videos for BOTH bumper/part morphing and headlight modes.
 */
@Composable
fun HologramEnergyEffects(
    variant: HologramStyleVariant,
    morphProgress: Float,
    isDetailView: Boolean,
    activeXFrac: Float,
    activeYFrac: Float,
    isInterierDoor: Boolean,
    showCornerBrackets: Boolean = false,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "holo_fx")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val glow by inf.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )

    val sparks = remember(variant.id) {
        List(44) { i ->
            val seed = (i * 73 + variant.id.hashCode().and(0xFF)) % 100
            val baseX = ((i * 37 + 11) % 92 + 4) / 100f
            val baseY = ((i * 53 + 17) % 78 + 11) / 100f
            val angle = ((seed / 100f) * 2f * PI).toFloat()
            val speed = 0.08f + (i % 5) * 0.032f
            val radius = 1.6f + (i % 4) * 1.15f
            val colorMix = if (i % 3 == 0) 1f else 0f
            HoloSpark(baseX, baseY, angle, speed, radius, colorMix)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val burstIntensity = (1f - morphProgress).coerceIn(0f, 1f)
        val waveX = morphProgress * w
        val primary = variant.accentColor
        val secondary = variant.secondaryColor

        // 1. Variant-specific holographic light/beam animation
        when (variant.effectType) {
            HoloEffectType.HEADLIGHT_HALOGEN -> drawHeadlightBeam(
                w = w, h = h, isDetail = isDetailView,
                coreColor = Color(0xFFFFD86B), beamColor = WarmHalogen,
                glow = glow, isLed = false, isXenon = false
            )
            HoloEffectType.HEADLIGHT_XENON -> drawHeadlightBeam(
                w = w, h = h, isDetail = isDetailView,
                coreColor = Color.White, beamColor = XenonCyan,
                glow = glow, isLed = false, isXenon = true
            )
            HoloEffectType.HEADLIGHT_LED -> drawHeadlightBeam(
                w = w, h = h, isDetail = isDetailView,
                coreColor = Color.White, beamColor = XenonCyan,
                glow = glow, isLed = true, isXenon = false
            )
            HoloEffectType.AMBIENT_STRIP -> {
                val stripAlpha = (0.35f + 0.50f * glow).coerceIn(0f, 1f)
                // Left front door neon strip
                drawLine(
                    brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0f), primary.copy(alpha = stripAlpha), secondary.copy(alpha = stripAlpha))),
                    start = Offset(w * 0.09f, h * 0.56f),
                    end = Offset(w * 0.29f, h * 0.49f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                // Right front door or dashboard strip
                if (isInterierDoor) {
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(secondary.copy(alpha = stripAlpha), primary.copy(alpha = stripAlpha), primary.copy(alpha = 0f))),
                        start = Offset(w * 0.67f, h * 0.49f),
                        end = Offset(w * 0.87f, h * 0.56f),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, primary.copy(alpha = stripAlpha), secondary.copy(alpha = stripAlpha), Color.Transparent)),
                        start = Offset(w * 0.24f, h * 0.34f),
                        end = Offset(w * 0.76f, h * 0.34f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }
            }
            HoloEffectType.WHEEL_SPIN -> {
                val cx = if (isDetailView) w * 0.5f else w * activeXFrac
                val cy = if (isDetailView) h * 0.52f else h * activeYFrac
                val r = if (isDetailView) minOf(w, h) * 0.29f else minOf(w, h) * 0.11f
                drawArc(
                    color = primary.copy(alpha = 0.55f + 0.3f * glow),
                    startAngle = spinDeg,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = secondary.copy(alpha = 0.5f),
                    startAngle = spinDeg + 180f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.18f, cy - r * 1.18f),
                    size = Size(r * 2.36f, r * 2.36f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
            }
            HoloEffectType.TURBO_FLOW -> {
                val baseY = h * activeYFrac
                for (i in 0..5) {
                    val t = ((pulse + i * 0.16f) % 1f)
                    val x = w * (0.14f + t * 0.72f)
                    val y = baseY + sin(t * 2f * PI).toFloat() * (h * 0.055f)
                    drawCircle(
                        color = primary.copy(alpha = (1f - t) * 0.68f),
                        radius = 3.5f + (1f - t) * 3f,
                        center = Offset(x, y)
                    )
                }
            }
            HoloEffectType.PARTICLE_WAVE, HoloEffectType.DIAG_PULSE -> {
                val cx = if (isDetailView) w * 0.5f else w * activeXFrac
                val cy = if (isDetailView) h * 0.55f else h * activeYFrac
                val maxR = if (isDetailView) minOf(w, h) * 0.42f else minOf(w, h) * 0.22f
                drawCircle(
                    color = primary.copy(alpha = (1f - pulse) * 0.34f),
                    radius = maxR * (0.28f + 0.72f * pulse),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f)
                )
            }
        }

        // 2. Signature horizontal laser scan-wave sweeping across the hologram on morph/open
        if (burstIntensity > 0.02f) {
            val scanBandWidth = w * 0.22f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        primary.copy(alpha = burstIntensity * 0.34f),
                        Color.White.copy(alpha = burstIntensity * 0.52f),
                        secondary.copy(alpha = burstIntensity * 0.28f),
                        Color.Transparent
                    ),
                    startX = waveX - scanBandWidth,
                    endX = waveX + scanBandWidth * 0.55f
                ),
                topLeft = Offset.Zero,
                size = size
            )
            // Crisp vertical laser front line
            drawLine(
                color = Color.White.copy(alpha = burstIntensity * 0.78f),
                start = Offset(waveX, 0f),
                end = Offset(waveX, h),
                strokeWidth = 2.4f
            )
        }

        // 3. Persistent subtle ambient cyan scanline drifting slowly vertically
        val ambY = pulse * h
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, primary.copy(alpha = 0.22f), Color.Transparent)
            ),
            start = Offset(0f, ambY),
            end = Offset(w, ambY),
            strokeWidth = 1.6f
        )

        // 4. Holographic spark particle burst (always dramatic on style switch & entry!)
        sparks.forEach { sp ->
            val drift = if (burstIntensity > 0.01f) {
                morphProgress * sp.speed * 1.6f
            } else {
                0f
            }
            val px = (sp.baseX + cos(sp.angleRad) * drift) * w
            val py = (sp.baseY + sin(sp.angleRad) * drift) * h
            val sparkAlpha = if (burstIntensity > 0.02f) {
                (0.32f + burstIntensity * 0.68f).coerceIn(0f, 1f)
            } else {
                // Soft ambient floating motes matching the video's futuristic glow
                (0.14f + 0.16f * sin((pulse * 2f * PI + sp.angleRad).toDouble()).toFloat()).coerceIn(0f, 0.32f)
            }
            val col = if (sp.colorMix > 0.5f) secondary else primary
            drawCircle(
                color = col.copy(alpha = sparkAlpha * 0.45f),
                radius = sp.radius * (if (burstIntensity > 0.02f) 2.5f else 1.6f),
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White.copy(alpha = sparkAlpha * 0.85f),
                radius = sp.radius * 0.72f,
                center = Offset(px, py)
            )
        }

        // 5. Optional corner brackets (disabled for pure frameless 3D holograms)
        if (showCornerBrackets) {
            drawCornerBrackets(w, h, primary.copy(alpha = 0.52f + burstIntensity * 0.42f))
        }
    }
}

private fun DrawScope.drawHeadlightBeam(
    w: Float,
    h: Float,
    isDetail: Boolean,
    coreColor: Color,
    beamColor: Color,
    glow: Float,
    isLed: Boolean,
    isXenon: Boolean
) {
    val originX = if (isDetail) w * 0.46f else w * 0.30f
    val originY = if (isDetail) h * 0.50f else h * 0.58f

    // Expanding volumetric headlight cone
    val beamPath = Path().apply {
        moveTo(originX, originY - h * (if (isDetail) 0.10f else 0.05f))
        lineTo(w, originY - h * (if (isLed) 0.44f else 0.34f))
        lineTo(w, originY + h * (if (isLed) 0.44f else 0.32f))
        lineTo(originX, originY + h * (if (isDetail) 0.10f else 0.05f))
        close()
    }
    drawPath(
        path = beamPath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                coreColor.copy(alpha = glow * (if (isLed) 0.62f else 0.45f)),
                beamColor.copy(alpha = glow * (if (isLed) 0.40f else 0.28f)),
                beamColor.copy(alpha = glow * 0.10f),
                Color.Transparent
            ),
            startX = originX,
            endX = w
        )
    )

    // Projector lens halo
    val lensRadius = if (isDetail) minOf(w, h) * 0.17f else minOf(w, h) * 0.08f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = glow * 0.85f),
                beamColor.copy(alpha = glow * 0.38f),
                Color.Transparent
            ),
            center = Offset(originX, originY),
            radius = lensRadius * 1.85f
        ),
        radius = lensRadius * 1.85f,
        center = Offset(originX, originY)
    )

    if (isXenon || isLed) {
        drawCircle(
            color = coreColor.copy(alpha = 0.72f + 0.22f * glow),
            radius = lensRadius * 0.62f,
            center = Offset(originX, originY),
            style = Stroke(width = if (isLed) 5f else 3.5f)
        )
    }

    // Matrix LED dual projector + crisp DRL strip!
    if (isLed && isDetail) {
        val secondX = originX + w * 0.18f
        val secondY = originY - h * 0.02f
        drawCircle(
            color = Color.White.copy(alpha = 0.78f * glow),
            radius = lensRadius * 0.46f,
            center = Offset(secondX, secondY),
            style = Stroke(width = 4f)
        )
        // Sharp DRL signature strip
        val drlPath = Path().apply {
            moveTo(w * 0.12f, h * 0.72f)
            lineTo(w * 0.66f, h * 0.72f)
            lineTo(w * 0.74f, h * 0.60f)
        }
        drawPath(
            path = drlPath,
            color = Color.White.copy(alpha = 0.78f + 0.2f * glow),
            style = Stroke(width = 5.5f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawCornerBrackets(w: Float, h: Float, color: Color) {
    val len = minOf(w, h) * 0.06f
    val pad = 10f
    val stroke = 2.5f
    // Top-left
    drawLine(color, Offset(pad, pad), Offset(pad + len, pad), stroke)
    drawLine(color, Offset(pad, pad), Offset(pad, pad + len), stroke)
    // Top-right
    drawLine(color, Offset(w - pad - len, pad), Offset(w - pad, pad), stroke)
    drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke)
    // Bottom-left
    drawLine(color, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke)
    drawLine(color, Offset(pad, h - pad - len), Offset(pad, h - pad), stroke)
    // Bottom-right
    drawLine(color, Offset(w - pad - len, h - pad), Offset(w - pad, h - pad), stroke)
    drawLine(color, Offset(w - pad, h - pad - len), Offset(w - pad, h - pad), stroke)
}

/**
 * Video-style bottom-left holographic callout tag with color indicator, subtitle,
 * and mini animated intensity/spectrum curve (like HALOGEN 3000K / XENON 6000K / FULL LED 6500K).
 */
@Composable
fun HologramTelemetryCallout(
    partLabelCs: String,
    variant: HologramStyleVariant,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xE6040B16),
        border = BorderStroke(1.2.dp, variant.accentColor.copy(alpha = 0.85f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(variant.accentColor)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$partLabelCs: ${variant.labelCs.uppercase()}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = variant.accentColor.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = variant.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = variant.accentColor,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = variant.subtitleCs,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Mini holographic spectrum / brightness curve
            Canvas(
                modifier = Modifier
                    .width(54.dp)
                    .height(24.dp)
            ) {
                val vals = variant.spectrumValues
                if (vals.size >= 2) {
                    val stepX = size.width / (vals.size - 1)
                    val path = Path().apply {
                        vals.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val y = size.height * (1f - v.coerceIn(0.08f, 0.96f))
                            if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = variant.accentColor,
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                    )
                    // Subtle baseline ticks
                    vals.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height * (1f - v.coerceIn(0.08f, 0.96f))
                        drawLine(
                            color = variant.accentColor.copy(alpha = 0.26f),
                            start = Offset(x, size.height),
                            end = Offset(x, y),
                            strokeWidth = 1.5f
                        )
                    }
                }
            }
        }
    }
}
