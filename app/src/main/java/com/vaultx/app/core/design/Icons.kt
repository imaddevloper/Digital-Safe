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
            strokePath("M5 4H19C20.1 4 21 4.9 21 6V18C21 19.1 20.1 20 19 20H5C3.9 20 3 19.1 3 18V6C3 4.9 3.9 4 5 4Z")
            strokePath("M12 14C13.66 14 15 12.66 15 11C15 9.34 13.66 8 12 8C10.34 8 9 9.34 9 11C9 12.66 10.34 14 12 14Z")
            strokePath("M12 14V16.5")
        }
    }

    val VaultFilled: ImageVector by lazy {
        strokeIcon("VaultFilled") {
            fillPath("M5 3.5H19C20.38 3.5 21.5 4.62 21.5 6V18C21.5 19.38 20.38 20.5 19 20.5H5C3.62 20.5 2.5 19.38 2.5 18V6C2.5 4.62 3.62 3.5 5 3.5ZM12 7.75C10.07 7.75 8.5 9.32 8.5 11.25C8.5 12.82 9.54 14.15 10.97 14.59V16.25C10.97 16.8 11.42 17.25 11.97 17.25H12.03C12.58 17.25 13.03 16.8 13.03 16.25V14.59C14.46 14.15 15.5 12.82 15.5 11.25C15.5 9.32 13.93 7.75 12 7.75Z")
        }
    }

    val Key: ImageVector by lazy {
        strokeIcon("Key") {
            strokePath("M14.5 12.5C14.5 14.99 12.49 17 10 17C7.51 17 5.5 14.99 5.5 12.5C5.5 10.01 7.51 8 10 8C12.49 8 14.5 10.01 14.5 12.5Z")
            strokePath("M13.5 9.5L19.5 3.5M17.5 5.5L19.5 7.5M15.5 7.5L17.5 9.5")
        }
    }

    val KeyFilled: ImageVector by lazy {
        strokeIcon("KeyFilled") {
            fillPath("M20.2 3.8C19.8 3.4 19.15 3.4 18.75 3.8L12.6 9.95C11.75 9.35 10.7 9 9.55 9C6.48 9 4 11.48 4 14.55C4 17.62 6.48 20.1 9.55 20.1C12.62 20.1 15.1 17.62 15.1 14.55C15.1 13.4 14.75 12.35 14.15 11.5L16.2 9.45L17.65 10.9C18.04 11.29 18.67 11.29 19.06 10.9C19.45 10.51 19.45 9.88 19.06 9.49L17.61 8.04L20.2 5.45C20.6 5.05 20.6 4.2 20.2 3.8ZM9.55 16.5C8.47 16.5 7.6 15.63 7.6 14.55C7.6 13.47 8.47 12.6 9.55 12.6C10.63 12.6 11.5 13.47 11.5 14.55C11.5 15.63 10.63 16.5 9.55 16.5Z")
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
            strokePath("M4 17V18C4 19.1 4.9 20 6 20H18C19.1 20 20 19.1 20 18V17")
            strokePath("M12 4V15M7.5 8.5L12 4L16.5 8.5")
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
}
