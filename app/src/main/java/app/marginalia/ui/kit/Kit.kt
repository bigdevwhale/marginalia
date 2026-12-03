package app.marginalia.ui.kit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Screens are drawn still for renders and screenshots. */
object Still { @Volatile var on = false }

/** Pictures from res/drawable-nodpi by name, decoded once. */
object Art {
    private val cache = HashMap<String, ImageBitmap?>()

    @SuppressLint("DiscouragedApi")
    @Synchronized fun get(ctx: Context, name: String): ImageBitmap? = cache.getOrPut(name) {
        val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
        if (id == 0) null else BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false })?.asImageBitmap()
    }
}

@Composable
fun Pic(name: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Fit, alpha: Float = 1f, filter: ColorFilter? = null, align: Alignment = Alignment.Center) {
    val ctx = LocalContext.current
    val img = remember(name) { Art.get(ctx, name) } ?: return
    Image(img, null, modifier, contentScale = scale, alpha = alpha, colorFilter = filter, alignment = align)
}

/** A drollery not found yet: its shape in faded ink. */
val Faded: ColorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    0f, 0f, 0f, 0f, 120f,
    0f, 0f, 0f, 0f, 98f,
    0f, 0f, 0f, 0f, 70f,
    0f, 0f, 0f, 0.22f, 0f,
)))

/** The page behind every screen: the manuscript leaf, stretched to fill. */
@Composable
fun PageBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Ink.paper)) {
        Pic("bg_page", Modifier.fillMaxSize(), ContentScale.FillBounds, alpha = 0.9f)
        content()
    }
}

/** Small red capitals over a section, as rubrics in a manuscript. */
@Composable
fun Rubric(text: String, modifier: Modifier = Modifier, color: Color = Ink.cinnabar) {
    Text(text.uppercase(), modifier, style = Type.rubric.copy(color = color))
}

/** A thin double rule in cinnabar and lapis. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(5.dp)) {
        drawLine(Ink.cinnabar, Offset(0f, 1f), Offset(size.width, 1f), 1.6f)
        drawLine(Ink.lapis, Offset(0f, 4f), Offset(size.width, 4f), 1f)
    }
}

/** A miniature in its painted frame. */
@Composable
fun Miniature(name: String, modifier: Modifier = Modifier) {
    Box(modifier.border(BorderStroke(1.dp, Ink.paperEdge), RoundedCornerShape(3.dp)).padding(2.dp)) {
        Pic(name, Modifier.fillMaxWidth(), ContentScale.FillWidth)
    }
}

/**
 * A paragraph opening with a red illuminated initial on a gold square, as the first letter of a chapter.
 */
@Composable
fun Initialled(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.body) {
    if (text.isEmpty()) return
    val first = text.trimStart('«', '"', '“').first()
    val lead = text.substring(0, text.indexOf(first))
    val rest = text.substring(text.indexOf(first) + 1)
    Row(modifier.fillMaxWidth()) {
        Box(
            Modifier.padding(top = 4.dp, end = 10.dp).size(52.dp).background(Ink.goldLight, RoundedCornerShape(2.dp))
                .border(1.dp, Ink.gold, RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(first.toString(), style = Type.title.copy(fontSize = 34.sp, lineHeight = 36.sp, color = Ink.cinnabar))
        }
        Text(lead + rest, style = style, modifier = Modifier.weight(1f))
    }
}

/** A text button drawn as a ribbon of colour with a fine edge – the app's one kind of button. */
@Composable
fun Ribbon(text: String, modifier: Modifier = Modifier, color: Color = Ink.cinnabar, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (enabled) color else Ink.paperEdge)
            .border(1.dp, Ink.ink.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.body.copy(fontSize = 16.sp, color = Ink.paper, textAlign = TextAlign.Center))
    }
}

/** A quiet link in the ink colour, underlined by a short red stroke. */
@Composable
fun Link(text: String, modifier: Modifier = Modifier, color: Color = Ink.lapis, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.Start) {
        Text(text, style = Type.small.copy(color = color))
        Box(Modifier.padding(top = 1.dp).width(28.dp).height(1.dp).background(Ink.cinnabar))
    }
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

/** A row of label – value as in a ledger, with dotted leaders between. */
@Composable
fun Ledger(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = Type.small)
        Canvas(Modifier.weight(1f).height(10.dp)) {
            var x = 0f
            while (x < size.width) { drawCircle(Ink.inkFaint, 1f, Offset(x, size.height - 2f)); x += 6f }
        }
        Text(value, style = Type.body.copy(fontSize = 16.sp))
    }
}

fun Modifier.noRipple(onClick: () -> Unit): Modifier = this.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)

/** A panel of deeper parchment with a fine edge: the one container used on every screen. */
@Composable
fun Leaf(modifier: Modifier = Modifier, edge: Color = Ink.paperEdge, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Ink.paperDeep.copy(alpha = 0.55f))
            .border(1.dp, edge, RoundedCornerShape(4.dp)).padding(16.dp),
    ) { content() }
}

/** A line of ink filling up to [k]; [mark] puts a small gold stroke (the double lesson). */
@Composable
fun InkBar(k: Float, modifier: Modifier = Modifier, color: Color = Ink.cinnabar, mark: Float = -1f) {
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val y = size.height / 2
        drawLine(Ink.paperEdge, Offset(0f, y), Offset(size.width, y), 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val x = size.width * k.coerceIn(0f, 1f)
        if (x > 0f) drawLine(color, Offset(0f, y), Offset(x, y), 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        if (mark in 0f..1f) drawLine(Ink.gold, Offset(size.width * mark, 0f), Offset(size.width * mark, size.height), 2.5f)
    }
}

enum class Glyph { MAP, GEAR, BACK, SHARE, CLOSE }

/** A round button with a small pen-drawn sign: map, settings, back, share, close. */
@Composable
fun GlyphButton(glyph: Glyph, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .border(1.dp, Ink.paperEdge, androidx.compose.foundation.shape.CircleShape)
            .background(Ink.paper.copy(alpha = 0.6f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val c = Ink.ink
            val s = size.width
            val w = 1.8.dp.toPx()
            val round = androidx.compose.ui.graphics.StrokeCap.Round
            when (glyph) {
                Glyph.MAP -> {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, s * 0.15f); lineTo(s * 0.33f, 0f); lineTo(s * 0.66f, s * 0.15f); lineTo(s, 0f)
                        lineTo(s, s * 0.85f); lineTo(s * 0.66f, s); lineTo(s * 0.33f, s * 0.85f); lineTo(0f, s); close()
                    }
                    drawPath(p, c, style = androidx.compose.ui.graphics.drawscope.Stroke(w, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    drawLine(c, Offset(s * 0.33f, 0f), Offset(s * 0.33f, s * 0.85f), w)
                    drawLine(c, Offset(s * 0.66f, s * 0.15f), Offset(s * 0.66f, s), w)
                }
                Glyph.GEAR -> {
                    drawCircle(c, s * 0.2f, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                    for (i in 0 until 8) {
                        val a = Math.PI * i / 4
                        val cx = s / 2; val cy = s / 2
                        drawLine(c, Offset(cx + (s * 0.3f * Math.cos(a)).toFloat(), cy + (s * 0.3f * Math.sin(a)).toFloat()),
                            Offset(cx + (s * 0.48f * Math.cos(a)).toFloat(), cy + (s * 0.48f * Math.sin(a)).toFloat()), w * 1.6f, cap = round)
                    }
                    drawCircle(c, s * 0.32f, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                }
                Glyph.BACK -> {
                    drawLine(c, Offset(s * 0.1f, s / 2), Offset(s * 0.9f, s / 2), w, cap = round)
                    drawLine(c, Offset(s * 0.1f, s / 2), Offset(s * 0.45f, s * 0.15f), w, cap = round)
                    drawLine(c, Offset(s * 0.1f, s / 2), Offset(s * 0.45f, s * 0.85f), w, cap = round)
                }
                Glyph.SHARE -> {
                    drawLine(c, Offset(s / 2, s * 0.05f), Offset(s / 2, s * 0.65f), w, cap = round)
                    drawLine(c, Offset(s / 2, s * 0.05f), Offset(s * 0.25f, s * 0.3f), w, cap = round)
                    drawLine(c, Offset(s / 2, s * 0.05f), Offset(s * 0.75f, s * 0.3f), w, cap = round)
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(s * 0.2f, s * 0.45f); lineTo(s * 0.05f, s * 0.45f); lineTo(s * 0.05f, s * 0.95f)
                        lineTo(s * 0.95f, s * 0.95f); lineTo(s * 0.95f, s * 0.45f); lineTo(s * 0.8f, s * 0.45f)
                    }
                    drawPath(p, c, style = androidx.compose.ui.graphics.drawscope.Stroke(w, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
                Glyph.CLOSE -> {
                    drawLine(c, Offset(s * 0.15f, s * 0.15f), Offset(s * 0.85f, s * 0.85f), w, cap = round)
                    drawLine(c, Offset(s * 0.85f, s * 0.15f), Offset(s * 0.15f, s * 0.85f), w, cap = round)
                }
            }
        }
    }
}

/** The top of an overlay screen: a back button, a rubric, and something on the right. */
@Composable
fun TopBar(rubric: String, onBack: () -> Unit, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        GlyphButton(Glyph.BACK, onClick = onBack)
        Rubric(rubric, Modifier.padding(start = 12.dp).weight(1f))
        end()
    }
}

/** A small count with its picture and a word under it, for a row of three. */
@Composable
fun Stat(pic: String?, value: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier.clip(RoundedCornerShape(4.dp)).background(Ink.paperDeep.copy(alpha = 0.55f))
            .border(1.dp, Ink.paperEdge, RoundedCornerShape(4.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (pic != null) Pic(pic, Modifier.size(40.dp))
        Text(value, style = Type.head.copy(fontSize = 22.sp, textAlign = TextAlign.Center))
        Text(label, style = Type.small.copy(fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center))
    }
}
