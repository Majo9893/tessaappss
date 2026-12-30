package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Complete Škoda Octavia Mk1 (1U), 1.9 TDI 66 kW (AGR / ALH) reference catalog backing
 * all 5 Info 360° hologram modules (MOTOR, INTERIÉR, KAROSERIE, PODVOZEK, ELEKTROINSTALACE)
 * and the shared Split-Screen Service Book.
 */
data class OctaviaCatalogPart(
    val key: String,
    val number: Int,
    val subsystemKey: String,
    val labelCs: String,
    val shortSpecCs: String,
    val oemNumber: String,
    val maintenanceIntervalCs: String,
    val pinoutOrNotesCs: String,
    val xFrac: Float,
    val yFrac: Float,
    val zoneWidthFrac: Float,
    val zoneHeightFrac: Float,
    val color: Color,
    val detailImageRes: Int? = null,
    val isHeadlightZoom: Boolean = false
)

data class FuseEntry(
    val position: String,
    val ampsLabel: String,
    val descriptionCs: String,
    val isEngineBay: Boolean = false
) {
    val badgeColor: Color
        get() = when (ampsLabel.trim()) {
            "5A" -> Color(0xFFD7A86E)    // světle hnědá
            "7.5A" -> Color(0xFF9C6644)  // hnědá
            "10A" -> Color(0xFFE53935)   // červená
            "15A" -> Color(0xFF1E88E5)   // modrá
            "20A" -> Color(0xFFFDD835)   // žlutá
            "25A" -> Color(0xFFECEFF1)   // bílá
            "30A" -> Color(0xFF43A047)   // zelená
            "40A" -> Color(0xFFFF8F00)   // oranžová
            "50A" -> Color(0xFFEF5350)   // červená/maxifuse
            "110A" -> Color(0xFF00ACC1)  // vysokoproudová pásová
            else -> Color(0xFF546E7A)    // neobsazeno
        }

    val isDarkBadgeText: Boolean
        get() = ampsLabel.trim() in setOf("20A", "25A", "5A")
}

object OctaviaCatalogData {

    private val Cyan = Color(0xFF00E5FF)
    private val Emerald = Color(0xFF22E568)
    private val Orange = Color(0xFFFF8A1F)
    private val Blue = Color(0xFF2998FF)
    private val Yellow = Color(0xFFFFD600)
    private val Red = Color(0xFFFF4A5A)
    private val Violet = Color(0xFFB966FF)
    private val Amber = Color(0xFFFFB74D)

    /** 10 engine-bay labeled pins shown on R.drawable.octavia_holo_engine_bay */
    val motorBayPins: List<OctaviaCatalogPart> = listOf(
        OctaviaCatalogPart(
            key = "motor_expanzka",
            number = 1,
            subsystemKey = "motor",
            labelCs = "Expanzní nádobka",
            shortSpecCs = "Chladicí kapalina G12 / G12+ · 6,0 l",
            oemNumber = "1J0 121 403 B",
            maintenanceIntervalCs = "Kontrola hladiny měsíčně · výměna 5 let",
            pinoutOrNotesCs = "Zkontrolujte čistotu kapaliny, těsnost víčka s přetlakovým ventilem a čidlo hladiny.",
            xFrac = 0.19f, yFrac = 0.39f, zoneWidthFrac = 0.13f, zoneHeightFrac = 0.18f, color = Yellow,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        OctaviaCatalogPart(
            key = "motor_palivovy_filtr",
            number = 2,
            subsystemKey = "motor",
            labelCs = "Palivový filtr TDI",
            shortSpecCs = "Naftový filtr s předehřevem (ventil T-kus)",
            oemNumber = "1J0 127 401 A",
            maintenanceIntervalCs = "Výměna každých 30 000 km / 2 roky",
            pinoutOrNotesCs = "Při výměně odvzdušnit a zkontrolovat O-kroužky zpětného ventilu proti padání nafty.",
            xFrac = 0.23f, yFrac = 0.51f, zoneWidthFrac = 0.12f, zoneHeightFrac = 0.17f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        OctaviaCatalogPart(
            key = "motor_ostrikovace",
            number = 3,
            subsystemKey = "motor",
            labelCs = "Nádobka ostřikovačů",
            shortSpecCs = "Objem 3,0 l (5,5 l s ostřikem světel)",
            oemNumber = "1J0 955 453 L",
            maintenanceIntervalCs = "Zimní / letní směs podle sezóny",
            pinoutOrNotesCs = "Obsahuje čerpadlo čelního/zadního skla a případně senzor nízké hladiny.",
            xFrac = 0.14f, yFrac = 0.69f, zoneWidthFrac = 0.13f, zoneHeightFrac = 0.18f, color = Cyan,
            detailImageRes = R.drawable.octavia_holo_engine_bay
        ),
        OctaviaCatalogPart(
            key = "motor_rozvody",
            number = 4,
            subsystemKey = "motor",
            labelCs = "Rozvody motoru",
            shortSpecCs = "Ozubený řemen + vodní pumpa + 4 kladky",
            oemNumber = "038 198 119 A",
            maintenanceIntervalCs = "Výměna každých 90 000 km / 5 let",
            pinoutOrNotesCs = "U 1.9 TDI 66 kW AGR/ALH vždy měnit včetně vodního čerpadla a šroubu řemenice.",
            xFrac = 0.30f, yFrac = 0.57f, zoneWidthFrac = 0.09f, zoneHeightFrac = 0.28f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_engine_bay
        ),
        OctaviaCatalogPart(
            key = "motor_starter",
            number = 5,
            subsystemKey = "motor",
            labelCs = "Startér motoru",
            shortSpecCs = "12 V / 1,8–2,0 kW · 10 zubů",
            oemNumber = "02A 911 023 R",
            maintenanceIntervalCs = "Kontrola uhlíků a kostřicího kabelu",
            pinoutOrNotesCs = "Při teplých horších startech u ALH/AGR prověřit otáčky startéru a akumulátor.",
            xFrac = 0.38f, yFrac = 0.68f, zoneWidthFrac = 0.12f, zoneHeightFrac = 0.18f, color = Yellow,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        OctaviaCatalogPart(
            key = "motor_turbo",
            number = 6,
            subsystemKey = "motor",
            labelCs = "Turbodmychadlo",
            shortSpecCs = "Garrett VNT-15 (ALH) / GT1544 (AGR)",
            oemNumber = "038 253 019 C",
            maintenanceIntervalCs = "Kontrola vůle hřídelky a podtlaku N75",
            pinoutOrNotesCs = "U ALH hlídat zatuhnutí lopatek VNT, těsnost hadic intercooleru a olejový přívod.",
            xFrac = 0.43f, yFrac = 0.32f, zoneWidthFrac = 0.13f, zoneHeightFrac = 0.14f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        OctaviaCatalogPart(
            key = "motor_egr",
            number = 7,
            subsystemKey = "motor",
            labelCs = "EGR ventil",
            shortSpecCs = "Recirkulace spalin · podtlak N18",
            oemNumber = "038 131 501 E",
            maintenanceIntervalCs = "Čištění každých 60 000 km",
            pinoutOrNotesCs = "Kontrola zanesení karbonem v sání a těsnosti membrány podtlakové baňky.",
            xFrac = 0.51f, yFrac = 0.32f, zoneWidthFrac = 0.12f, zoneHeightFrac = 0.17f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_engine_bay
        ),
        OctaviaCatalogPart(
            key = "motor_olej",
            number = 8,
            subsystemKey = "motor",
            labelCs = "Olejový filtr & měrka",
            shortSpecCs = "5W-40 (VW 505.00) · náplň 4,5 l",
            oemNumber = "038 115 466",
            maintenanceIntervalCs = "Výměna každých 10 000–15 000 km / 1 rok",
            pinoutOrNotesCs = "Vložkový filtr pod plastovým víkem vpředu motoru, dotahovací moment víčka 25 Nm.",
            xFrac = 0.51f, yFrac = 0.65f, zoneWidthFrac = 0.10f, zoneHeightFrac = 0.19f, color = Amber,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        OctaviaCatalogPart(
            key = "motor_sani",
            number = 9,
            subsystemKey = "motor",
            labelCs = "Vzduchový filtr & MAF",
            shortSpecCs = "Vložka filtru + váha vzduchu Bosch/Pierburg",
            oemNumber = "1J0 129 620 / 06A 906 461",
            maintenanceIntervalCs = "Filtr 15 000–30 000 km · kontrola MAF",
            pinoutOrNotesCs = "Konektor váhy vzduchu 5 pinů; pokles výkonu nad 3000 ot/min často značí unavenou MAF.",
            xFrac = 0.78f, yFrac = 0.38f, zoneWidthFrac = 0.20f, zoneHeightFrac = 0.26f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        OctaviaCatalogPart(
            key = "motor_baterie",
            number = 10,
            subsystemKey = "motor",
            labelCs = "Akumulátor 12V (AGM)",
            shortSpecCs = "12 V · 74 Ah / 680 A (nebo AGM Start)",
            oemNumber = "000 915 105 DG",
            maintenanceIntervalCs = "Kontrola napětí před zimou (~12.6 V klid)",
            pinoutOrNotesCs = "Na víku baterie jsou pojistky S176–S180 (alternátor 110A, žhavení 50A, ventilátor 40A).",
            xFrac = 0.80f, yFrac = 0.71f, zoneWidthFrac = 0.22f, zoneHeightFrac = 0.28f, color = Emerald,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        )
    )

    /** 10 component cards shown in MOTOR -> Karty komponentů view */
    val motorGridCards: List<OctaviaCatalogPart> = listOf(
        OctaviaCatalogPart(
            key = "motor_blok",
            number = 1,
            subsystemKey = "motor",
            labelCs = "Motor 1.9 TDI 66 kW",
            shortSpecCs = "AGR / ALH · 1896 cm³ · 210 Nm @ 1900 ot/min",
            oemNumber = "038 100 031",
            maintenanceIntervalCs = "Rozvody 90k km · Olej 10–15k km",
            pinoutOrNotesCs = "Legendární rotační vstřikovací čerpadlo Bosch VP37, vysoká životnost a nízká spotřeba.",
            xFrac = 0.10f, yFrac = 0.25f, zoneWidthFrac = 0.18f, zoneHeightFrac = 0.36f, color = Cyan,
            detailImageRes = R.drawable.octavia_holo_engine_bay
        ),
        motorBayPins.first { it.key == "motor_turbo" }.copy(number = 2),
        motorBayPins.first { it.key == "motor_baterie" }.copy(number = 3),
        OctaviaCatalogPart(
            key = "motor_vstriky",
            number = 4,
            subsystemKey = "motor",
            labelCs = "Vstřikovače TDI",
            shortSpecCs = "Dvoupružinové trysky · 190–220 bar",
            oemNumber = "038 130 201 F",
            maintenanceIntervalCs = "Kontrola korekcí VAG-COM / přepady",
            pinoutOrNotesCs = "Vstřikovač 3. válce obsahuje snímač zdvihu jehly G80 (odpor cca 90–120 Ω).",
            xFrac = 0.70f, yFrac = 0.25f, zoneWidthFrac = 0.18f, zoneHeightFrac = 0.36f, color = Blue,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        motorBayPins.first { it.key == "motor_starter" }.copy(number = 5),
        motorBayPins.first { it.key == "motor_sani" }.copy(number = 6),
        motorBayPins.first { it.key == "motor_expanzka" }.copy(number = 7),
        motorBayPins.first { it.key == "motor_palivovy_filtr" }.copy(number = 8),
        OctaviaCatalogPart(
            key = "motor_alternator",
            number = 9,
            subsystemKey = "motor",
            labelCs = "Alternátor 90/120 A",
            shortSpecCs = "Bosch / Valeo · volnoběžka řemenice",
            oemNumber = "028 903 028 D",
            maintenanceIntervalCs = "Dobíjení 13,8–14,4 V · kontrola řemene",
            pinoutOrNotesCs = "Při zapískání nebo vibracích drážkového řemene zkontrolujte volnoběžku alternátoru.",
            xFrac = 0.70f, yFrac = 0.72f, zoneWidthFrac = 0.18f, zoneHeightFrac = 0.36f, color = Emerald,
            detailImageRes = R.drawable.octavia_holo_engine_grid
        ),
        motorBayPins.first { it.key == "motor_olej" }.copy(number = 10, labelCs = "Motorový olej & filtr")
    )

    /** 6 chassis parts matching R.drawable.octavia_holo_chassis_grid & notes */
    val podvozekParts: List<OctaviaCatalogPart> = listOf(
        OctaviaCatalogPart(
            key = "podv_predni",
            number = 1,
            subsystemKey = "podvozek",
            labelCs = "Přední náprava",
            shortSpecCs = "Ramena, čepy, tyčky stabilizátoru, silentbloky",
            oemNumber = "1J0 407 151 C",
            maintenanceIntervalCs = "Kontrola vůlí každých 20 000 km / STK",
            pinoutOrNotesCs = "Upgrade: plné silentbloky ramen Audi TT / Octavia RS výrazně zlepší přesnost řízení.",
            xFrac = 0.25f, yFrac = 0.48f, zoneWidthFrac = 0.18f, zoneHeightFrac = 0.22f, color = Cyan,
            detailImageRes = R.drawable.octavia_holo_chassis_grid
        ),
        OctaviaCatalogPart(
            key = "podv_zadni",
            number = 2,
            subsystemKey = "podvozek",
            labelCs = "Zadní náprava",
            shortSpecCs = "Torzní příčka + hlavní silentbloky",
            oemNumber = "1J0 500 051 K",
            maintenanceIntervalCs = "Kontrola silentbloků & koroze misek pružin",
            pinoutOrNotesCs = "Při ránách zezadu na nerovnostech prověřit velké zadní silentbloky a dorazy tlumičů.",
            xFrac = 0.76f, yFrac = 0.48f, zoneWidthFrac = 0.18f, zoneHeightFrac = 0.22f, color = Blue,
            detailImageRes = R.drawable.octavia_holo_chassis_grid
        ),
        OctaviaCatalogPart(
            key = "podv_tlumice",
            number = 3,
            subsystemKey = "podvozek",
            labelCs = "Tlumiče & pružení",
            shortSpecCs = "MacPherson vpředu · Sachs / Kayaba / Bilstein",
            oemNumber = "1J0 413 031 T",
            maintenanceIntervalCs = "Test tlumičů 60 000 km · horní uložení",
            pinoutOrNotesCs = "Při výměně tlumičů vždy vyměnit horní uložení s ložiskem a prachovky s dorazy.",
            xFrac = 0.68f, yFrac = 0.24f, zoneWidthFrac = 0.16f, zoneHeightFrac = 0.18f, color = Amber,
            detailImageRes = R.drawable.octavia_holo_chassis_notes
        ),
        OctaviaCatalogPart(
            key = "podv_brzdy",
            number = 4,
            subsystemKey = "podvozek",
            labelCs = "Brzdový systém",
            shortSpecCs = "Přední 280 mm / Zadní 232 mm · DOT 4",
            oemNumber = "1J0 615 301 D",
            maintenanceIntervalCs = "Kapalina 2 roky · kontrola kotoučů 15k km",
            pinoutOrNotesCs = "Čištění a mazání vodících čepů zadních třmenů brání zatuhnutí ruční brzdy.",
            xFrac = 0.29f, yFrac = 0.78f, zoneWidthFrac = 0.16f, zoneHeightFrac = 0.18f, color = Red,
            detailImageRes = R.drawable.octavia_holo_chassis_notes
        ),
        OctaviaCatalogPart(
            key = "podv_rizeni",
            number = 5,
            subsystemKey = "podvozek",
            labelCs = "Systém řízení",
            shortSpecCs = "Hřebenové servo TRW · kapalina G 002 000",
            oemNumber = "1J1 422 062 E",
            maintenanceIntervalCs = "Kontrola manžet, tyček a geometrie kol",
            pinoutOrNotesCs = "Používat výhradně zelenou hydraulickou kapalinu VW G 002 000 / G 004 000.",
            xFrac = 0.44f, yFrac = 0.26f, zoneWidthFrac = 0.16f, zoneHeightFrac = 0.18f, color = Emerald,
            detailImageRes = R.drawable.octavia_holo_chassis_notes
        ),
        OctaviaCatalogPart(
            key = "podv_vyfuk",
            number = 6,
            subsystemKey = "podvozek",
            labelCs = "Výfukový systém",
            shortSpecCs = "Pletenec, katalyzátor, střední & zadní tlumič",
            oemNumber = "1J0 253 409 D",
            maintenanceIntervalCs = "Kontrola těsnosti spon a gumových závěsů",
            pinoutOrNotesCs = "U 1.9 TDI je zadní tlumič zahnutý dolů; u difuzoru RS se osazuje rovná koncovka vlevo.",
            xFrac = 0.52f, yFrac = 0.58f, zoneWidthFrac = 0.20f, zoneHeightFrac = 0.18f, color = Yellow,
            detailImageRes = R.drawable.octavia_holo_chassis_grid
        )
    )

    /** 6 electrical wiring circuits matching R.drawable.octavia_holo_wiring_grid */
    val elektroParts: List<OctaviaCatalogPart> = listOf(
        OctaviaCatalogPart(
            key = "el_predni",
            number = 1,
            subsystemKey = "elektro",
            labelCs = "Přední část & světla",
            shortSpecCs = "Světlomety, mlhovky, klakson, sahary, DRL",
            oemNumber = "Konektor T10 (10 pinů)",
            maintenanceIntervalCs = "Pojistky #18–23, #36, #40 · kostra u baterie",
            pinoutOrNotesCs = "Konektor T10 světlometu: Pin 1 blinkr, Pin 3/4 tlumené/dálkové, Pin 5/7 obrysovka, Pin 8/9 kostra.",
            xFrac = 0.21f, yFrac = 0.61f, zoneWidthFrac = 0.15f, zoneHeightFrac = 0.22f, color = Cyan,
            detailImageRes = R.drawable.octavia_holo_headlight_variants,
            isHeadlightZoom = true
        ),
        OctaviaCatalogPart(
            key = "el_motor",
            number = 2,
            subsystemKey = "elektro",
            labelCs = "Motorová elektroinstalace",
            shortSpecCs = "ECU Bosch EDC15, žhavení, N75, N18, MAF",
            oemNumber = "038 906 012 M",
            maintenanceIntervalCs = "Pojistky #10, #28, #29, #32, #34, #43",
            pinoutOrNotesCs = "Relé 109 napájí ECU TDI – typická závada studených spojů při nenastartování za tepla.",
            xFrac = 0.31f, yFrac = 0.48f, zoneWidthFrac = 0.14f, zoneHeightFrac = 0.18f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_wiring_grid
        ),
        OctaviaCatalogPart(
            key = "el_dvere",
            number = 3,
            subsystemKey = "elektro",
            labelCs = "Přední dveře & centrál",
            shortSpecCs = "Mikrospínače zámků, okna, zrcátka, ambient",
            oemNumber = "1C0 959 799 B",
            maintenanceIntervalCs = "Kontrola průchodky kabelů v A-sloupku",
            pinoutOrNotesCs = "Zlámané vodiče v gumové průchodce způsobují výpadky centrálu, oken i zrcátek.",
            xFrac = 0.56f, yFrac = 0.54f, zoneWidthFrac = 0.12f, zoneHeightFrac = 0.20f, color = Emerald,
            detailImageRes = R.drawable.octavia_holo_wiring_grid
        ),
        OctaviaCatalogPart(
            key = "el_pojistky",
            number = 4,
            subsystemKey = "elektro",
            labelCs = "Pojistkový box & síť",
            shortSpecCs = "Palubní síť 12 V · pozice 1–44 + S176–S180",
            oemNumber = "1J0 937 550 F",
            maintenanceIntervalCs = "Vždy používat předepsanou hodnotu (A)",
            pinoutOrNotesCs = "Hlavní pojistková skříň je za levým bočním krytem palubní desky; silové pojistky na baterii.",
            xFrac = 0.45f, yFrac = 0.54f, zoneWidthFrac = 0.10f, zoneHeightFrac = 0.16f, color = Yellow,
            detailImageRes = R.drawable.octavia_holo_wiring_grid
        ),
        OctaviaCatalogPart(
            key = "el_kufr",
            number = 5,
            subsystemKey = "elektro",
            labelCs = "Zadní kamera & kufr",
            shortSpecCs = "Parkovací kamera, SPZ, zadní stěrač, světla",
            oemNumber = "1U6 971 145",
            maintenanceIntervalCs = "Pojistky #4, #7, #13, #27, #35, #38",
            pinoutOrNotesCs = "Osvětlení SPZ a zadní parkovací kamera napojená na zpátečku (pojistka #7 · 10A).",
            xFrac = 0.80f, yFrac = 0.40f, zoneWidthFrac = 0.13f, zoneHeightFrac = 0.20f, color = Blue,
            detailImageRes = R.drawable.octavia_holo_wiring_grid
        ),
        OctaviaCatalogPart(
            key = "el_audio",
            number = 6,
            subsystemKey = "elektro",
            labelCs = "Audio & podlahový svazek",
            shortSpecCs = "Podofo ISO svazek, repro, subwoofer, OBD2",
            oemNumber = "Pojistka #42 (15A) / #12 (7.5A)",
            maintenanceIntervalCs = "Kontrola stálého +12V a spínaného S-kontaktu",
            pinoutOrNotesCs = "Rádio Podofo používá S-kontakt (pojistka #37) a napájení #42; diagnostika OBD2 přes #12.",
            xFrac = 0.60f, yFrac = 0.62f, zoneWidthFrac = 0.14f, zoneHeightFrac = 0.16f, color = Violet,
            detailImageRes = R.drawable.octavia_holo_wiring_grid
        )
    )

    /** Karoserie 5 main interactive parts with dedicated variant hologram schematics */
    val karoserieParts: List<OctaviaCatalogPart> = listOf(
        OctaviaCatalogPart(
            key = "kar_predni_naraznik",
            number = 1,
            subsystemKey = "karoserie",
            labelCs = "Přední nárazník",
            shortSpecCs = "3 varianty: Čistý Facelift · RS · RS + lízátko",
            oemNumber = "1U0 807 221 / RS 1U0 807 221 G",
            maintenanceIntervalCs = "Kontrola úchytů, mřížek a mlhovek",
            pinoutOrNotesCs = "Přepněte styl níže pro porovnání sériového faceliftu, vRS nárazníku a verze se sportovním lízátkem.",
            xFrac = 0.18f, yFrac = 0.74f, zoneWidthFrac = 0.16f, zoneHeightFrac = 0.14f, color = Emerald,
            detailImageRes = R.drawable.octavia_holo_front_variants
        ),
        OctaviaCatalogPart(
            key = "kar_kapota",
            number = 2,
            subsystemKey = "karoserie",
            labelCs = "Maska chladiče",
            shortSpecCs = "2 varianty: Sériová Facelift · Honeycomb",
            oemNumber = "1U0 853 661 / Sport plástev",
            maintenanceIntervalCs = "Kontrola chrom rámečku, znaku a lanka zámku",
            pinoutOrNotesCs = "Přímá záměna mezi sériovým žebrováním Facelift a sportovní voštinovou (Honeycomb) maskou.",
            xFrac = 0.15f, yFrac = 0.57f, zoneWidthFrac = 0.16f, zoneHeightFrac = 0.13f, color = Blue,
            detailImageRes = R.drawable.octavia_holo_grille_variants
        ),
        OctaviaCatalogPart(
            key = "kar_svetla",
            number = 3,
            subsystemKey = "karoserie",
            labelCs = "Přední světlomety",
            shortSpecCs = "3 varianty: Halogen · Xenon D2S · LED Angel Eyes",
            oemNumber = "1U1 941 017 / T10 konektor",
            maintenanceIntervalCs = "Leštění polykarbonátu a seřízení sklonu",
            pinoutOrNotesCs = "Konektor T10 (10 pinů): Pin 1 Blinkr (černo-bílá) · Pin 3 Dálkové (bílá) · Pin 4 Tlumené (žlutá) · Pin 5/7 Obrysovka · Pin 8/9 Kostra (hnědá) · Pin 10 Motorek naklápění.",
            xFrac = 0.27f, yFrac = 0.60f, zoneWidthFrac = 0.12f, zoneHeightFrac = 0.11f, color = Yellow,
            detailImageRes = R.drawable.octavia_holo_headlight_variants,
            isHeadlightZoom = true
        ),
        OctaviaCatalogPart(
            key = "kar_kola",
            number = 4,
            subsystemKey = "karoserie",
            labelCs = "Kola a pneu",
            shortSpecCs = "2 sady: 17\" Alu 225/45 R17 · 15\" Triton 195/65 R15",
            oemNumber = "Rozteč 5×100 · ET38 · střed 57,1 mm",
            maintenanceIntervalCs = "Tlak 2,2/2,4 bar · vyvážení při přezutí",
            pinoutOrNotesCs = "Letní sportovní 17\" disky 225/45 R17 · Zimní sada Triton 15\" 195/65 R15 M+S.",
            xFrac = 0.46f, yFrac = 0.74f, zoneWidthFrac = 0.14f, zoneHeightFrac = 0.22f, color = Violet,
            detailImageRes = R.drawable.octavia_holo_wheel_variants
        ),
        OctaviaCatalogPart(
            key = "kar_zadni_naraznik",
            number = 5,
            subsystemKey = "karoserie",
            labelCs = "Zadní nárazník",
            shortSpecCs = "3 varianty: Facelift · PDC senzory · Difuzor",
            oemNumber = "1U6 807 421 / RS difuzor",
            maintenanceIntervalCs = "Kontrola parkovacích senzorů a odrazek",
            pinoutOrNotesCs = "Sportovní difuzor má výřez pro koncovku výfuku vlevo.",
            xFrac = 0.90f, yFrac = 0.56f, zoneWidthFrac = 0.13f, zoneHeightFrac = 0.18f, color = Orange,
            detailImageRes = R.drawable.octavia_holo_rear_variants
        )
    )

    /** Interiér 6 interactive parts */
    val interierParts: List<OctaviaCatalogPart> = listOf(
        OctaviaCatalogPart(
            key = "int_volant",
            number = 1,
            subsystemKey = "interier",
            labelCs = "Volant / Airbag",
            shortSpecCs = "4-ramenný OEM / 3-ramenný RS / multifunkce",
            oemNumber = "1U0 419 091",
            maintenanceIntervalCs = "Kontrola kroužku airbagu a věnce",
            pinoutOrNotesCs = "Před demontáží airbagu vždy odpojit mínus pól baterie na 15 min.",
            xFrac = 0.42f, yFrac = 0.39f, zoneWidthFrac = 0.14f, zoneHeightFrac = 0.16f, color = Blue
        ),
        OctaviaCatalogPart(
            key = "int_palubka",
            number = 2,
            subsystemKey = "interier",
            labelCs = "Střed palubky & budíky",
            shortSpecCs = "Zelené OEM / Bílá LED / Cyan HUD",
            oemNumber = "1U0 920 811 J",
            maintenanceIntervalCs = "Kontrola podsvícení a ručiček budíků",
            pinoutOrNotesCs = "Napájení panelu přístrojů a imobilizéru přes pojistku #11 (5A) a #15 (5A).",
            xFrac = 0.51f, yFrac = 0.29f, zoneWidthFrac = 0.20f, zoneHeightFrac = 0.10f, color = Red
        ),
        OctaviaCatalogPart(
            key = "int_dvere_ambient",
            number = 3,
            subsystemKey = "interier",
            labelCs = "Přední dveře (Ambient)",
            shortSpecCs = "Ambientní LED lišty + el. ovládání oken",
            oemNumber = "1U0 867 011",
            maintenanceIntervalCs = "Kontrola odtoků dveří a mikrospínače zámku",
            pinoutOrNotesCs = "Ambientní podsvícení napojené na regulaci intenzity palubního osvětlení.",
            xFrac = 0.19f, yFrac = 0.56f, zoneWidthFrac = 0.12f, zoneHeightFrac = 0.28f, color = Emerald
        ),
        OctaviaCatalogPart(
            key = "int_radio",
            number = 4,
            subsystemKey = "interier",
            labelCs = "Rádio Podofo / DSP",
            shortSpecCs = "1024×600 Android autorádio · DSP EQ · BT",
            oemNumber = "Pojistka #42 (15A)",
            maintenanceIntervalCs = "Aktualizace offline map ČR a záloha DSP",
            pinoutOrNotesCs = "Komunikace přes MediaSession, Broadcast intenty a ELM327 Bluetooth OBD-II.",
            xFrac = 0.50f, yFrac = 0.38f, zoneWidthFrac = 0.13f, zoneHeightFrac = 0.10f, color = Cyan
        ),
        OctaviaCatalogPart(
            key = "int_sedacky",
            number = 5,
            subsystemKey = "interier",
            labelCs = "Sedačky",
            shortSpecCs = "Látka OEM / Vyhřívané / RS Recaro",
            oemNumber = "Pojistka #44 (15A)",
            maintenanceIntervalCs = "Kontrola kolejnic a konektorů vyhřívání",
            pinoutOrNotesCs = "5stupňová regulace vyhřívání sedadel na středovém panelu.",
            xFrac = 0.65f, yFrac = 0.50f, zoneWidthFrac = 0.16f, zoneHeightFrac = 0.22f, color = Violet
        ),
        OctaviaCatalogPart(
            key = "int_obd",
            number = 6,
            subsystemKey = "interier",
            labelCs = "OBD2 zásuvka",
            shortSpecCs = "K-Line (ISO 9141 / KWP2000) · ELM327",
            oemNumber = "Pojistka #12 (7.5A)",
            maintenanceIntervalCs = "Diagnostika motoru, ABS a airbagů",
            pinoutOrNotesCs = "Umístěna pod volantem v odkládací schránce řidiče; pin 16 = +12V, pin 4/5 = GND, pin 7 = K-Line.",
            xFrac = 0.36f, yFrac = 0.48f, zoneWidthFrac = 0.10f, zoneHeightFrac = 0.10f, color = Yellow
        )
    )

    /** Exact interior fuse box table (positions 1–44) for Škoda Octavia Mk1 1.9 TDI 66 kW */
    val interiorFuses: List<FuseEntry> = listOf(
        FuseEntry("1", "—", "Neobsazeno / Rezerva"),
        FuseEntry("2", "10A", "Směrové svítilny, snímač rychlosti"),
        FuseEntry("3", "5A", "Osvětlení odkládací schránky"),
        FuseEntry("4", "5A", "Osvětlení registrační značky (SPZ)"),
        FuseEntry("5", "7.5A", "Ovládání střešního okna, vyhřívání sedadel"),
        FuseEntry("6", "5A", "Centrální zamykání"),
        FuseEntry("7", "10A", "Zpětné světlomety (couvačky)"),
        FuseEntry("8", "5A", "Telefon, handsfree"),
        FuseEntry("9", "5A", "ABS (protiblokovací systém)"),
        FuseEntry("10", "10A", "Řídicí jednotka motoru TDI (žhavení)"),
        FuseEntry("11", "5A", "Panel přístrojů (budíky), imobilizér"),
        FuseEntry("12", "7.5A", "Napájení diagnostiky (OBD2), telefon"),
        FuseEntry("13", "10A", "Brzdová světla"),
        FuseEntry("14", "10A", "Vnitřní osvětlení, el. zrcátka"),
        FuseEntry("15", "5A", "Panel přístrojů, aut. převodovka"),
        FuseEntry("16", "5A", "Elmag. spojka klimatizace, ventilátor"),
        FuseEntry("17", "—", "Neobsazeno / Rezerva"),
        FuseEntry("18", "10A", "Pravé dálkové světlo"),
        FuseEntry("19", "10A", "Levé dálkové světlo"),
        FuseEntry("20", "10A", "Pravé potkávací světlo, sklon světel"),
        FuseEntry("21", "10A", "Levé potkávací světlo"),
        FuseEntry("22", "5A", "Parkovací světla pravá"),
        FuseEntry("23", "5A", "Parkovací světla levá"),
        FuseEntry("24", "20A", "Stěrače, ostřikovače předního skla"),
        FuseEntry("25", "25A", "Motor ventilátoru topení, klimatizace"),
        FuseEntry("26", "25A", "Vyhřívání zadního skla, zrcátka"),
        FuseEntry("27", "10A", "Zadní stěrač"),
        FuseEntry("28", "15A", "Odpojovací ventil paliva N109 / Čerpadlo"),
        FuseEntry("29", "10A", "Řídicí jednotka motoru TDI (ECU)"),
        FuseEntry("30", "20A", "Elektrické střešní okno"),
        FuseEntry("31", "20A", "Automatická převodovka (je-li)"),
        FuseEntry("32", "15A", "Řízení motoru TDI (ventil N75, EGR)"),
        FuseEntry("33", "20A", "Ostřikovače světlometů"),
        FuseEntry("34", "10A", "Řídicí jednotka motoru TDI, vstřik. čerpadlo"),
        FuseEntry("35", "30A", "Zásuvka přívěsu, kufr (12V)"),
        FuseEntry("36", "15A", "Přední mlhová světla"),
        FuseEntry("37", "10A", "S-kontakt (spínací skříňka)"),
        FuseEntry("38", "10A", "Osvětlení kufru, víčko nádrže"),
        FuseEntry("39", "15A", "Výstražná (varovná) světla"),
        FuseEntry("40", "20A", "Houkačka (klakson)"),
        FuseEntry("41", "15A", "Zapalovač cigaret (12V)"),
        FuseEntry("42", "15A", "Autorádio (Podofo)"),
        FuseEntry("43", "10A", "Řídicí jednotka TDI, čidla, relé žhavení"),
        FuseEntry("44", "15A", "Vyhřívání sedadel")
    )

    /** Engine-bay battery-top fuse strip (S176–S180 + Pos. 1–3) */
    val engineBayFuses: List<FuseEntry> = listOf(
        FuseEntry("S176", "110A", "Alternátor (hlavní dobíjecí kabel)", isEngineBay = true),
        FuseEntry("S177", "110A", "Vnitřek vozu / hlavní rozvod", isEngineBay = true),
        FuseEntry("S178", "50A", "Žhavení motoru 1.9 TDI", isEngineBay = true),
        FuseEntry("S179", "40A", "Ventilátor chlazení (1. stupeň)", isEngineBay = true),
        FuseEntry("S180", "30A", "ABS jednotka", isEngineBay = true),
        FuseEntry("P1", "30A", "Ventilátor chlazení (2. stupeň)", isEngineBay = true),
        FuseEntry("P2", "30A", "ABS čerpadlo", isEngineBay = true),
        FuseEntry("P3", "30A", "Klimatizace / dochlazování", isEngineBay = true)
    )
}
