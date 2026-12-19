package com.vaultx.app.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Coherent Material-style rounded vector icon family for Digital Safe.
 * All outlined icons share a 24dp viewport and 1.85f rounded stroke weight.
 * Directional icons set `autoMirrored = true`; brand/security icons never mirror.
 */
object VaultIcons {

    private fun strokeIcon(
        name: String,
        autoMirrored: Boolean = false,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirrored,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(pathData: String) {
        val nodes = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes()
        addPath(
            pathData = nodes,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun ImageVector.Builder.fillPath(pathData: String) {
        val nodes = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes()
        addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero,
        )
    }

    // --- Navigation (Outlined & Filled) ---
    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            strokePath("M3 10.5L12 3L21 10.5V20C21 20.55 20.55 21 20 21H15V14.5C15 13.95 14.55 13.5 14 13.5H10C9.45 13.5 9 13.95 9 14.5V21H4C3.45 21 3 20.55 3 20V10.5Z")
        }
    }

    val HomeFilled: ImageVector by lazy {
        strokeIcon("HomeFilled") {
            fillPath("M11.36 2.66C11.73 2.36 12.27 2.36 12.64 2.66L20.64 9.16C20.87 9.35 21 9.63 21 9.93V20C21 20.83 20.33 21.5 19.5 21.5H15C14.45 21.5 14 21.05 14 20.5V15C14 14.45 13.55 14 13 14H11C10.45 14 10 14.45 10 15V20.5C10 21.05 9.55 21.5 9 21.5H4.5C3.67 21.5 3 20.83 3 20V9.93C3 9.63 3.13 9.35 3.36 9.16L11.36 2.66Z")
        }
    }

    val Vault: ImageVector by lazy {
        strokeIcon("Vault") {
            strokePath("M5 4H19C20.1 4 21 4.9 21 6V17C21 18.1 20.1 19 19 19H5C3.9 19 3 18.1 3 17V6C3 4.9 3.9 4 5 4Z")
            strokePath("M7 19V21M17 19V21")
            strokePath("M15.5 11.5A3.5 3.5 0 1 0 8.5 11.5A3.5 3.5 0 1 0 15.5 11.5Z")
            strokePath("M12 9.5V11.5L13.5 12.5")
        }
    }

    val VaultFilled: ImageVector by lazy {
        strokeIcon("VaultFilled") {
            fillPath("M5 3.5H19C20.38 3.5 21.5 4.62 21.5 6V17C21.5 18.38 20.38 19.5 19 19.5H5C3.62 19.5 2.5 18.38 2.5 17V6C2.5 4.62 3.62 3.5 5 3.5Z M15.75 11.5A3.75 3.75 0 0 0 8.25 11.5A3.75 3.75 0 0 0 15.75 11.5Z M12 10.2A1.3 1.3 0 1 1 12 12.8A1.3 1.3 0 1 1 12 10.2Z")
            fillPath("M6.5 19.5H8.5V21H6.5Z M15.5 19.5H17.5V21H15.5Z")
        }
    }

    val LockKeyhole: ImageVector by lazy {
        strokeIcon("LockKeyhole") {
            strokePath("M7 10V7A5 5 0 0 1 17 7V10")
            strokePath("M6 10H18C19.1 10 20 10.9 20 12V19C20 20.1 19.1 21 18 21H6C4.9 21 4 20.1 4 19V12C4 10.9 4.9 10 6 10Z")
            strokePath("M12 14V17")
        }
    }

    val LockKeyholeFilled: ImageVector by lazy {
        strokeIcon("LockKeyholeFilled") {
            fillPath("M7 10V7A5 5 0 0 1 17 7V10H18C19.1 10 20 10.9 20 12V19C20 20.1 19.1 21 18 21H6C4.9 21 4 20.1 4 19V12C4 10.9 4.9 10 6 10H7ZM9 10H15V7A3 3 0 0 0 9 7V10Z")
            fillPath("M11 14H13V17H11Z")
        }
    }

    val Key: ImageVector by lazy {
        strokeIcon("Key") {
            strokePath("M12 15A4 4 0 1 0 4 15A4 4 0 1 0 12 15Z")
            strokePath("M10.8 12.2L20 3")
            strokePath("M17 6L19 8")
            strokePath("M14.5 8.5L16.5 10.5")
            strokePath("M8 15H8.01")
        }
    }

    val KeyFilled: ImageVector by lazy {
        strokeIcon("KeyFilled") {
            fillPath("M13 15A5 5 0 1 1 3 15A5 5 0 1 1 13 15Z M10 15A2 2 0 1 0 6 15A2 2 0 1 0 10 15Z")
            fillPath("M9.75 11.75L18.75 2.75L20.45 4.45L11.45 13.45Z")
        }
    }

    val Security: ImageVector by lazy {
        strokeIcon("Security") {
            strokePath("M12 3L4.5 6.2V11.5C4.5 16.35 7.68 20.74 12 22C16.32 20.74 19.5 16.35 19.5 11.5V6.2L12 3Z")
            strokePath("M9.2 12.2L11.1 14.1L15.1 10.1")
        }
    }

    val SecurityFilled: ImageVector by lazy {
        strokeIcon("SecurityFilled") {
            fillPath("M12.39 2.28C12.14 2.17 11.86 2.17 11.61 2.28L4.61 5.28C4.24 5.44 4 5.8 4 6.2V11.5C4 16.75 7.42 21.45 12 22.8C16.58 21.45 20 16.75 20 11.5V6.2C20 5.8 19.76 5.44 19.39 5.28L12.39 2.28ZM15.71 10.46L11.46 14.71C11.17 15 10.69 15 10.4 14.71L8.29 12.6C8 12.31 8 11.83 8.29 11.54C8.58 11.25 9.06 11.25 9.35 11.54L10.93 13.12L14.65 9.4C14.94 9.11 15.42 9.11 15.71 9.4C16 9.69 16 10.17 15.71 10.46Z")
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            strokePath("M12 15C13.66 15 15 13.66 15 12C15 10.34 13.66 9 12 9C10.34 9 9 10.34 9 12C9 13.66 10.34 15 12 15Z")
            strokePath("M19.4 15A1.65 1.65 0 0 0 19.73 16.82L19.79 16.88A2 2 0 0 1 16.96 19.71L16.9 19.65A1.65 1.65 0 0 0 15.08 19.32A1.65 1.65 0 0 0 14.08 20.83V21A2 2 0 0 1 10.08 21V20.91A1.65 1.65 0 0 0 9 19.4A1.65 1.65 0 0 0 7.18 19.73L7.12 19.79A2 2 0 0 1 4.29 16.96L4.35 16.9A1.65 1.65 0 0 0 4.68 15.08A1.65 1.65 0 0 0 3.17 14.08H3A2 2 0 0 1 3 10.08H3.09A1.65 1.65 0 0 0 4.6 9A1.65 1.65 0 0 0 4.27 7.18L4.21 7.12A2 2 0 0 1 7.04 4.29L7.1 4.35A1.65 1.65 0 0 0 8.92 4.68H9A1.65 1.65 0 0 0 10 3.17V3A2 2 0 0 1 14 3V3.09A1.65 1.65 0 0 0 15 4.6A1.65 1.65 0 0 0 16.82 4.27L16.88 4.21A2 2 0 0 1 19.71 7.04L19.65 7.1A1.65 1.65 0 0 0 19.32 8.92V9A1.65 1.65 0 0 0 20.83 10H21A2 2 0 0 1 21 14H20.91A1.65 1.65 0 0 0 19.4 15Z")
        }
    }

    val Settings2: ImageVector by lazy {
        strokeIcon("Settings2") {
            strokePath("M4 7H14M18 7H20M4 17H6M10 17H20")
            strokePath("M14 7A2 2 0 1 0 18 7A2 2 0 1 0 14 7Z")
            strokePath("M6 17A2 2 0 1 0 10 17A2 2 0 1 0 6 17Z")
        }
    }

    val Settings2Filled: ImageVector by lazy {
        strokeIcon("Settings2Filled") {
            fillPath("M14 5.5A1.5 1.5 0 1 0 17 5.5A1.5 1.5 0 1 0 14 5.5Z")
            fillPath("M6 15.5A1.5 1.5 0 1 0 9 15.5A1.5 1.5 0 1 0 6 15.5Z")
            strokePath("M4 5.5H14M17 5.5H20M4 15.5H6M9 15.5H20")
        }
    }

    val SettingsFilled: ImageVector by lazy {
        strokeIcon("SettingsFilled") {
            fillPath("M10.4 2.4C10.55 1.85 11.05 1.45 11.65 1.45H12.35C12.95 1.45 13.45 1.85 13.6 2.4L13.95 3.7C14.55 3.88 15.11 4.13 15.64 4.44L16.82 3.8C17.32 3.53 17.95 3.63 18.35 4.03L18.85 4.53C19.25 4.93 19.35 5.56 19.08 6.06L18.44 7.24C18.75 7.77 19 8.33 19.18 8.93L20.48 9.28C21.03 9.43 21.43 9.93 21.43 10.53V11.23C21.43 11.83 21.03 12.33 20.48 12.48L19.18 12.83C19 13.43 18.75 13.99 18.44 14.52L19.08 15.7C19.35 16.2 19.25 16.83 18.85 17.23L18.35 17.73C17.95 18.13 17.32 18.23 16.82 17.96L15.64 17.32C15.11 17.63 14.55 17.88 13.95 18.06L13.6 19.36C13.45 19.91 12.95 20.31 12.35 20.31H11.65C11.05 20.31 10.55 19.91 10.4 19.36L10.05 18.06C9.45 17.88 8.89 17.63 8.36 17.32L7.18 17.96C6.68 18.23 6.05 18.13 5.65 17.73L5.15 17.23C4.75 16.83 4.65 16.2 4.92 15.7L5.56 14.52C5.25 13.99 5 13.43 4.82 12.83L3.52 12.48C2.97 12.33 2.57 11.83 2.57 11.23V10.53C2.57 9.93 2.97 9.43 3.52 9.28L4.82 8.93C5 8.33 5.25 7.77 5.56 7.24L4.92 6.06C4.65 5.56 4.75 4.93 5.15 4.53L5.65 4.03C6.05 3.63 6.68 3.53 7.18 3.8L8.36 4.44C8.89 4.13 9.45 3.88 10.05 3.7L10.4 2.4ZM12 14C13.66 14 15 12.66 15 11C15 9.34 13.66 8 12 8C10.34 8 9 9.34 9 11C9 12.66 10.34 14 12 14Z")
        }
    }

    // --- Directional UI ---
    val ArrowBack: ImageVector by lazy {
        strokeIcon("ArrowBack", autoMirrored = true) {
            strokePath("M19 12H5M11 6L5 12L11 18")
        }
    }

    val ChevronEnd: ImageVector by lazy {
        strokeIcon("ChevronEnd", autoMirrored = true) {
            strokePath("M9 6L15 12L9 18")
        }
    }

    val OpenInNew: ImageVector by lazy {
        strokeIcon("OpenInNew", autoMirrored = true) {
            strokePath("M14 4H20V10M20 4L11 13M10 6H6C4.9 6 4 6.9 4 8V18C4 19.1 4.9 20 6 20H16C17.1 20 18 19.1 18 18V14")
        }
    }

    // --- Common Actions ---
    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            strokePath("M11 19C15.42 19 19 15.42 19 11C19 6.58 15.42 3 11 3C6.58 3 3 6.58 3 11C3 15.42 6.58 19 11 19Z")
            strokePath("M21 21L16.7 16.7")
        }
    }

    val Add: ImageVector by lazy {
        strokeIcon("Add") {
            strokePath("M12 5V19M5 12H19")
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            strokePath("M18 6L6 18M6 6L18 18")
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            strokePath("M5 12.5L9.5 17L19 7.5")
        }
    }

    val Copy: ImageVector by lazy {
        strokeIcon("Copy") {
            strokePath("M9 9H19C20.1 9 21 9.9 21 11V19C21 20.1 20.1 21 19 21H9C7.9 21 7 20.1 7 19V11C7 9.9 7.9 9 9 9Z")
            strokePath("M15 9V5C15 3.9 14.1 3 13 3H5C3.9 3 3 3.9 3 5V13C3 14.1 3.9 15 5 15H7")
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("Eye") {
            strokePath("M2 12C4.5 7.5 8 5.5 12 5.5C16 5.5 19.5 7.5 22 12C19.5 16.5 16 18.5 12 18.5C8 18.5 4.5 16.5 2 12Z")
            strokePath("M12 14.5C13.38 14.5 14.5 13.38 14.5 12C14.5 10.62 13.38 9.5 12 9.5C10.62 9.5 9.5 10.62 9.5 12C9.5 13.38 10.62 14.5 12 14.5Z")
        }
    }

    val EyeOff: ImageVector by lazy {
        strokeIcon("EyeOff") {
            strokePath("M3 3L21 21")
            strokePath("M10.6 10.6C10.22 10.97 10 11.46 10 12C10 13.1 10.9 14 12 14C12.54 14 13.03 13.78 13.4 13.4")
            strokePath("M6.6 6.7C4.75 7.95 3.2 9.75 2 12C4.5 16.5 8 18.5 12 18.5C13.7 18.5 15.3 18.1 16.75 17.35")
            strokePath("M9.8 5.75C10.52 5.58 11.25 5.5 12 5.5C16 5.5 19.5 7.5 22 12C21.15 13.52 20.15 14.8 19.05 15.8")
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit") {
            strokePath("M16.5 3.5L20.5 7.5L7.5 20.5H3.5V16.5L16.5 3.5Z")
            strokePath("M14 6L18 10")
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            strokePath("M4 7H20M9 7V4H15V7M6 7L7 19C7 20.1 7.9 21 9 21H15C16.1 21 17 20.1 17 19L18 7")
            strokePath("M10 11V17M14 11V17")
        }
    }

    val Restore: ImageVector by lazy {
        strokeIcon("Restore") {
            strokePath("M3 12A9 9 0 1 0 6 5.3L3 8M3 3V8H8")
            strokePath("M12 7V12L15 14")
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            strokePath("M21 12A9 9 0 0 0 5.6 5.6L3 8M3 3V8H8M3 12A9 9 0 0 0 18.4 18.4L21 16M21 21V16H16")
        }
    }

    val Sort: ImageVector by lazy {
        strokeIcon("Sort") {
            strokePath("M4 6H20M7 12H17M10 18H14")
        }
    }

    val Favorite: ImageVector by lazy {
        strokeIcon("Favorite") {
            strokePath("M12 20.5C12 20.5 4 15.2 4 9.2C4 6.6 6.1 4.5 8.7 4.5C10.2 4.5 11.4 5.2 12 6.3C12.6 5.2 13.8 4.5 15.3 4.5C17.9 4.5 20 6.6 20 9.2C20 15.2 12 20.5 12 20.5Z")
        }
    }

    val FavoriteFilled: ImageVector by lazy {
        strokeIcon("FavoriteFilled") {
            fillPath("M12 21.35L10.55 20.03C5.4 15.36 2 12.28 2 8.5C2 5.42 4.42 3 7.5 3C9.24 3 10.91 3.81 12 5.09C13.09 3.81 14.76 3 16.5 3C19.58 3 22 5.42 22 8.5C22 12.28 18.6 15.36 13.45 20.04L12 21.35Z")
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("Lock") {
            strokePath("M6 11H18C19.1 11 20 11.9 20 13V19C20 20.1 19.1 21 18 21H6C4.9 21 4 20.1 4 19V13C4 11.9 4.9 11 6 11Z")
            strokePath("M8 11V7C8 4.79 9.79 3 12 3C14.21 3 16 4.79 16 7V11")
            strokePath("M12 15.5V17")
        }
    }

    val Biometric: ImageVector by lazy {
        strokeIcon("Biometric") {
            strokePath("M12 11V14M9 9.5C9 7.84 10.34 6.5 12 6.5C13.66 6.5 15 7.84 15 9.5V13.5C15 15.7 13.7 17.6 11.8 18.4")
            strokePath("M6.5 10.5C6.5 7.19 8.96 4.5 12 4.5C15.04 4.5 17.5 7.19 17.5 10.5V13C17.5 15.5 16.7 17.8 15.3 19.5")
            strokePath("M6.5 14C6.5 16 7.1 17.9 8.2 19.4")
            strokePath("M4 8V5.5C4 4.67 4.67 4 5.5 4H8M16 4H18.5C19.33 4 20 4.67 20 5.5V8M4 16V18.5C4 19.33 4.67 20 5.5 20H8M16 20H18.5C19.33 20 20 19.33 20 18.5V16")
        }
    }

    val Backup: ImageVector by lazy {
        strokeIcon("Backup") {
            strokePath("M7 18H17.5C19.99 18 22 16.1 22 13.75C22 11.55 20.24 9.75 18 9.52C17.4 6.9 15.1 5 12.3 5C9.5 5 7.2 6.9 6.6 9.5C4.5 9.9 3 11.6 3 13.6C3 16 4.8 18 7 18Z")
            strokePath("M12 15.5V10.5M9.5 12.5L12 10L14.5 12.5")
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("Folder") {
            strokePath("M3 7C3 5.9 3.9 5 5 5H9.5L11.5 7.5H19C20.1 7.5 21 8.4 21 9.5V17C21 18.1 20.1 19 19 19H5C3.9 19 3 18.1 3 17V7Z")
        }
    }

    val Note: ImageVector by lazy {
        strokeIcon("Note") {
            strokePath("M6 3H14.5L19 7.5V19C19 20.1 18.1 21 17 21H6C4.9 21 4 20.1 4 19V5C4 3.9 4.9 3 6 3Z")
            strokePath("M14 3V8H19M8 12H15M8 16H13")
        }
    }

    val Category: ImageVector by lazy {
        strokeIcon("Category") {
            strokePath("M4 4H10V10H4V4ZM14 4H20V10H14V4ZM4 14H10V20H4V14ZM14 17A3 3 0 1 0 20 17A3 3 0 1 0 14 17Z")
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("Sun") {
            strokePath("M12 16C14.21 16 16 14.21 16 12C16 9.79 14.21 8 12 8C9.79 8 8 9.79 8 12C8 14.21 9.79 16 12 16Z")
            strokePath("M12 2.5V4.5M12 19.5V21.5M4.5 12H2.5M21.5 12H19.5M18.7 5.3L17.3 6.7M6.7 17.3L5.3 18.7M18.7 18.7L17.3 17.3M6.7 6.7L5.3 5.3")
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            strokePath("M20 14.5A8.5 8.5 0 0 1 9.5 4A8.5 8.5 0 1 0 20 14.5Z")
        }
    }

    val Palette: ImageVector by lazy {
        strokeIcon("Palette") {
            strokePath("M12 3C7.03 3 3 7.03 3 12C3 16.97 7.03 21 12 21C13.1 21 14 20.1 14 19C14 18.5 13.8 18.05 13.48 17.7C13.18 17.38 13 16.95 13 16.5C13 15.4 13.9 14.5 15 14.5H17C19.21 14.5 21 12.71 21 10.5C21 6.36 16.97 3 12 3Z")
            strokePath("M7.5 11.5H7.51M10.5 7.5H10.51M15.5 8.5H15.51")
        }
    }

    val Language: ImageVector by lazy {
        strokeIcon("Language") {
            strokePath("M12 21C16.97 21 21 16.97 21 12C21 7.03 16.97 3 12 3C7.03 3 3 7.03 3 12C3 16.97 7.03 21 12 21Z")
            strokePath("M3.5 9.5H20.5M3.5 14.5H20.5M12 3C14.5 5.8 15.7 8.8 15.7 12C15.7 15.2 14.5 18.2 12 21C9.5 18.2 8.3 15.2 8.3 12C8.3 8.8 9.5 5.8 12 3Z")
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("Info") {
            strokePath("M12 21C16.97 21 21 16.97 21 12C21 7.03 16.97 3 12 3C7.03 3 3 7.03 3 12C3 16.97 7.03 21 12 21Z")
            strokePath("M12 11V16M12 8H12.01")
        }
    }

    val Warning: ImageVector by lazy {
        strokeIcon("Warning") {
            strokePath("M10.3 4.3L2.6 17.5C1.9 18.7 2.8 20.2 4.2 20.2H19.8C21.2 20.2 22.1 18.7 21.4 17.5L13.7 4.3C13 3.1 11 3.1 10.3 4.3Z")
            strokePath("M12 9.5V13.5M12 16.8H12.01")
        }
    }

    val Schedule: ImageVector by lazy {
        strokeIcon("Schedule") {
            strokePath("M12 21C16.97 21 21 16.97 21 12C21 7.03 16.97 3 12 3C7.03 3 3 7.03 3 12C3 16.97 7.03 21 12 21Z")
            strokePath("M12 7V12L15.5 14")
        }
    }

    val Person: ImageVector by lazy {
        strokeIcon("Person") {
            strokePath("M12 11C14.21 11 16 9.21 16 7C16 4.79 14.21 3 12 3C9.79 3 8 4.79 8 7C8 9.21 9.79 11 12 11Z")
            strokePath("M4.5 20C4.5 16.96 7.86 14.5 12 14.5C16.14 14.5 19.5 16.96 19.5 20")
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("ArrowUp") {
            strokePath("M12 19V5M6 11L12 5L18 11")
        }
    }

    val ArrowDown: ImageVector by lazy {
        strokeIcon("ArrowDown") {
            strokePath("M12 5V19M6 13L12 19L18 13")
        }
    }

    // --- Extended set: categories, settings, typing shortcuts ---
    val Mail: ImageVector by lazy {
        strokeIcon("Mail") {
            strokePath("M5 5H19C20.1 5 21 5.9 21 7V17C21 18.1 20.1 19 19 19H5C3.9 19 3 18.1 3 17V7C3 5.9 3.9 5 5 5Z")
            strokePath("M3.5 7.5L12 13L20.5 7.5")
        }
    }

    val Link: ImageVector by lazy {
        strokeIcon("Link") {
            strokePath("M10 13A5 5 0 0 0 17.54 13.54L20.54 10.54A5 5 0 0 0 13.47 3.47L11.75 5.18")
            strokePath("M14 11A5 5 0 0 0 6.46 10.46L3.46 13.46A5 5 0 0 0 10.53 20.53L12.24 18.82")
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell") {
            strokePath("M6 9C6 5.69 8.69 3 12 3C15.31 3 18 5.69 18 9C18 15 20 16.5 20 16.5H4C4 16.5 6 15 6 9Z")
            strokePath("M10 20C10.35 20.6 11.1 21 12 21C12.9 21 13.65 20.6 14 20")
        }
    }

    val Help: ImageVector by lazy {
        strokeIcon("Help") {
            strokePath("M12 21C16.97 21 21 16.97 21 12C21 7.03 16.97 3 12 3C7.03 3 3 7.03 3 12C3 16.97 7.03 21 12 21Z")
            strokePath("M9.5 9.5C9.5 8.12 10.62 7 12 7C13.38 7 14.5 8.12 14.5 9.5C14.5 11 12 11.5 12 13.5")
            strokePath("M12 17H12.01")
        }
    }

    val Star: ImageVector by lazy {
        strokeIcon("Star") {
            strokePath("M12 3.5L14.6 8.9L20.5 9.7L16.2 13.8L17.3 19.7L12 16.9L6.7 19.7L7.8 13.8L3.5 9.7L9.4 8.9L12 3.5Z")
        }
    }

    val Wifi: ImageVector by lazy {
        strokeIcon("Wifi") {
            strokePath("M2.5 9C5 6.6 8.3 5.2 12 5.2C15.7 5.2 19 6.6 21.5 9")
            strokePath("M5.5 12.5C7.2 11 9.5 10 12 10C14.5 10 16.8 11 18.5 12.5")
            strokePath("M8.7 16C9.5 15.3 10.7 14.8 12 14.8C13.3 14.8 14.5 15.3 15.3 16")
            strokePath("M12 19H12.01")
        }
    }

    val Card: ImageVector by lazy {
        strokeIcon("Card") {
            strokePath("M4 6H20C21.1 6 22 6.9 22 8V16C22 17.1 21.1 18 20 18H4C2.9 18 2 17.1 2 16V8C2 6.9 2.9 6 4 6Z")
            strokePath("M2 10.5H22")
            strokePath("M6 15H9")
        }
    }

    val Work: ImageVector by lazy {
        strokeIcon("Work") {
            strokePath("M5 8H19C20.1 8 21 8.9 21 10V18C21 19.1 20.1 20 19 20H5C3.9 20 3 19.1 3 18V10C3 8.9 3.9 8 5 8Z")
            strokePath("M9 8V6C9 5.45 9.45 5 10 5H14C14.55 5 15 5.45 15 6V8")
            strokePath("M3 13H21")
        }
    }

    val School: ImageVector by lazy {
        strokeIcon("School") {
            strokePath("M12 4L2.5 9L12 14L21.5 9L12 4Z")
            strokePath("M6 11.5V16C6 16 8.5 18.5 12 18.5C15.5 18.5 18 16 18 16V11.5")
            strokePath("M21.5 9V14")
        }
    }

    val Gamepad: ImageVector by lazy {
        strokeIcon("Gamepad") {
            strokePath("M7 8H17C19.76 8 22 10.24 22 13V15C22 16.1 21.1 17 20 17C19.2 17 18.5 16.5 18.2 15.8L17.5 14.2C17.2 13.5 16.5 13 15.7 13H8.3C7.5 13 6.8 13.5 6.5 14.2L5.8 15.8C5.5 16.5 4.8 17 4 17C2.9 17 2 16.1 2 15V13C2 10.24 4.24 8 7 8Z")
            strokePath("M7 10.5V12.5M6 11.5H8")
            strokePath("M16 11H16.01M18 12.5H18.01")
        }
    }

    val Cart: ImageVector by lazy {
        strokeIcon("Cart") {
            strokePath("M3 4H5.5L7.6 14.5C7.7 15 8.1 15.3 8.6 15.3H17.5C18 15.3 18.4 15 18.5 14.5L20 8H6")
            strokePath("M9 19.5H9.01M17 19.5H17.01")
        }
    }

    val Clipboard: ImageVector by lazy {
        strokeIcon("Clipboard") {
            strokePath("M9 4H15C15.55 4 16 4.45 16 5V6H8V5C8 4.45 8.45 4 9 4Z")
            strokePath("M8 5H6C4.9 5 4 5.9 4 7V19C4 20.1 4.9 21 6 21H18C19.1 21 20 20.1 20 19V7C20 5.9 19.1 5 18 5H16")
        }
    }

    val Bolt: ImageVector by lazy {
        strokeIcon("Bolt") {
            strokePath("M13 3L5 13.5H11L10 21L19 10H13L13 3Z")
        }
    }

    val Tune: ImageVector by lazy {
        strokeIcon("Tune") {
            strokePath("M4 7H14M18 7H20M4 17H6M10 17H20")
            strokePath("M14 7A2 2 0 1 0 18 7A2 2 0 1 0 14 7Z")
            strokePath("M6 17A2 2 0 1 0 10 17A2 2 0 1 0 6 17Z")
        }
    }

    val Keyboard: ImageVector by lazy {
        strokeIcon("Keyboard") {
            strokePath("M4 7H20C21.1 7 22 7.9 22 9V17C22 18.1 21.1 19 20 19H4C2.9 19 2 18.1 2 17V9C2 7.9 2.9 7 4 7Z")
            strokePath("M6 11H6.01M10 11H10.01M14 11H14.01M18 11H18.01M8 15H16")
        }
    }

    val AtSign: ImageVector by lazy {
        strokeIcon("AtSign") {
            strokePath("M16 12A4 4 0 1 0 8 12A4 4 0 1 0 16 12Z")
            strokePath("M16 8V13C16 14.66 17.34 16 19 16C20.66 16 21 14.5 21 12C21 7 17 3 12 3C7 3 3 7 3 12C3 17 7 21 12 21C14 21 15.7 20.4 17 19.5")
        }
    }

    val Chat: ImageVector by lazy {
        strokeIcon("Chat") {
            strokePath("M20 4H4C2.9 4 2 4.9 2 6V20L6 16H20C21.1 16 22 15.1 22 14V6C22 4.9 21.1 4 20 4Z")
        }
    }

    val Timer: ImageVector by lazy {
        strokeIcon("Timer") {
            strokePath("M12 21C16.42 21 20 17.42 20 13C20 8.58 16.42 5 12 5C7.58 5 4 8.58 4 13C4 17.42 7.58 21 12 21Z")
            strokePath("M12 13L15 10M9.5 2.5H14.5")
        }
    }

    val Cloud: ImageVector by lazy {
        strokeIcon("Cloud") {
            strokePath("M7 18H17.5C19.99 18 22 16.1 22 13.75C22 11.55 20.24 9.75 18 9.52C17.4 6.9 15.1 5 12.3 5C9.5 5 7.2 6.9 6.6 9.5C4.5 9.9 3 11.6 3 13.6C3 16 4.8 18 7 18Z")
        }
    }

    // --- Brand marks used on service badges (drawn white on the brand color) ---
    val BrandCamera: ImageVector by lazy {
        strokeIcon("BrandCamera") {
            strokePath("M7 3H17C19.2 3 21 4.8 21 7V17C21 19.2 19.2 21 17 21H7C4.8 21 3 19.2 3 17V7C3 4.8 4.8 3 7 3Z")
            strokePath("M16 12A4 4 0 1 0 8 12A4 4 0 1 0 16 12Z")
            strokePath("M17.5 6.5H17.51")
        }
    }

    val BrandX: ImageVector by lazy {
        strokeIcon("BrandX") {
            strokePath("M5 4L19 20M19 4L5 20")
        }
    }

    val BrandYouTube: ImageVector by lazy {
        strokeIcon("BrandYouTube") {
            fillPath("M10 8.2L16 12L10 15.8V8.2Z")
        }
    }

    val BrandSend: ImageVector by lazy {
        strokeIcon("BrandSend") {
            strokePath("M21 3L10 14M21 3L14.5 21L10 14L3 9.5L21 3Z")
        }
    }

    val BrandCode: ImageVector by lazy {
        strokeIcon("BrandCode") {
            strokePath("M8 7L3 12L8 17M16 7L21 12L16 17M13.5 5L10.5 19")
        }
    }

    val BrandGrid: ImageVector by lazy {
        strokeIcon("BrandGrid") {
            fillPath("M3 3H11V11H3V3ZM13 3H21V11H13V3ZM3 13H11V21H3V13ZM13 13H21V21H13V13Z")
        }
    }

}

/** Maps the controlled category icon keys (see Categories.controlledIcons) to real vector icons. */
fun categoryIconFor(key: String): ImageVector = when (key) {
    "folder" -> VaultIcons.Folder
    "lock" -> VaultIcons.Lock
    "work" -> VaultIcons.Work
    "star" -> VaultIcons.Star
    "home" -> VaultIcons.Home
    "card" -> VaultIcons.Card
    "school" -> VaultIcons.School
    "globe" -> VaultIcons.Language
    else -> VaultIcons.Category
}

/** Icon for each built-in category id (ids are stable, independent of translated labels). */
fun builtInCategoryIcon(id: String): ImageVector = when (id) {
    "social" -> VaultIcons.Chat
    "email" -> VaultIcons.Mail
    "work" -> VaultIcons.Work
    "finance" -> VaultIcons.Card
    "shopping" -> VaultIcons.Cart
    "gaming" -> VaultIcons.Gamepad
    "education" -> VaultIcons.School
    "wifi" -> VaultIcons.Wifi
    else -> VaultIcons.Folder
}
