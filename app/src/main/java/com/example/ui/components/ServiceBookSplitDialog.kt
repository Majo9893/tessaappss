package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OctaviaCatalogPart
import com.example.data.ServiceBookEntry
import com.example.ui.theme.LocalHudPalette
import com.example.ui.theme.StatusConnected
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared Split-Screen Hologram Detail & Servisní kniha across ALL 5 Info 360° modules:
 * - Left 50%: REAL Octavia Mk1 holographic schematic cropped precisely to ONLY the selected part/variant
 *             (smooth crossfade, laser scan wave, particles, NO ugly box frames, live T10 wiring on el_predni!)
 * - Right 50%: 3 required tabs for every component:
 *     0 = Info o dílu     (specs, OEM code, pinout/notes + live variant selector morphing left hologram)
 *     1 = Údržba          (service interval, inspection points, last maintenance)
 *     2 = Servisní oprava (new repair/service book form + persisted history)
 */
@Composable
fun ServiceBookSplitContent(
    part: OctaviaCatalogPart,
    subsystemTitleCs: String,
    fallbackImageRes: Int,
    vehicleModel: String,
    defaultOdometerKm: String,
    savedVariantId: String,
    partEntries: List<ServiceBookEntry>,
    onBackToSchematic: () -> Unit,
    onSaveVariant: (partKey: String, variantId: String) -> Unit,
    onAddServiceEntry: (
        partKey: String,
        partLabelCs: String,
        dateText: String,
        odometerKm: String,
        description: String,
        costCzk: String,
        nextServiceNote: String
    ) -> Unit,
    onDeleteServiceEntry: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHudPalette.current
    val isPreview = LocalInspectionMode.current

    val partVariants = remember(part.key) { variantsForPart(part.key) }
    val resolvedDefault = remember(partVariants, savedVariantId) {
        partVariants.firstOrNull { it.id == savedVariantId } ?: partVariants.last()
    }
    var selectedVariantId by remember(part.key, savedVariantId) { mutableStateOf(resolvedDefault.id) }
    val activeVariant = remember(partVariants, selectedVariantId) {
        partVariants.firstOrNull { it.id == selectedVariantId } ?: partVariants.first()
    }

    var rightTab by remember(part.key) { mutableIntStateOf(0) }
    var morphNonce by remember(part.key) { mutableIntStateOf(0) }
    var confirmText by remember(part.key) { mutableStateOf<String?>(null) }

    val detailZoom = remember(part.key) { Animatable(0.84f) }
    val morphWave = remember { Animatable(0f) }

    LaunchedEffect(part.key, selectedVariantId, morphNonce) {
        morphWave.snapTo(0f)
        morphWave.animateTo(1f, animationSpec = tween(durationMillis = 860, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(part.key) {
        detailZoom.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
    }

    // Resolve SINGLE cropped real Octavia hologram diagram (never shows all 3 cars or whole grid!)
    val cropSpec = remember(part.key, selectedVariantId, fallbackImageRes) {
        cropSpecForSplitPart(part.key, selectedVariantId, fallbackImageRes)
    }

    val todayFormatted = remember {
        SimpleDateFormat("d. M. yyyy", Locale.forLanguageTag("cs-CZ")).format(Date())
    }
    var dateInput by remember(part.key) { mutableStateOf(todayFormatted) }
    var odoInput by remember(part.key, defaultOdometerKm) { mutableStateOf(defaultOdometerKm) }
    var descInput by remember(part.key) { mutableStateOf("") }
    var costInput by remember(part.key) { mutableStateOf("") }
    var nextInput by remember(part.key) { mutableStateOf("") }
    var savedBannerVisible by remember(part.key) { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT 50%: Pure empty dark background showing ONLY the selected cropped real Octavia Mk1 part hologram
        Box(
            modifier = Modifier
                .weight(0.50f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF01040A))
        ) {
            if (isPreview) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(part.labelCs, color = part.color)
                }
            } else {
                Crossfade(
                    targetState = cropSpec,
                    animationSpec = tween(420),
                    label = "split_real_holo_crop"
                ) { spec ->
                    CroppedHologramImage(
                        resId = spec.resId,
                        crop = spec.crop,
                        contentDescription = "Hologram dílu ${part.labelCs}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF01040A))
                            .padding(
                                start = if (part.key == "el_predni") 64.dp else 10.dp,
                                top = 10.dp,
                                end = 10.dp,
                                bottom = 10.dp
                            )
                            .graphicsLayer(
                                scaleX = detailZoom.value,
                                scaleY = detailZoom.value
                            )
                    )
                }
            }

            // Live animated T10 headlight connector wires for ELEKTRO -> Přední část & světla
            if (part.key == "el_predni" && !isPreview) {
                HeadlightWiringOverlay(modifier = Modifier.fillMaxSize())
            }

            // Signature laser scan-wave & holographic particles strictly during active morph/beam animation (NO corner brackets!)
            HologramEnergyEffects(
                variant = activeVariant,
                morphProgress = morphWave.value,
                isDetailView = true,
                activeXFrac = 0.5f,
                activeYFrac = 0.5f,
                isInterierDoor = part.key == "int_dvere_ambient",
                showCornerBrackets = false,
                modifier = Modifier.fillMaxSize()
            )

            // Clean frameless Back Button (top-left)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xA801040A))
                    .clickable(onClick = onBackToSchematic)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("split_back_to_schematic_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zpět na celé schéma", tint = part.color, modifier = Modifier.size(18.dp))
                Text(
                    text = "Zpět na celé schéma",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = Color.White
                )
            }

            // Compact bottom-left telemetry callout badge
            HologramTelemetryCallout(
                partLabelCs = part.labelCs,
                variant = activeVariant,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }

        // RIGHT 50%: 3 Required Tabs (Info o dílu | Údržba | Servisní oprava)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF071220),
            border = BorderStroke(1.dp, palette.panelBorder),
            modifier = Modifier
                .weight(0.50f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(part.color)
                    )
                    Column {
                        Text(
                            text = part.labelCs,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$vehicleModel · ${part.oemNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = palette.textMuted,
                            maxLines = 1
                        )
                    }
                }

                // 3-tab bar: Info o dílu | Údržba | Servisní oprava
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bgDeep.copy(alpha = 0.85f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "Info o dílu", Icons.Default.Info),
                        Triple(1, "Údržba", Icons.Default.VerifiedUser),
                        Triple(2, "Servisní oprava", Icons.Default.Build)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val selected = rightTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) part.color else Color.Transparent)
                                .clickable { rightTab = idx }
                                .testTag(
                                    when (idx) {
                                        0 -> "split_tab_info"
                                        1 -> "split_tab_udrzba"
                                        else -> "split_tab_oprava"
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFF040B16) else palette.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (idx == 2 && partEntries.isNotEmpty()) "$label (${partEntries.size})" else label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (selected) Color(0xFF040B16) else palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    when (rightTab) {
                        // TAB 0: INFO O DÍLU
                        0 -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0B192B),
                                border = BorderStroke(1.dp, part.color.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "SPECIFIKACE KOMPONENTU",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = part.shortSpecCs,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "OEM / Kód: ${part.oemNumber}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                        color = part.color
                                    )
                                    Text(
                                        text = part.pinoutOrNotesCs,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = Color.White.copy(alpha = 0.84f)
                                    )
                                }
                            }

                            // Style / Variant Selector (morphs the real Octavia hologram on the left!)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0B192B),
                                border = BorderStroke(1.dp, activeVariant.accentColor.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = styleSectionTitleFor(part.key),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                            color = palette.textMuted
                                        )
                                        Text(
                                            text = "ZVOLENO: ${activeVariant.labelCs}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                            color = activeVariant.accentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    partVariants.forEach { variant ->
                                        val chosen = variant.id == activeVariant.id
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (chosen) variant.accentColor.copy(alpha = 0.20f) else Color(0xFF071220),
                                            border = BorderStroke(
                                                if (chosen) 1.3.dp else 0.7.dp,
                                                if (chosen) variant.accentColor else palette.panelBorder.copy(alpha = 0.45f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    selectedVariantId = variant.id
                                                    onSaveVariant(part.key, variant.id)
                                                    confirmText = "Změna dokončena – ${variant.labelCs}"
                                                    morphNonce += 1
                                                }
                                                .testTag("split_variant_${part.key}_${variant.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .border(1.5.dp, if (chosen) variant.accentColor else palette.textMuted, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (chosen) {
                                                        Box(Modifier.size(6.dp).clip(CircleShape).background(variant.accentColor))
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = variant.labelCs,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                                        color = if (chosen) Color.White else palette.textPrimary
                                                    )
                                                    Text(
                                                        text = variant.subtitleCs,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = palette.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (chosen) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = "Aktivní", tint = StatusConnected, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = confirmText != null, enter = fadeIn(), exit = fadeOut()) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = StatusConnected.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StatusConnected),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusConnected, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = confirmText.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // TAB 1: ÚDRŽBA
                        1 -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0B192B),
                                border = BorderStroke(1.dp, StatusConnected.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "INTERVAL ÚDRŽBY",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = StatusConnected
                                    )
                                    Text(
                                        text = part.maintenanceIntervalCs,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0B192B),
                                border = BorderStroke(1.dp, part.color.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "KONTROLNÍ BODY & DOPORUČENÍ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = part.color
                                    )
                                    Text(
                                        text = "• ${part.pinoutOrNotesCs}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                    Text(
                                        text = "• Aktuální nájezd vozu: ${defaultOdometerKm.ifBlank { "nezadán" }} km",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = "• Počet provedených servisních zápisů: ${partEntries.size}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = palette.textMuted
                                    )
                                }
                            }

                            val latest = partEntries.firstOrNull()
                            if (latest != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0B192B),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("POSLEDNÍ ZAZNAMENANÁ ÚDRŽBA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold), color = palette.accent)
                                        Text("${latest.dateText}" + if (latest.odometerKm.isNotBlank()) " · ${latest.odometerKm} km" else "", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                        Text(latest.description, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                        if (latest.nextServiceNote.isNotBlank()) {
                                            Text("Příští servis: ${latest.nextServiceNote}", style = MaterialTheme.typography.labelSmall, color = StatusConnected)
                                        }
                                    }
                                }
                            }
                        }

                        // TAB 2: SERVISNÍ OPRAVA
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0B192B),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        text = "NOVÝ ZÁPIS SERVISNÍ OPRAVY",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                        color = palette.accent
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = dateInput,
                                            onValueChange = { dateInput = it },
                                            label = { Text("Datum", fontSize = 10.sp) },
                                            singleLine = true,
                                            colors = splitFieldColors(part.color, palette.panelBorder),
                                            modifier = Modifier.weight(1f).testTag("sb_date_input")
                                        )
                                        OutlinedTextField(
                                            value = odoInput,
                                            onValueChange = { odoInput = it },
                                            label = { Text("Nájezd (km)", fontSize = 10.sp) },
                                            singleLine = true,
                                            colors = splitFieldColors(part.color, palette.panelBorder),
                                            modifier = Modifier.weight(1f).testTag("sb_odo_input")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = descInput,
                                        onValueChange = { descInput = it },
                                        label = { Text("Provedená oprava / výměna / poznámka", fontSize = 10.sp) },
                                        minLines = 2,
                                        maxLines = 3,
                                        colors = splitFieldColors(part.color, palette.panelBorder),
                                        modifier = Modifier.fillMaxWidth().testTag("sb_desc_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = costInput,
                                            onValueChange = { costInput = it },
                                            label = { Text("Náklady (Kč)", fontSize = 10.sp) },
                                            singleLine = true,
                                            colors = splitFieldColors(part.color, palette.panelBorder),
                                            modifier = Modifier.weight(0.45f).testTag("sb_cost_input")
                                        )
                                        OutlinedTextField(
                                            value = nextInput,
                                            onValueChange = { nextInput = it },
                                            label = { Text("Příští servis", fontSize = 10.sp) },
                                            singleLine = true,
                                            colors = splitFieldColors(part.color, palette.panelBorder),
                                            modifier = Modifier.weight(0.55f).testTag("sb_next_input")
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (descInput.isNotBlank()) {
                                                onAddServiceEntry(
                                                    part.key,
                                                    part.labelCs,
                                                    dateInput,
                                                    odoInput,
                                                    descInput,
                                                    costInput,
                                                    nextInput
                                                )
                                                descInput = ""
                                                costInput = ""
                                                nextInput = ""
                                                savedBannerVisible = true
                                            }
                                        },
                                        enabled = descInput.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusConnected),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("sb_save_entry_btn")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF040B16), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = "Uložit opravu do servisní knihy",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 11.sp),
                                            color = Color(0xFF040B16)
                                        )
                                    }
                                    if (savedBannerVisible) {
                                        Text(
                                            text = "✓ Záznam přidán do historie servisní knihy.",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = StatusConnected
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "HISTORIE OPRAV (${partEntries.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                    color = palette.textMuted
                                )
                            }

                            if (partEntries.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0B192B).copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Zatím žádné opravy pro díl ${part.labelCs}. Vyplňte formulář výše.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.textMuted,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            } else {
                                partEntries.forEach { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF0B192B),
                                        border = BorderStroke(0.8.dp, part.color.copy(alpha = 0.38f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = buildString {
                                                        append(entry.dateText)
                                                        if (entry.odometerKm.isNotBlank()) append(" · ${entry.odometerKm} km")
                                                        if (entry.costCzk.isNotBlank()) append(" · ${entry.costCzk} Kč")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    color = part.color
                                                )
                                                Text(
                                                    text = entry.description,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = Color.White
                                                )
                                                if (entry.nextServiceNote.isNotBlank()) {
                                                    Text(
                                                        text = "Příští servis: ${entry.nextServiceNote}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = StatusConnected
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeleteServiceEntry(entry.id) },
                                                modifier = Modifier.testTag("sb_delete_${entry.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Odstranit záznam", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun splitFieldColors(accent: Color, border: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = border,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = accent,
    unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
)
