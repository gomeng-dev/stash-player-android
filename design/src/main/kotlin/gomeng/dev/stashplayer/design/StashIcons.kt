package gomeng.dev.stashplayer.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// App-v5 uses lucide-react 1.96.0. The original vector data is covered by res/raw/license_lucide.txt.
// Build each glyph once, on first use. The calling MIUIX control supplies its size and tint.
object StashIcons {
    private val ink = SolidColor(Color.Black)

    private fun glyph(
        name: String,
        vararg paths: String,
        filled: Boolean = false,
        mirror: Boolean = false,
        solid: String? = null,
    ) = lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).apply {
            paths.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    fill = if (filled) ink else null,
                    stroke = ink,
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
            if (solid != null) addPath(pathData = addPathNodes(solid), fill = ink)
        }.build()
    }

    val Activity by glyph("Activity",
        "M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2",
    )
    val AppWindow by glyph("AppWindow",
        "M2 8h20",
        "M18 4v4",
        "M14 4v4",
        "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2Z",
    )
    val ArrowDown by glyph("ArrowDown", "m19 12-7 7-7-7", "M12 5v14")
    val ArrowDownUp by glyph("ArrowDownUp", "M17 4v16", "m21 8-4-4-4 4", "M7 20V4", "m3 16 4 4 4-4")
    val ArrowLeft by glyph("ArrowLeft", "M19 12H5", "m12 19-7-7 7-7", mirror = true)
    val ArrowUp by glyph("ArrowUp", "M12 19V5", "m5 12 7-7 7 7")
    val ArrowUpDown by glyph("ArrowUpDown", "M7 4v16", "m3 8 4-4 4 4", "M17 20V4", "m21 16-4 4-4-4")
    val ArrowUpLeft by glyph("ArrowUpLeft", "M17 17 7 7", "M7 17V7h10", mirror = true)
    val Bookmark by glyph("Bookmark",
        "M17 3a2 2 0 0 1 2 2v15a1 1 0 0 1-1.496.868l-4.512-2.578a2 2 0 0 0-1.984 0l-4.512 2.578A1 1 0 0 1 5 20V5a2 2 0 0 1 2-2z",
    )
    val BookmarkFilled by glyph("BookmarkFilled",
        "M17 3a2 2 0 0 1 2 2v15a1 1 0 0 1-1.496.868l-4.512-2.578a2 2 0 0 0-1.984 0l-4.512 2.578A1 1 0 0 1 5 20V5a2 2 0 0 1 2-2z",
        filled = true,
    )
    val Captions by glyph("Captions",
        "M7 15h4m4 0h2M7 11h2m4 0h4",
        "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z",
    )
    val Check by glyph("Check", "M20 6 9 17l-5-5")
    val ChevronDown by glyph("ChevronDown", "m6 9 6 6 6-6")
    val ChevronLeft by glyph("ChevronLeft", "m15 18-6-6 6-6", mirror = true)
    val ChevronRight by glyph("ChevronRight", "m9 18 6-6-6-6", mirror = true)
    val ChevronUp by glyph("ChevronUp", "m18 15-6-6-6 6")
    val ChevronsLeft by glyph("ChevronsLeft", "m18 17-5-5 5-5", "m11 17-5-5 5-5")
    val ChevronsRight by glyph("ChevronsRight", "m13 17 5-5-5-5", "m6 17 5-5-5-5")
    val ChevronsUpDown by glyph("ChevronsUpDown", "m7 9 5-5 5 5", "m7 15 5 5 5-5")
    val CirclePlay by glyph("CirclePlay",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
        "M9 9.003a1 1 0 0 1 1.517-.859l4.997 2.997a1 1 0 0 1 0 1.718l-4.997 2.997A1 1 0 0 1 9 14.996z",
    )
    val CircleX by glyph("CircleX", "m9 9 6 6", "m15 9-6 6", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z")
    val Clapperboard by glyph("Clapperboard",
        "m6.18 5.276 3.1 3.899",
        "M3 11h18v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
        "M20.2 6 3 11l-.9-2.4c-.3-1.1.3-2.2 1.3-2.5l13.5-4c1.1-.3 2.2.3 2.5 1.3z",
        "m12.296 3.464 3.02 3.956",
    )
    val CloudOff by glyph("CloudOff",
        "m2 2 20 20",
        "M18.796 18.81A4.5 4.5 0 0 1 17.5 19H9A7 7 0 0 1 5.79 5.78",
        "M10.94 5.274A7 7 0 0 1 15.71 10h1.79a4.5 4.5 0 0 1 4.222 6.057",
    )
    val Compass by glyph("Compass",
        "m16.24 7.76-1.804 5.411a2 2 0 0 1-1.265 1.265L7.76 16.24l1.804-5.411a2 2 0 0 1 1.265-1.265z",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z",
    )
    val Ellipsis by glyph("Ellipsis",
        "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
    )
    val EllipsisVertical by glyph("EllipsisVertical",
        "M11 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M11 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
    )
    val Expand by glyph("Expand",
        "M9 9 3 3",
        "M3 8V3h5",
        "m3 21 6-6",
        "M3 16v5h5",
        "M21 8V3h-5",
        "M21 16v5h-5",
        "m15 9 6-6",
        "m15 15 6 6",
    )
    val Eye by glyph("Eye",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z",
        "M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0",
    )
    val EyeOff by glyph("EyeOff",
        "m2 2 20 20",
        "M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143",
        "M14.084 14.158a3 3 0 0 1-4.242-4.242",
        "M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.8 10.8 0 0 1-1.444 2.49",
    )
    val FileVideo by glyph("FileVideo",
        "M15.033 13.44a.647.647 0 0 1 0 1.12l-4.065 2.352a.645.645 0 0 1-.968-.56v-4.704a.645.645 0 0 1 .967-.56z",
        "M14 2v5a1 1 0 0 0 1 1h5",
        "M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z",
    )
    val Film by glyph("Film",
        "M17 16.5h4",
        "M17 7.5h4",
        "M17 3v18",
        "M3 16.5h4",
        "M3 12h18",
        "M3 7.5h4",
        "M7 3v18",
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z",
    )
    val FingerprintPattern by glyph("FingerprintPattern",
        "M9 6.8a6 6 0 0 1 9 5.2v2",
        "M8.65 22c.21-.66.45-1.32.57-2",
        "M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2",
        "M21.8 16c.2-2 .131-5.354 0-6",
        "M2 16h.01",
        "M2 12a10 10 0 0 1 18-6",
        "M17.29 21.02c.12-.6.43-2.3.5-3.02",
        "M14 13.12c0 2.38 0 6.38-1 8.88",
        "M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4",
    )
    val Flame by glyph("Flame",
        "M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4",
    )
    val Folder by glyph("Folder",
        "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
    )
    val FolderHeart by glyph("FolderHeart",
        "M14.62 18.8A2.25 2.25 0 1 1 18 15.836a2.25 2.25 0 1 1 3.38 2.966l-2.626 2.856a.998.998 0 0 1-1.507 0z",
        "M10.638 20H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H20a2 2 0 0 1 2 2v3.417",
    )
    val FolderOpen by glyph("FolderOpen",
        "m6 14 1.5-2.9A2 2 0 0 1 9.24 10H20a2 2 0 0 1 1.94 2.5l-1.54 6a2 2 0 0 1-1.95 1.5H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H18a2 2 0 0 1 2 2v2",
    )
    val FolderPlus by glyph("FolderPlus",
        "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
        "M9 13h6",
        "M12 10v6",
    )
    val Gauge by glyph("Gauge", "M3.34 19a10 10 0 1 1 17.32 0", "m12 14 4-4")
    val GripVertical by glyph("GripVertical",
        "M14 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M14 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M14 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M8 19a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M8 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "M8 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
    )
    val Hand by glyph("Hand",
        "M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15",
        "M10 10.5V6a2 2 0 0 0-2-2 2 2 0 0 0-2 2v8",
        "M14 10V4a2 2 0 0 0-2-2 2 2 0 0 0-2 2v2",
        "M18 11V6a2 2 0 0 0-2-2 2 2 0 0 0-2 2",
    )
    val Headphones by glyph("Headphones",
        "M3 14h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a9 9 0 0 1 18 0v7a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3",
    )
    val Heart by glyph("Heart",
        "M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5",
    )
    val HeartFilled by glyph("HeartFilled",
        "M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5",
        filled = true,
    )
    val History by glyph("History", "M12 7v5l4 2", "M3 3v5h5", "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8")
    val Images by glyph("Images",
        "M10 2h10a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z",
        "M4 8a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2",
        "m22 11-1.296-1.296a2.4 2.4 0 0 0-3.408 0L11 16",
        solid = "M12 7a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
    )
    val Info by glyph("Info", "M12 8h.01", "M12 16v-4", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z")
    val Languages by glyph("Languages",
        "M14 18h6",
        "m22 22-5-10-5 10",
        "M7 2h1",
        "M2 5h12",
        "m4 14 6-6 2-3",
        "m5 8 6 6",
    )
    val LayoutGrid by glyph("LayoutGrid",
        "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        "M15 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        "M15 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
        "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-5a1 1 0 0 1 1 -1Z",
    )
    val List by glyph("List", "M8 19h13", "M8 12h13", "M8 5h13", "M3 19h.01", "M3 12h.01", "M3 5h.01")
    val ListChecks by glyph("ListChecks", "m3 7 2 2 4-4", "m3 17 2 2 4-4", "M13 19h8", "M13 12h8", "M13 5h8")
    val ListEnd by glyph("ListEnd", "M21 5v12a2 2 0 0 1-2 2h-6", "m16 16-3 3 3 3", "M9 19H3", "M16 12H3", "M16 5H3")
    val ListPlus by glyph("ListPlus", "M21 12h-6", "M18 9v6", "M16 19H3", "M11 12H3", "M16 5H3")
    val ListStart by glyph("ListStart", "M21 19V7a2 2 0 0 0-2-2h-6", "m16 8-3-3 3-3", "M3 19h13", "M3 12h13", "M3 5h6")
    val ListVideo by glyph("ListVideo",
        "M15 12.003a1 1 0 0 1 1.517-.859l4.997 2.997a1 1 0 0 1 0 1.718l-4.997 2.997a1 1 0 0 1-1.517-.86z",
        "M10 19H3",
        "M10 12H3",
        "M21 5H3",
    )
    val LockKeyhole by glyph("LockKeyhole",
        "M7 10V7a5 5 0 0 1 10 0v3",
        "M5 10h14a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2Z",
        "M11 16a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
    )
    val LockKeyholeOpen by glyph("LockKeyholeOpen",
        "M7 10V7a5 5 0 0 1 9.33-2.5",
        "M5 10h14a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2Z",
        "M11 16a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
    )
    val Maximize by glyph("Maximize",
        "M16 21h3a2 2 0 0 0 2-2v-3",
        "M3 16v3a2 2 0 0 0 2 2h3",
        "M21 8V5a2 2 0 0 0-2-2h-3",
        "M8 3H5a2 2 0 0 0-2 2v3",
    )
    val MessageSquareWarning by glyph("MessageSquareWarning",
        "M12 7v4",
        "M12 15h.01",
        "M22 17a2 2 0 0 1-2 2H6.828a2 2 0 0 0-1.414.586l-2.202 2.202A.71.71 0 0 1 2 21.286V5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2z",
    )
    val Minimize by glyph("Minimize",
        "M16 21v-3a2 2 0 0 1 2-2h3",
        "M3 16h3a2 2 0 0 1 2 2v3",
        "M21 8h-3a2 2 0 0 1-2-2V3",
        "M8 3v3a2 2 0 0 1-2 2H3",
    )
    val Minus by glyph("Minus", "M5 12h14")
    val MoveHorizontal by glyph("MoveHorizontal", "m6 8-4 4 4 4", "M2 12h20", "m18 8 4 4-4 4")
    val Package by glyph("Package",
        "m7.5 4.27 9 5.15",
        "M3.29 7 12 12 20.71 7",
        "M12 22V12",
        "M11 21.73a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73z",
    )
    val PanelBottomOpen by glyph("PanelBottomOpen",
        "m9 10 3-3 3 3",
        "M3 15h18",
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z",
    )
    val Pause by glyph("Pause",
        "M6 3h3a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1Z",
        "M15 3h3a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1Z",
    )
    val PauseFilled by glyph("PauseFilled",
        "M6 3h3a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1Z",
        "M15 3h3a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1Z",
        filled = true,
    )
    val Pencil by glyph("Pencil",
        "m15 5 4 4",
        "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
    )
    val PictureInPicture2 by glyph("PictureInPicture2",
        "M14 13h6a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-6a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2Z",
        "M21 9V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v10c0 1.1.9 2 2 2h4",
    )
    val Play by glyph("Play", "M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z")
    val PlayFilled by glyph("PlayFilled",
        "M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z",
        filled = true,
    )
    val Plus by glyph("Plus", "M12 5v14", "M5 12h14")
    val RectangleHorizontal by glyph("RectangleHorizontal",
        "M4 5h16a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z",
    )
    val RefreshCw by glyph("RefreshCw",
        "M8 16H3v5",
        "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",
        "M21 3v5h-5",
        "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",
    )
    val RotateCcw by glyph("RotateCcw", "M3 3v5h5", "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8")
    val RotateCwSquare by glyph("RotateCwSquare",
        "M4 14v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2",
        "m9 8 3-3-3-3",
        "M12 5H6a2 2 0 0 0-2 2v3",
    )
    val Scan by glyph("Scan",
        "M7 21H5a2 2 0 0 1-2-2v-2",
        "M21 17v2a2 2 0 0 1-2 2h-2",
        "M17 3h2a2 2 0 0 1 2 2v2",
        "M3 7V5a2 2 0 0 1 2-2h2",
    )
    val Search by glyph("Search", "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z", "m21 21-4.34-4.34")
    val SearchX by glyph("SearchX",
        "m21 21-4.3-4.3",
        "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z",
        "m8.5 8.5 5 5",
        "m13.5 8.5-5 5",
    )
    val Server by glyph("Server",
        "M6 18L6.01 18",
        "M6 6L6.01 6",
        "M4 14h16a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2Z",
        "M4 2h16a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2Z",
    )
    val Settings by glyph("Settings",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z",
        "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
    )
    val Shuffle by glyph("Shuffle",
        "M22 18h-6.041a4 4 0 0 1-3.3-1.8l-.359-.45",
        "M2 6h1.972a4 4 0 0 1 3.6 2.2",
        "M2 18h1.973a4 4 0 0 0 3.3-1.7l5.454-8.6a4 4 0 0 1 3.3-1.7H22",
        "m18 2 4 4-4 4",
        "m18 14 4 4-4 4",
    )
    val SkipBackFilled by glyph("SkipBackFilled",
        "M3 20V4",
        "M17.971 4.285A2 2 0 0 1 21 6v12a2 2 0 0 1-3.029 1.715l-9.997-5.998a2 2 0 0 1-.003-3.432z",
        filled = true,
    )
    val SkipForwardFilled by glyph("SkipForwardFilled",
        "M6.029 4.285A2 2 0 0 0 3 6v12a2 2 0 0 0 3.029 1.715l9.997-5.998a2 2 0 0 0 .003-3.432z",
        "M21 4v16",
        filled = true,
    )
    val SlidersHorizontal by glyph("SlidersHorizontal",
        "M8 12H3",
        "M8 10v4",
        "M21 5h-7",
        "M21 19h-5",
        "M21 12h-9",
        "M16 17v4",
        "M14 3v4",
        "M12 19H3",
        "M10 5H3",
    )
    val Smartphone by glyph("Smartphone",
        "M12 18h.01",
        "M8 2h8a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-16a2 2 0 0 1 2 -2Z",
    )
    val Star by glyph("Star",
        "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z",
    )
    val StarFilled by glyph("StarFilled",
        "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z",
        filled = true,
    )
    val StarHalf by glyph("StarHalf",
        "M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z",
        mirror = true,
        solid = "M12 18.338a2.1 2.1 0 0 0-.987.244L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16l2.309-4.679A.53.53 0 0 1 12 2",
    )
    val Tag by glyph("Tag",
        "M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z",
        solid = "M7 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0Z",
    )
    val ThumbsDown by glyph("ThumbsDown",
        "M17 14V2",
        "M9 18.12 10 14H4.17a2 2 0 0 1-1.92-2.56l2.33-8A2 2 0 0 1 6.5 2H20a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.76a2 2 0 0 0-1.79 1.11L12 22a3.13 3.13 0 0 1-3-3.88",
    )
    val ThumbsDownFilled by glyph("ThumbsDownFilled",
        "M17 14V2",
        "M9 18.12 10 14H4.17a2 2 0 0 1-1.92-2.56l2.33-8A2 2 0 0 1 6.5 2H20a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.76a2 2 0 0 0-1.79 1.11L12 22a3.13 3.13 0 0 1-3-3.88",
        filled = true,
    )
    val Timer by glyph("Timer", "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z", "M12 14L15 11", "M10 2L14 2")
    val Trash2 by glyph("Trash2",
        "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
        "M3 6h18",
        "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6",
        "M14 11v6",
        "M10 11v6",
    )
    val Volume2 by glyph("Volume2",
        "M19.364 18.364a9 9 0 0 0 0-12.728",
        "M16 9a5 5 0 0 1 0 6",
        "M11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z",
    )
    val VolumeX by glyph("VolumeX",
        "m16.5 9.5 5 5",
        "m16.5 14.5 5-5",
        "M11 4.702a.7.7 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.7.7 0 0 0 11 19.298z",
    )
    val X by glyph("X", "m6 6 12 12", "M18 6 6 18")
    val ZoomIn by glyph("ZoomIn",
        "M8 11L14 11",
        "M11 8L11 14",
        "M21 21L16.65 16.65",
        "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z",
    )
    val ZoomOut by glyph("ZoomOut", "M8 11L14 11", "M21 21L16.65 16.65", "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z")
}
