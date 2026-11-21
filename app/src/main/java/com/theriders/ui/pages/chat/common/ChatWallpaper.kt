package com.theriders.ui.pages.chat.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ObsidianBlack

/**
 * The playful doodle wallpaper behind a conversation: a hand-placed tile of riding doodles (bikes, pins, routes,
 * mountains, a speedometer, a compass, stars) repeated across the screen at very low contrast, so it never competes
 * with the messages. Purely decorative: hidden from accessibility, drawn once per size in a single Canvas.
 */
@Composable
fun ChatWallpaper(modifier: Modifier = Modifier, ink: Color = Color.White.copy(alpha = 0.08f)) {
    val icons = listOf(
        painterResource(R.drawable.ic_bike),
        painterResource(R.drawable.ic_map_pin),
        painterResource(R.drawable.ic_route),
        painterResource(R.drawable.ic_gauge),
        painterResource(R.drawable.ic_explore),
        painterResource(R.drawable.ic_camera),
        painterResource(R.drawable.ic_clock),
        painterResource(R.drawable.ic_maps),
    )
    Canvas(modifier.clearAndSetSemantics { }) {
        val tile = 168.dp.toPx()
        val filter = ColorFilter.tint(ink)
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        clipRect {
            var row = 0
            var y = -tile / 2
            while (y < size.height + tile) {
                // Every other row is shifted half a tile, so the repeat isn't a visible grid.
                var x = if (row % 2 == 0) -tile / 2 else 0f
                while (x < size.width + tile) {
                    translate(x, y) { drawTile(tile, icons, filter, ink, stroke) }
                    x += tile
                }
                y += tile
                row++
            }
        }
    }
}

/** One tile: icon doodles plus a few drawn ones, each at its own spot, size and tilt (unit = fraction of the tile). */
private fun DrawScope.drawTile(
    tile: Float,
    icons: List<Painter>,
    filter: ColorFilter,
    ink: Color,
    stroke: Stroke
) {
    data class Spot(val icon: Int, val x: Float, val y: Float, val size: Float, val angle: Float)

    val spots = listOf(
        Spot(0, 0.08f, 0.06f, 0.20f, -12f),
        Spot(1, 0.62f, 0.04f, 0.13f, 10f),
        Spot(2, 0.36f, 0.34f, 0.16f, 6f),
        Spot(3, 0.76f, 0.42f, 0.15f, -18f),
        Spot(4, 0.06f, 0.56f, 0.14f, 20f),
        Spot(5, 0.44f, 0.74f, 0.13f, -8f),
        Spot(6, 0.80f, 0.80f, 0.11f, 14f),
        Spot(7, 0.14f, 0.86f, 0.12f, -4f),
    )
    for (spot in spots) {
        val s = spot.size * tile
        val left = spot.x * tile
        val top = spot.y * tile
        rotate(spot.angle, pivot = Offset(left + s / 2, top + s / 2)) {
            translate(left, top) {
                with(icons[spot.icon % icons.size]) { draw(Size(s, s), colorFilter = filter) }
            }
        }
    }
    // Mountains.
    val m = Path().apply {
        moveTo(0.40f * tile, 0.22f * tile)
        lineTo(0.48f * tile, 0.12f * tile)
        lineTo(0.53f * tile, 0.18f * tile)
        lineTo(0.58f * tile, 0.10f * tile)
        lineTo(0.68f * tile, 0.22f * tile)
    }
    drawPath(m, ink, style = stroke)
    // A winding road.
    val road = Path().apply {
        moveTo(0.26f * tile, 0.58f * tile)
        cubicTo(0.34f * tile, 0.50f * tile, 0.40f * tile, 0.66f * tile, 0.50f * tile, 0.56f * tile)
        cubicTo(0.56f * tile, 0.50f * tile, 0.62f * tile, 0.62f * tile, 0.68f * tile, 0.58f * tile)
    }
    drawPath(road, ink, style = stroke)
    // Little stars and dots.
    star(Offset(0.30f * tile, 0.08f * tile), 0.025f * tile, ink, stroke)
    star(Offset(0.92f * tile, 0.24f * tile), 0.02f * tile, ink, stroke)
    star(Offset(0.66f * tile, 0.68f * tile), 0.022f * tile, ink, stroke)
    drawCircle(ink, radius = 0.012f * tile, center = Offset(0.24f * tile, 0.38f * tile))
    drawCircle(ink, radius = 0.010f * tile, center = Offset(0.94f * tile, 0.62f * tile))
    drawCircle(ink, radius = 0.012f * tile, center = Offset(0.34f * tile, 0.96f * tile))
}

/** A four-point sparkle. */
private fun DrawScope.star(center: Offset, r: Float, ink: Color, stroke: Stroke) {
    drawLine(
        ink,
        Offset(center.x - r, center.y),
        Offset(center.x + r, center.y),
        stroke.width,
        StrokeCap.Round
    )
    drawLine(
        ink,
        Offset(center.x, center.y - r),
        Offset(center.x, center.y + r),
        stroke.width,
        StrokeCap.Round
    )
}

@Preview(widthDp = 390, heightDp = 600)
@Composable
private fun ChatWallpaperPreview() {
    TheRidersTheme {
        Box(Modifier
            .fillMaxSize()
            .background(ObsidianBlack)) {
            ChatWallpaper(Modifier.fillMaxSize(), ink = Color.White.copy(alpha = 0.08f))
        }
    }
}
