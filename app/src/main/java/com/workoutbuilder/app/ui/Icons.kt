package com.workoutbuilder.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Small line icons drawn from the same paths as the mockup (no icon library needed). */
object AppIcons {
    val ChevronDown = stroke("ChevronDown", "M6 9l6 6 6-6")
    val ChevronUp = stroke("ChevronUp", "M6 15l6-6 6 6")
    val ChevronLeft = stroke("ChevronLeft", "M15 6l-6 6 6 6")
    val Plus = stroke("Plus", "M12 5v14M5 12h14")
    val Close = stroke("Close", "M6 6l12 12M18 6L6 18")
    val Check = stroke("Check", "M5 12.5l4.5 4.5L19 7.5", width = 3f)
    val Pencil = stroke("Pencil", "M4 20l1-4L16 5l3 3L8 19z")
    val Build = stroke(
        "Build",
        "M5.5 4h4A1.5 1.5 0 0 1 11 5.5v4A1.5 1.5 0 0 1 9.5 11h-4A1.5 1.5 0 0 1 4 9.5v-4A1.5 1.5 0 0 1 5.5 4z",
        "M14.5 4h4A1.5 1.5 0 0 1 20 5.5v4A1.5 1.5 0 0 1 18.5 11h-4A1.5 1.5 0 0 1 13 9.5v-4A1.5 1.5 0 0 1 14.5 4z",
        "M5.5 13h4A1.5 1.5 0 0 1 11 14.5v4A1.5 1.5 0 0 1 9.5 20h-4A1.5 1.5 0 0 1 4 18.5v-4A1.5 1.5 0 0 1 5.5 13z",
        "M16.5 13.5v6M13.5 16.5h6",
    )
    val Workouts = stroke("Workouts", "M9 6h11M9 12h11M9 18h11M4.5 6h0.01M4.5 12h0.01M4.5 18h0.01", width = 2.2f)
    val Stats = stroke("Stats", "M4 20h16M7 16v-5M12 16V6M17 16v-8")
    val Minus = stroke("Minus", "M6 12h12", width = 3f)
    val Settings = stroke(
        "Settings",
        "M4 7h9M17 7h3M4 17h3M11 17h9",
        "M15 5a2 2 0 1 1 0 4a2 2 0 1 1 0-4z",
        "M9 15a2 2 0 1 1 0 4a2 2 0 1 1 0-4z",
    )

    private fun stroke(name: String, vararg paths: String, width: Float = 2f): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        paths.forEach { d ->
            builder.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }
}

/** Six-dot "drag indicator" used on reorderable rows. */
@Composable
fun DragDots(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val u = size.width / 24f
        val r = 1.7f * u
        for (x in listOf(9f, 15f)) for (y in listOf(6f, 12f, 18f)) {
            drawCircle(color, radius = r, center = Offset(x * u, y * u))
        }
    }
}
