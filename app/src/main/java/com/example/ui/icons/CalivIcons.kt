package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-bloat vector icon set replacing the ~19 MB material-icons-extended artifact.
 */
object CalivIcons {

    private fun icon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply(block).build()

    private fun ImageVector.Builder.fillPath(
        pathData: String,
        fillType: PathFillType = PathFillType.NonZero
    ) {
        path(
            fill = SolidColor(Color.Black),
            pathFillType = fillType
        ) {
            // Simple SVG path parser for M, L, H, V, C, Q, A, Z and lowercase relative commands
            parsePathString(pathData)
        }
    }

    val Backspace: ImageVector by lazy {
        icon("Backspace", autoMirror = true) {
            fillPath("M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zm-3.7,13.3c-0.39,0.39 -1.02,0.39 -1.41,0L14,13.41l-2.89,2.89c-0.39,0.39 -1.02,0.39 -1.41,0 -0.39,-0.39 -0.39,-1.02 0,-1.41L12.59,12 9.7,9.11c-0.39,-0.39 -0.39,-1.02 0,-1.41 0.39,-0.39 1.02,-0.39 1.41,0L14,10.59l2.89,-2.89c0.39,-0.39 1.02,-0.39 1.41,0 0.39,0.39 0.39,1.02 0,1.41L15.41,12l2.89,2.89c0.38,0.38 0.38,1.02 0,1.41z")
        }
    }

    val BookmarkAdd: ImageVector by lazy {
        icon("BookmarkAdd") {
            fillPath("M21,7h-2v2h-2V7h-2V5h2V3h2v2h2V7zM19,21l-7,-3l-7,3V5c0,-1.1 0.9,-2 2,-2h7c-0.63,0.84 -1,1.87 -1,3c0,2.76 2.24,5 5,5c0.34,0 0.68,-0.03 1,-0.1V21z")
        }
    }

    val ContentCopy: ImageVector by lazy {
        icon("ContentCopy") {
            fillPath("M15,20H5V7c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1v13c0,1.1 0.9,2 2,2h10c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1zM20,16V4c0,-1.1 -0.9,-2 -2,-2H9c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h9c1.1,0 2,-0.9 2,-2zM18,16H9V4h9v12z")
        }
    }

    val CloudOff: ImageVector by lazy {
        icon("CloudOff") {
            fillPath("M22.11,21.46L2.39,1.73C2.0,1.34 1.37,1.34 0.98,1.73c-0.39,0.39 -0.39,1.02 0,1.41l2.75,2.75C2.7,6.71 2,7.99 2,9.5C2,12.54 4.46,15 7.5,15H16l3.36,3.36c0.39,0.39 1.02,0.39 1.41,0C21.16,17.97 21.16,17.34 20.77,16.95zM19.35,10.04C18.67,6.59 15.64,4 12,4c-1.33,0 -2.57,0.36 -3.65,0.97l8.58,8.58C18.88,13.06 20,11.69 20,10C20,10.01 19.36,10.04 19.35,10.04z")
        }
    }

    val SwapVert: ImageVector by lazy {
        icon("SwapVert") {
            fillPath("M16,17.01V11c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1v6.01h-1.79c-0.45,0 -0.67,0.54 -0.35,0.85l2.79,2.78c0.2,0.19 0.51,0.19 0.71,0l2.79,-2.78c0.32,-0.31 0.09,-0.85 -0.35,-0.85H16zM8.65,3.35L5.86,6.14c-0.32,0.31 -0.1,0.85 0.35,0.85H8V13c0,0.55 0.45,1 1,1s1,-0.45 1,-1V6.99h1.79c0.45,0 0.67,-0.54 0.35,-0.85L9.35,3.35c-0.19,-0.19 -0.51,-0.19 -0.7,0z")
        }
    }

    val SwapHoriz: ImageVector by lazy {
        icon("SwapHoriz") {
            fillPath("M6.14,11.86l-2.78,2.79c-0.19,0.2 -0.19,0.51 0,0.71l2.78,2.79c0.31,0.32 0.85,0.09 0.85,-0.35V16H13c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1H6.99v-1.79c0,-0.45 -0.54,-0.67 -0.85,-0.35zM20.65,8.65l-2.78,-2.79c-0.31,-0.32 -0.85,-0.09 -0.85,0.35V8H11c-0.55,0 -1,0.45 -1,1s0.45,1 1,1h6.01v1.79c0,0.45 0.54,0.67 0.85,0.35l2.78,-2.79c0.2,-0.19 0.2,-0.51 0.01,-0.7z")
        }
    }

    val StarOutline: ImageVector by lazy {
        icon("StarOutline") {
            fillPath("M19.65,9.04l-4.84,-0.42 -1.89,-4.45c-0.34,-0.81 -1.5,-0.81 -1.84,0L9.19,8.63l-4.83,0.41c-0.88,0.07 -1.24,1.17 -0.57,1.75l3.67,3.18 -1.1,4.72c-0.2,0.86 0.73,1.54 1.49,1.08l4.15,-2.5 4.15,2.51c0.76,0.46 1.69,-0.22 1.49,-1.08l-1.1,-4.73 3.67,-3.18c0.67,-0.58 0.32,-1.68 -0.56,-1.75zM12,15.4l-3.76,2.27 1,-4.28 -3.32,-2.88 4.38,-0.38L12,6.1l1.71,4.04 4.38,0.38 -3.32,2.88 1,4.28L12,15.4z")
        }
    }

    val Remove: ImageVector by lazy {
        icon("Remove") {
            fillPath("M18,13H6c-0.55,0 -1,-0.45 -1,-1s0.45,-1 1,-1h12c0.55,0 1,0.45 1,1s-0.45,1 -1,1z")
        }
    }

    val DeleteForever: ImageVector by lazy {
        icon("DeleteForever") {
            fillPath("M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM9.17,12.59c-0.39,-0.39 -0.39,-1.02 0,-1.41 0.39,-0.39 1.02,-0.39 1.41,0L12,12.59l1.41,-1.41c0.39,-0.39 1.02,-0.39 1.41,0 0.39,0.39 0.39,1.02 0,1.41L13.41,14l1.41,1.41c0.39,0.39 0.39,1.02 0,1.41 -0.39,0.39 -1.02,0.39 -1.41,0L12,15.41l-1.41,1.41c-0.39,0.39 -1.02,0.39 -1.41,0 -0.39,-0.39 -0.39,-1.02 0,-1.41L10.59,14l-1.42,-1.41zM18,4h-2.5l-0.71,-0.71c-0.18,-0.18 -0.44,-0.29 -0.7,-0.29H9.91c-0.26,0 -0.52,0.11 -0.7,0.29L8.5,4H6c-0.55,0 -1,0.45 -1,1s0.45,1 1,1h12c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1z")
        }
    }

    val DeleteSweep: ImageVector by lazy {
        icon("DeleteSweep") {
            fillPath("M15,16h4v2h-4v-2zM15,8h7v2h-7V8zM15,12h6v2h-6v-2zM3,18c0,1.1 0.9,2 2,2h6c1.1,0 2,-0.9 2,-2V8H3v10zM13,5h-2l-0.71,-0.71C10.11,4.11 9.85,4 9.59,4H6.41c-0.26,0 -0.52,0.11 -0.7,0.29L5,5H3C2.45,5 2,5.45 2,6s0.45,1 1,1h10c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1z")
        }
    }

    val History: ImageVector by lazy {
        icon("History") {
            fillPath("M13.26,3C8.17,2.86 4,6.95 4,12H2.21c-0.45,0 -0.67,0.54 -0.35,0.85l2.79,2.8c0.2,0.2 0.51,0.2 0.71,0l2.79,-2.8c0.31,-0.31 0.09,-0.85 -0.36,-0.85H6c0,-3.9 3.18,-7.05 7.1,-7 3.72,0.05 6.85,3.18 6.9,6.9 0.05,3.91 -3.1,7.1 -7,7.1 -1.61,0 -3.1,-0.55 -4.28,-1.48 -0.4,-0.31 -0.96,-0.28 -1.32,0.08 -0.42,0.42 -0.39,1.12 0.08,1.49C9.0,20.32 10.91,21 13,21c5.05,0 9.14,-4.17 9,-9.26C21.87,7.05 17.95,3.13 13.26,3zM12.5,8c-0.41,0 -0.75,0.34 -0.75,0.75v3.68c0,0.35 0.19,0.68 0.49,0.86l3.12,1.85c0.36,0.21 0.82,0.09 1.03,-0.26 0.21,-0.36 0.1,-0.82 -0.26,-1.03l-2.87,-1.71V8.75c-0.01,-0.41 -0.35,-0.75 -0.76,-0.75z")
        }
    }

    val Calculate: ImageVector by lazy {
        icon("Calculate") {
            fillPath("M19,3H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM13.03,7.06L14.09,6l1.41,1.41L16.91,6l1.06,1.06 -1.41,1.41 1.41,1.41 -1.06,1.06 -1.41,-1.4 -1.41,1.41 -1.06,-1.06 1.41,-1.41 -1.41,-1.42zM6.25,7.72h5v1.5h-5v-1.5zM11.5,16h-2v2H8v-2H6v-1.5h2v-2h1.5v2h2V16zM18,17.25h-5v-1.5h5v1.5zM18,14.75h-5v-1.5h5v1.5z")
        }
    }

    val Functions: ImageVector by lazy {
        icon("Functions") {
            fillPath("M18,5.5C18,4.67 17.33,4 16.5,4H7.56C6.7,4 6,4.7 6,5.56c0,0.28 0.12,0.55 0.32,0.74L12.5,12l-6.18,5.7C6.12,17.89 6,18.16 6,18.44C6,19.3 6.7,20 7.56,20h8.94c0.83,0 1.5,-0.67 1.5,-1.5S17.33,17 16.5,17H11l3.59,-3.59c0.78,-0.78 0.78,-2.05 0,-2.83L11,7h5.5C17.33,7 18,6.33 18,5.5z")
        }
    }

    val Cake: ImageVector by lazy {
        icon("Cake") {
            fillPath("M12,6c1.11,0 2,-0.9 2,-2 0,-0.38 -0.1,-0.73 -0.29,-1.03L12,0l-1.71,2.97C10.1,3.27 10,3.62 10,4c0,1.1 0.9,2 2,2zM18,9h-5V8c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1v1H6c-1.66,0 -3,1.34 -3,3v9c0,0.55 0.45,1 1,1h16c0.55,0 1,-0.45 1,-1v-9c0,-1.66 -1.34,-3 -3,-3zM19,20H5v-3c0.9,-0.01 1.76,-0.37 2.4,-1.01l1.09,-1.07 1.07,1.07c1.31,1.31 3.59,1.3 4.89,0l1.08,-1.07 1.07,1.07c0.64,0.64 1.5,1 2.4,1.01v3z")
        }
    }

    val Balance: ImageVector by lazy {
        icon("Balance") {
            fillPath("M13,7.83c0.85,-0.3 1.53,-0.98 1.83,-1.83H18l-2.61,6.09c-0.19,0.43 -0.16,0.92 0.08,1.33C16.09,14.43 17.2,15 18.5,15s2.41,-0.57 3.03,-1.58c0.24,-0.41 0.27,-0.9 0.08,-1.33L19,6h1c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1h-5.17C14.42,2.83 13.31,2 12,2s-2.42,0.83 -2.83,2H4C3.45,4 3,4.45 3,5s0.45,1 1,1h1l-2.61,6.09c-0.19,0.43 -0.16,0.92 0.08,1.33C3.09,14.43 4.2,15 5.5,15s2.41,-0.57 3.03,-1.58c0.24,-0.41 0.27,-0.9 0.08,-1.33L6,6h3.17c0.3,0.85 0.98,1.53 1.83,1.83V19H5c-0.55,0 -1,0.45 -1,1s0.45,1 1,1h14c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1h-6V7.83zM18.5,13c-0.61,0 -1.16,-0.28 -1.49,-0.74L18.5,8.79l1.49,3.47C19.66,12.72 19.11,13 18.5,13zM5.5,13c-0.61,0 -1.16,-0.28 -1.49,-0.74L5.5,8.79l1.49,3.47C6.66,12.72 6.11,13 5.5,13z")
        }
    }

    val Schedule: ImageVector by lazy {
        icon("Schedule") {
            fillPath("M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM12.5,7H11v6l5.25,3.15 0.75,-1.23 -4.5,-2.67z")
        }
    }

    val CurrencyExchange: ImageVector by lazy {
        icon("CurrencyExchange") {
            fillPath("M12.89,11.1c-1.78,-0.59 -2.64,-0.96 -2.64,-1.9 0,-1.02 1.11,-1.39 1.81,-1.39 1.31,0 1.79,0.99 1.9,1.34l1.58,-0.67c-0.15,-0.44 -0.82,-1.91 -2.66,-2.23V5h-1.75v1.26c-2.6,0.56 -2.62,2.85 -2.62,2.96 0,2.27 2.25,2.91 3.35,3.31 1.58,0.56 2.28,1.07 2.28,2.03 0,1.13 -1.05,1.61 -1.98,1.61 -1.82,0 -2.34,-1.87 -2.4,-2.09L8.1,14.75c0.63,2.19 2.28,2.78 3.02,2.96V19h1.75v-1.24c0.52,-0.09 3.02,-0.59 3.02,-3.22 0,-1.39 -0.6,-2.61 -3,-3.44zM3,12c0,-4.97 4.03,-9 9,-9 2.39,0 4.68,0.94 6.36,2.63l1.14,-1.14C20.0,4.17 20.5,4.45 20.5,4.94V9h-4.06c-0.49,0 -0.77,-0.5 -0.45,-0.84l1.15,-1.15C15.81,5.71 13.97,5 12,5c-3.87,0 -7,3.13 -7,7 0,0.55 -0.45,1 -1,1s-1,-0.45 -1,-1zM21,12c0,4.97 -4.03,9 -9,9 -2.39,0 -4.68,-0.94 -6.36,-2.63l-1.14,1.14C4.0,19.83 3.5,19.55 3.5,19.06V15h4.06c0.49,0 0.77,0.5 0.45,0.84l-1.15,1.15C8.19,18.29 10.03,19 12,19c3.87,0 7,-3.13 7,-7 0,-0.55 0.45,-1 1,-1s1,0.45 1,1z")
        }
    }

    val Code: ImageVector by lazy {
        icon("Code") {
            fillPath("M8.7,15.9L4.8,12l3.9,-3.9c0.39,-0.39 0.39,-1.01 0,-1.4 -0.39,-0.39 -1.01,-0.39 -1.4,0l-4.59,4.59c-0.39,0.39 -0.39,1.02 0,1.41l4.59,4.6c0.39,0.39 1.01,0.39 1.4,0 0.39,-0.39 0.39,-1.01 0,-1.4zM15.3,15.9l3.9,-3.9 -3.9,-3.9c-0.39,-0.39 -0.39,-1.01 0,-1.4 0.39,-0.39 1.01,-0.39 1.4,0l4.59,4.59c0.39,0.39 0.39,1.02 0,1.41l-4.59,4.6c-0.39,0.39 -1.01,0.39 -1.4,0 -0.39,-0.39 -0.39,-1.01 0,-1.4z")
        }
    }

    val Event: ImageVector by lazy {
        icon("Event") {
            fillPath("M17,12h-5v5h5v-5zM16,1v2H8V1H6v2H5c-1.11,0 -1.99,0.9 -1.99,2L3,19c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2h-1V1h-2zM19,19H5V8h14v11z")
        }
    }

    val CalendarToday: ImageVector by lazy {
        icon("CalendarToday") {
            fillPath("M20,3h-1V1h-2v2H7V1H5v2H4c-1.1,0 -2,0.9 -2,2v16c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM20,21H4V8h16v13z")
        }
    }

    val Straighten: ImageVector by lazy {
        icon("Straighten") {
            fillPath("M21,6H3c-1.1,0 -2,0.9 -2,2v8c0,1.1 0.9,2 2,2h18c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2zM21,16H3V8h2v4h2V8h2v4h2V8h2v4h2V8h2v4h2V8h2v8z")
        }
    }

    val Percent: ImageVector by lazy {
        icon("Percent") {
            fillPath("M7.5,11C9.43,11 11,9.43 11,7.5S9.43,4 7.5,4 4,5.57 4,7.5 5.57,11 7.5,11zM7.5,6C8.33,6 9,6.67 9,7.5S8.33,9 7.5,9 6,8.33 6,7.5 6.67,6 7.5,6zM4.0,18.59L18.59,4 20,5.41 5.41,20 4,18.59zM16.5,13c-1.93,0 -3.5,1.57 -3.5,3.5s1.57,3.5 3.5,3.5 3.5,-1.57 3.5,-3.5 -1.57,-3.5 -3.5,-3.5zM16.5,18c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z")
        }
    }

    val Today: ImageVector by lazy {
        icon("Today") {
            fillPath("M19,3h-1V1h-2v2H8V1H6v2H5c-1.11,0 -1.99,0.9 -1.99,2L3,19c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,19H5V8h14v11zM7,10h5v5H7v-5z")
        }
    }

    val MonitorWeight: ImageVector by lazy {
        icon("MonitorWeight") {
            fillPath("M19,3H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3zM12,12c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3s3,1.34 3,3S13.66,12 12,12zM10.5,9.5h1V8h-1V9.5zM11.5,9.5h1V8h-1V9.5zM12.5,9.5h1V8h-1V9.5z")
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            fillPath("M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6H13zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2H21zM15,9h2V7h4V5h-4V3h-2V9z")
        }
    }

    val School: ImageVector by lazy {
        icon("School") {
            fillPath("M5,13.18v4L12,21l7,-3.82v-4L12,17l-7,-3.82zM12,3L1,9l11,6 9,-4.91V17h2V9L12,3z")
        }
    }

    val Clear: ImageVector by lazy {
        icon("Clear") {
            fillPath("M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z")
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            fillPath("M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z")
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft", autoMirror = true) {
            fillPath("M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z")
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", autoMirror = true) {
            fillPath("M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z")
        }
    }

    val AccountBalance: ImageVector by lazy {
        icon("AccountBalance") {
            fillPath("M4,10h3v7H4V10zM10.5,10h3v7h-3V10zM2,19h20v3H2V19zM17,10h3v7h-3V10zM12,1L2,6v2h20V6L12,1z")
        }
    }

    val DateRange: ImageVector by lazy {
        icon("DateRange") {
            fillPath("M9,11H7v2h2V11zM13,11h-2v2h2V11zM17,11h-2v2h2V11zM19,4h-1V2h-2v2H8V2H6v2H5C3.89,4 3.01,4.9 3.01,6L3,20c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2zM19,20H5V9h14V20z")
        }
    }

    val Speed: ImageVector by lazy {
        icon("Speed") {
            fillPath("M20.38,8.57l-1.23,1.85c0.56,1.03 0.85,2.21 0.85,3.44 0,1.5 -0.45,2.89 -1.22,4.05H5.22C4.45,16.75 4,15.36 4,13.86c0,-4.42 3.58,-8 8,-8 1.67,0 3.22,0.52 4.5,1.4l1.45,-1.45C16.25,4.66 14.21,3.86 12,3.86c-5.52,0 -10,4.48 -10,10 0,2.21 0.72,4.25 1.94,5.91 0.19,0.26 0.49,0.41 0.81,0.41h14.5c0.32,0 0.62,-0.15 0.81,-0.41 1.22,-1.66 1.94,-3.7 1.94,-5.91 0,-1.94 -0.56,-3.76 -1.62,-5.29zM10.59,15.41c0.78,0.78 2.05,0.78 2.83,0l4.95,-7.07 -7.07,4.95c-0.78,0.78 -0.78,2.05 -0.71,2.12z")
        }
    }

    val LocalGasStation: ImageVector by lazy {
        icon("LocalGasStation") {
            fillPath("M19.77,7.23l0.01,-0.01 -3.72,-3.72L15,4.56l2.11,2.11C16.17,7.03 15.5,7.93 15.5,9c0,1.38 1.12,2.5 2.5,2.5 0.36,0 0.69,-0.08 1,-0.21v7.21c0,0.55 -0.45,1 -1,1s-1,-0.45 -1,-1V14c0,-1.1 -0.9,-2 -2,-2h-1V5c0,-1.1 -0.9,-2 -2,-2H6C4.9,3 4,3.9 4,5v16h10v-7.5h1.5v5c0,1.38 1.12,2.5 2.5,2.5s2.5,-1.12 2.5,-2.5V9c0,-0.69 -0.28,-1.32 -0.73,-1.77zM12,10H6V5h6v5zM18,10c-0.55,0 -1,-0.45 -1,-1s0.45,-1 1,-1 1,0.45 1,1 -0.45,1 -1,1z")
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            fillPath("M11,21h-1l1,-7H7.5c-0.58,0 -0.57,-0.32 -0.38,-0.66 0.19,-0.34 0.05,-0.08 0.07,-0.12C8.48,10.94 10.42,7.54 13,3h1l-1,7h3.5c0.49,0 0.56,0.33 0.47,0.51l-0.07,0.15C12.96,17.55 11,21 11,21z")
        }
    }

    val Landscape: ImageVector by lazy {
        icon("Landscape") {
            fillPath("M14,6l-3.75,5 2.85,3.8 -1.6,1.2C9.81,13.75 7,10 7,10l-6,8h22L14,6z")
        }
    }

    val Diamond: ImageVector by lazy {
        icon("Diamond") {
            fillPath("M12.16,3h-0.32L9.21,8.25h5.58L12.16,3zM16.46,8.25h5.16L19,3h-5.16L16.46,8.25zM21.38,9.75h-5.05L13.1,20.23 21.38,9.75zM14.77,9.75H9.23L12,19.16 14.77,9.75zM7.67,9.75H2.62l8.28,10.48L7.67,9.75zM10.16,3H5L2.38,8.25h5.16L10.16,3z")
        }
    }

    val Equalizer: ImageVector by lazy {
        icon("Equalizer") {
            fillPath("M10,20h4V4h-4V20zM4,20h4v-8H4V20zM16,9v11h4V9H16z")
        }
    }

    val PieChart: ImageVector by lazy {
        icon("PieChart") {
            fillPath("M11,2v20c-5.07,-0.5 -9,-4.79 -9,-10s3.93,-9.5 9,-10zM13.03,2v8.99H22c-0.47,-4.74 -4.24,-8.52 -8.97,-8.99zM13.03,13.01V22c4.74,-0.47 8.5,-4.25 8.97,-8.99H13.03z")
        }
    }

    val CompareArrows: ImageVector by lazy {
        icon("CompareArrows") {
            fillPath("M9.01,14H2v2h7.01v3L13,15l-3.99,-4V14zM14.99,13v-3H22V8h-7.01V5L11,9l3.99,4z")
        }
    }

    val Storage: ImageVector by lazy {
        icon("Storage") {
            fillPath("M2,20h20v-4H2V20zM4,17h2v2H4V17zM2,4v4h20V4H2zM6,7H4V5h2V7zM2,14h20v-4H2V14zM4,11h2v2H4V11z")
        }
    }

    val ExpandMore: ImageVector by lazy {
        icon("ExpandMore") {
            fillPath("M16.59,8.59L12,13.17 7.41,8.59 6,10l6,6 6,-6z")
        }
    }

    val ExpandLess: ImageVector by lazy {
        icon("ExpandLess") {
            fillPath("M12,8l-6,6 1.41,1.41L12,10.83l4.59,4.58L18,14z")
        }
    }

    val Shapes: ImageVector by lazy {
        icon("Shapes") {
            fillPath("M12,2L5.5,11h13L12,2zM17.5,13c-2.49,0 -4.5,2.01 -4.5,4.5s2.01,4.5 4.5,4.5 4.5,-2.01 4.5,-4.5 -2.01,-4.5 -4.5,-4.5zM3,21.5h8v-8H3v8z")
        }
    }

    val TextFields: ImageVector by lazy {
        icon("TextFields") {
            fillPath("M2.5,4v3h5v12h3V7h5V4H2.5zM21.5,9h-9v3h3v7h3v-7h3V9z")
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            fillPath("M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
        }
    }

    val Palette: ImageVector by lazy {
        icon("Palette") {
            fillPath("M12,3c-4.97,0 -9,4.03 -9,9 0,4.97 4.03,9 9,9 0.83,0 1.5,-0.67 1.5,-1.5 0,-0.39 -0.15,-0.74 -0.39,-1.01 -0.23,-0.26 -0.38,-0.61 -0.38,-0.99 0,-0.83 0.67,-1.5 1.5,-1.5H16c2.76,0 5,-2.24 5,-5 0,-4.42 -4.03,-8 -9,-8zM6.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5S5.67,9 6.5,9 8,9.67 8,10.5 7.33,12 6.5,12zM9.5,8C8.67,8 8,7.33 8,6.5S8.67,5 9.5,5s1.5,0.67 1.5,1.5S10.33,8 9.5,8zM14.5,8c-0.83,0 -1.5,-0.67 -1.5,-1.5S13.67,5 14.5,5s1.5,0.67 1.5,1.5S15.33,8 14.5,8zM17.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5S16.67,9 17.5,9s1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z")
        }
    }

    val LightMode: ImageVector by lazy {
        icon("LightMode") {
            fillPath("M12,7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5 5,-2.24 5,-5 -2.24,-5 -5,-5zM2,13h2c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1H2c-0.55,0 -1,0.45 -1,1s0.45,1 1,1zM20,13h2c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1h-2c-0.55,0 -1,0.45 -1,1s0.45,1 1,1zM11,2v2c0,0.55 0.45,1 1,1s1,-0.45 1,-1V2c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1zM11,20v2c0,0.55 0.45,1 1,1s1,-0.45 1,-1v-2c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1zM5.99,4.58c-0.39,-0.39 -1.03,-0.39 -1.41,0 -0.39,0.39 -0.39,1.03 0,1.41l1.06,1.06c0.39,0.39 1.03,0.39 1.41,0s0.39,-1.03 0,-1.41L5.99,4.58zM18.36,16.95c-0.39,-0.39 -1.03,-0.39 -1.41,0 -0.39,0.39 -0.39,1.03 0,1.41l1.06,1.06c0.39,0.39 1.03,0.39 1.41,0 0.39,-0.39 0.39,-1.03 0,-1.41l-1.06,-1.06zM19.42,5.99c0.39,-0.39 0.39,-1.03 0,-1.41 -0.39,-0.39 -1.03,-0.39 -1.41,0l-1.06,1.06c-0.39,0.39 -0.39,1.03 0,1.41s1.03,0.39 1.41,0l1.06,-1.06zM7.05,18.36c0.39,-0.39 0.39,-1.03 0,-1.41 -0.39,-0.39 -1.03,-0.39 -1.41,0l-1.06,1.06c-0.39,0.39 -0.39,1.03 0,1.41s1.03,0.39 1.41,0l1.06,-1.06z")
        }
    }

    val DarkMode: ImageVector by lazy {
        icon("DarkMode") {
            fillPath("M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9 9,-4.03 9,-9c0,-0.46 -0.04,-0.92 -0.1,-1.36 -0.98,1.37 -2.58,2.26 -4.4,2.26 -2.98,0 -5.4,-2.42 -5.4,-5.4 0,-1.81 0.89,-3.42 2.26,-4.4C12.92,3.04 12.46,3 12,3z")
        }
    }

    val CrescentStar: ImageVector by lazy {
        icon("CrescentStar") {
            fillPath("M12.5,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9c1.9,0 3.66,-0.59 5.11,-1.59 -3.35,-0.5 -5.91,-3.39 -5.91,-6.91s2.56,-6.41 5.91,-6.91C16.16,3.59 14.4,3 12.5,3z")
            fillPath("M18,7l0.9,2.1L21,10l-2.1,0.9L18,13l-0.9,-2.1L15,10l2.1,-0.9L18,7z")
        }
    }

    val Explore: ImageVector by lazy {
        icon("Explore") {
            fillPath("M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zm0,18c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8zm-5.5,-2.5l7.51,-3.49L17.5,6.5 9.99,9.99 6.5,17.5zm5.5,-6.6c0.61,0 1.1,0.49 1.1,1.1s-0.49,1.1 -1.1,1.1 -1.1,-0.49 -1.1,-1.1 0.49,-1.1 1.1,-1.1z")
        }
    }

    val AccountBalanceWallet: ImageVector by lazy {
        icon("AccountBalanceWallet") {
            fillPath("M21,18v1c0,1.1 -0.9,2 -2,2H5c-1.11,0 -2,-0.9 -2,-2V5c0,-1.1 0.89,-2 2,-2h14c1.1,0 2,0.9 2,2v1h-9c-1.11,0 -2,0.9 -2,2v8c0,1.1 0.89,2 2,2h9zm-9,-2h10V8H12v8zm4,-2.5c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z")
        }
    }

    val AccountTree: ImageVector by lazy {
        icon("AccountTree") {
            fillPath("M22,11V3h-7v3H9V3H2v8h7V8h2v10h4v3h7v-8h-7v3h-2V8h2v3h7z")
        }
    }

    val TouchApp: ImageVector by lazy {
        icon("TouchApp") {
            fillPath("M9,11.24V7.5C9,6.12 10.12,5 11.5,5S14,6.12 14,7.5v3.74c1.21,-0.81 2,-2.18 2,-3.74C16,5.01 13.99,3 11.5,3S7,5.01 7,7.5c0,1.56 0.79,2.93 2,3.74zm9.84,4.63l-4.54,-2.26c-0.17,-0.07 -0.35,-0.11 -0.54,-0.11H13v-6C13,6.67 12.33,6 11.5,6S10,6.67 10,7.5v10.74l-3.43,-0.72c-0.08,-0.01 -0.15,-0.03 -0.24,-0.03 -0.31,0 -0.59,0.13 -0.79,0.33l-0.79,0.8 4.94,4.94c0.27,0.27 0.65,0.44 1.06,0.44h6.79c0.75,0 1.33,-0.55 1.44,-1.28l0.75,-5.27c0.01,-0.07 0.02,-0.14 0.02,-0.2 0,-0.62 -0.38,-1.16 -0.91,-1.38z")
        }
    }

    private fun androidx.compose.ui.graphics.vector.PathBuilder.parsePathString(d: String) {
        var i = 0
        val len = d.length
        var curX = 0f
        var curY = 0f
        var startX = 0f
        var startY = 0f
        var lastCtrlX = 0f
        var lastCtrlY = 0f
        var lastCmd = ' '

        fun skipSep() {
            while (i < len && (d[i].isWhitespace() || d[i] == ',')) i++
        }

        fun hasNum(): Boolean {
            skipSep()
            if (i >= len) return false
            val c = d[i]
            return c.isDigit() || c == '-' || c == '+' || c == '.'
        }

        fun nextFloat(): Float {
            skipSep()
            val start = i
            if (i < len && (d[i] == '-' || d[i] == '+')) i++
            var seenDot = false
            while (i < len) {
                val c = d[i]
                if (c.isDigit()) {
                    i++
                } else if (c == '.' && !seenDot) {
                    seenDot = true
                    i++
                } else {
                    break
                }
            }
            return d.substring(start, i).toFloat()
        }

        while (i < len) {
            skipSep()
            if (i >= len) break
            val ch = d[i]
            val cmd: Char
            if (ch.isLetter()) {
                cmd = ch
                i++
            } else {
                cmd = when (lastCmd) {
                    'M' -> 'L'
                    'm' -> 'l'
                    else -> lastCmd
                }
            }
            when (cmd) {
                'M' -> {
                    curX = nextFloat()
                    curY = nextFloat()
                    startX = curX
                    startY = curY
                    moveTo(curX, curY)
                    lastCmd = 'L'
                    while (hasNum()) {
                        curX = nextFloat()
                        curY = nextFloat()
                        lineTo(curX, curY)
                    }
                }
                'm' -> {
                    curX += nextFloat()
                    curY += nextFloat()
                    startX = curX
                    startY = curY
                    moveTo(curX, curY)
                    lastCmd = 'l'
                    while (hasNum()) {
                        curX += nextFloat()
                        curY += nextFloat()
                        lineTo(curX, curY)
                    }
                }
                'L' -> while (hasNum()) {
                    curX = nextFloat()
                    curY = nextFloat()
                    lineTo(curX, curY)
                }
                'l' -> while (hasNum()) {
                    curX += nextFloat()
                    curY += nextFloat()
                    lineTo(curX, curY)
                }
                'H' -> while (hasNum()) {
                    curX = nextFloat()
                    horizontalLineTo(curX)
                }
                'h' -> while (hasNum()) {
                    curX += nextFloat()
                    horizontalLineTo(curX)
                }
                'V' -> while (hasNum()) {
                    curY = nextFloat()
                    verticalLineTo(curY)
                }
                'v' -> while (hasNum()) {
                    curY += nextFloat()
                    verticalLineTo(curY)
                }
                'C' -> while (hasNum()) {
                    val x1 = nextFloat()
                    val y1 = nextFloat()
                    val x2 = nextFloat()
                    val y2 = nextFloat()
                    val x = nextFloat()
                    val y = nextFloat()
                    curveTo(x1, y1, x2, y2, x, y)
                    lastCtrlX = x2
                    lastCtrlY = y2
                    curX = x
                    curY = y
                }
                'c' -> while (hasNum()) {
                    val x1 = curX + nextFloat()
                    val y1 = curY + nextFloat()
                    val x2 = curX + nextFloat()
                    val y2 = curY + nextFloat()
                    val x = curX + nextFloat()
                    val y = curY + nextFloat()
                    curveTo(x1, y1, x2, y2, x, y)
                    lastCtrlX = x2
                    lastCtrlY = y2
                    curX = x
                    curY = y
                }
                'S' -> while (hasNum()) {
                    val x1 = if (lastCmd in charArrayOf('C', 'c', 'S', 's')) 2 * curX - lastCtrlX else curX
                    val y1 = if (lastCmd in charArrayOf('C', 'c', 'S', 's')) 2 * curY - lastCtrlY else curY
                    val x2 = nextFloat()
                    val y2 = nextFloat()
                    val x = nextFloat()
                    val y = nextFloat()
                    curveTo(x1, y1, x2, y2, x, y)
                    lastCtrlX = x2
                    lastCtrlY = y2
                    curX = x
                    curY = y
                    lastCmd = 'S'
                }
                's' -> while (hasNum()) {
                    val x1 = if (lastCmd in charArrayOf('C', 'c', 'S', 's')) 2 * curX - lastCtrlX else curX
                    val y1 = if (lastCmd in charArrayOf('C', 'c', 'S', 's')) 2 * curY - lastCtrlY else curY
                    val x2 = curX + nextFloat()
                    val y2 = curY + nextFloat()
                    val x = curX + nextFloat()
                    val y = curY + nextFloat()
                    curveTo(x1, y1, x2, y2, x, y)
                    lastCtrlX = x2
                    lastCtrlY = y2
                    curX = x
                    curY = y
                    lastCmd = 's'
                }
                'Z', 'z' -> {
                    close()
                    curX = startX
                    curY = startY
                }
            }
            if (cmd !in charArrayOf('M', 'm')) {
                lastCmd = cmd
            }
        }
    }
}
