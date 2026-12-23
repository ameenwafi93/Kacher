package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light palette: Warm alabaster stone + deep ink contrast
val DaftarBgLight = Color(0xFFF3F5F2)
val DaftarSurfaceLight = Color(0xFFFFFFFF)
val DaftarSurface2Light = Color(0xFFF7F9F7)
val DaftarInkLight = Color(0xFF121C18)
val DaftarMutedLight = Color(0xFF5D6B65)
val DaftarLineLight = Color(0xFFE1E6E2)
val DaftarBrandLight = Color(0xFF0A6C56)
val DaftarBrandInkLight = Color(0xFFFFFFFF)
val DaftarBrandSoftLight = Color(0xFFD6F0E7)

val DaftarWarnLight = Color(0xFFB45309)
val DaftarWarnSoftLight = Color(0xFFFEF3C7)
val DaftarBadLight = Color(0xFFDC2626)
val DaftarBadSoftLight = Color(0xFFFEE2E2)
val DaftarGoodLight = Color(0xFF15803D)
val DaftarGoodSoftLight = Color(0xFFDCFCE7)

// Dark palette: Deep obsidian emerald-slate + crisp luminous ink
val DaftarBgDark = Color(0xFF0B110F)
val DaftarSurfaceDark = Color(0xFF141D1A)
val DaftarSurface2Dark = Color(0xFF1A2622)
val DaftarInkDark = Color(0xFFEDF3F0)
val DaftarMutedDark = Color(0xFF93A59E)
val DaftarLineDark = Color(0xFF263530)
val DaftarBrandDark = Color(0xFF3ED1AA)
val DaftarBrandInkDark = Color(0xFF052019)
val DaftarBrandSoftDark = Color(0xFF13382F)

val DaftarWarnDark = Color(0xFFFBBF24)
val DaftarWarnSoftDark = Color(0xFF3B2C0F)
val DaftarBadDark = Color(0xFFF87171)
val DaftarBadSoftDark = Color(0xFF3F1A1B)
val DaftarGoodDark = Color(0xFF4ADE80)
val DaftarGoodSoftDark = Color(0xFF133522)

// Product tile accents for quick visual scanning in POS grid
val ProductTileColors = listOf(
    Color(0xFF0D6B56), // Ink Green
    Color(0xFF2A6F8C), // Deep Teal
    Color(0xFFB06A14), // Warm Amber
    Color(0xFF9E4438), // Terracotta
    Color(0xFF4C5B7C), // Slate Blue
    Color(0xFF6B4E71), // Muted Plum
    Color(0xFF5A7039), // Olive
    Color(0xFF3E4D48), // Charcoal
)

enum class AppColorPalette(
    val label: String,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightSoft: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkSoft: Color,
) {
    EMERALD(
        label = "أخضر زمردي",
        lightPrimary = Color(0xFF0D6B56),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFD9EEE7),
        darkPrimary = Color(0xFF46C4A2),
        darkOnPrimary = Color(0xFF06201A),
        darkSoft = Color(0xFF173A31),
    ),
    OCEAN(
        label = "أزرق محيطي",
        lightPrimary = Color(0xFF0F5B8C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFD8EAF7),
        darkPrimary = Color(0xFF62B4EA),
        darkOnPrimary = Color(0xFF052033),
        darkSoft = Color(0xFF143247),
    ),
    ROYAL(
        label = "أزرق ملكي",
        lightPrimary = Color(0xFF334E9B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFDFE5FA),
        darkPrimary = Color(0xFF8EA4F0),
        darkOnPrimary = Color(0xFF0E1A42),
        darkSoft = Color(0xFF1F2B52),
    ),
    VIOLET(
        label = "بنفسجي",
        lightPrimary = Color(0xFF6A3F9B),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFEDE0FA),
        darkPrimary = Color(0xFFC49BF2),
        darkOnPrimary = Color(0xFF281042),
        darkSoft = Color(0xFF34214D),
    ),
    AMBER(
        label = "كهرماني",
        lightPrimary = Color(0xFF9E5A0C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFFAEAD4),
        darkPrimary = Color(0xFFF2B463),
        darkOnPrimary = Color(0xFF301A00),
        darkSoft = Color(0xFF452E14),
    ),
    CRIMSON(
        label = "قرمزي",
        lightPrimary = Color(0xFFA62C3C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFFBE0E4),
        darkPrimary = Color(0xFFF28C96),
        darkOnPrimary = Color(0xFF3A080F),
        darkSoft = Color(0xFF471E24),
    ),
    TEAL(
        label = "تركوازي",
        lightPrimary = Color(0xFF0B7A75),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFD6F2F0),
        darkPrimary = Color(0xFF4ED1C5),
        darkOnPrimary = Color(0xFF042624),
        darkSoft = Color(0xFF133A37),
    ),
    MINT(
        label = "نعناعي",
        lightPrimary = Color(0xFF1F7A5E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFD9F3EA),
        darkPrimary = Color(0xFF62D8AE),
        darkOnPrimary = Color(0xFF05291C),
        darkSoft = Color(0xFF143C2E),
    ),
    FOREST(
        label = "أخضر غابات",
        lightPrimary = Color(0xFF2E6B30),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFDDF0DC),
        darkPrimary = Color(0xFF7AD07E),
        darkOnPrimary = Color(0xFF09280B),
        darkSoft = Color(0xFF1B3A1D),
    ),
    SKY(
        label = "سماوي",
        lightPrimary = Color(0xFF0C6E9E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFD6EEF9),
        darkPrimary = Color(0xFF5AC2F5),
        darkOnPrimary = Color(0xFF042436),
        darkSoft = Color(0xFF123447),
    ),
    INDIGO(
        label = "نيلي",
        lightPrimary = Color(0xFF4338CA),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFE3E2FC),
        darkPrimary = Color(0xFF9DA2FF),
        darkOnPrimary = Color(0xFF14114E),
        darkSoft = Color(0xFF242357),
    ),
    ROSE(
        label = "وردي",
        lightPrimary = Color(0xFFB8326A),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFFCE0EC),
        darkPrimary = Color(0xFFF78FB8),
        darkOnPrimary = Color(0xFF400820),
        darkSoft = Color(0xFF4C1C31),
    ),
    CORAL(
        label = "مرجاني",
        lightPrimary = Color(0xFFC2412D),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFFCE4DF),
        darkPrimary = Color(0xFFFF947E),
        darkOnPrimary = Color(0xFF420E04),
        darkSoft = Color(0xFF4C221A),
    ),
    GOLD(
        label = "ذهبي فاخر",
        lightPrimary = Color(0xFF8A6608),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFF8EFCF),
        darkPrimary = Color(0xFFF0C65B),
        darkOnPrimary = Color(0xFF2B1E00),
        darkSoft = Color(0xFF3E3010),
    ),
    SLATE(
        label = "رمادي فولاذي",
        lightPrimary = Color(0xFF3E5060),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFDFE6EC),
        darkPrimary = Color(0xFF9CB4C9),
        darkOnPrimary = Color(0xFF101D28),
        darkSoft = Color(0xFF23313D),
    ),
    ESPRESSO(
        label = "بني قهوة",
        lightPrimary = Color(0xFF6B442A),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightSoft = Color(0xFFF2E4DA),
        darkPrimary = Color(0xFFD6A684),
        darkOnPrimary = Color(0xFF2B1609),
        darkSoft = Color(0xFF3D2719),
    ),
}
