package app.marginalia.ui.kit

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.marginalia.R

/** The colours of a manuscript: parchment, iron-gall ink, cinnabar rubrics, lapis, gold leaf, verdigris. */
object Ink {
    val paper = Color(0xFFEFE3C8)
    val paperDeep = Color(0xFFE4D3B0)
    val paperEdge = Color(0xFFC9B48A)
    val ink = Color(0xFF2E2117)
    val inkSoft = Color(0xFF6B5541)
    val inkFaint = Color(0xFF9C8668)
    val cinnabar = Color(0xFFA8331F)
    val lapis = Color(0xFF233F78)
    val gold = Color(0xFFC29A3E)
    val goldLight = Color(0xFFE2C77A)
    val verdigris = Color(0xFF4C7A62)
    val night = Color(0xFF1C1712)
}

object Type {
    val display = FontFamily(Font(R.font.ruslan_display))
    val serif = FontFamily(
        Font(R.font.old_standard_regular),
        Font(R.font.old_standard_italic, style = FontStyle.Italic),
        Font(R.font.old_standard_bold, FontWeight.Bold),
    )

    val title = TextStyle(fontFamily = display, fontSize = 30.sp, lineHeight = 34.sp, color = Ink.cinnabar)
    val head = TextStyle(fontFamily = display, fontSize = 20.sp, lineHeight = 24.sp, color = Ink.ink)
    val rubric = TextStyle(fontFamily = serif, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.2.sp, color = Ink.cinnabar)
    val body = TextStyle(fontFamily = serif, fontSize = 18.sp, lineHeight = 26.sp, color = Ink.ink)
    val small = TextStyle(fontFamily = serif, fontSize = 15.sp, lineHeight = 21.sp, color = Ink.inkSoft)
    val italic = TextStyle(fontFamily = serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 23.sp, color = Ink.inkSoft)
    val big = TextStyle(fontFamily = display, fontSize = 46.sp, lineHeight = 50.sp, color = Ink.ink)
}

@Composable
fun MarginaliaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink.cinnabar, onPrimary = Ink.paper, secondary = Ink.lapis, background = Ink.paper, surface = Ink.paper,
            onBackground = Ink.ink, onSurface = Ink.ink, surfaceVariant = Ink.paperDeep, outline = Ink.paperEdge,
        ),
        content = content,
    )
}
