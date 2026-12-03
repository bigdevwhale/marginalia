package app.marginalia.share

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.marginalia.data.Store
import app.marginalia.domain.Progress
import app.marginalia.domain.World
import app.marginalia.domain.tr
import app.marginalia.ui.Ui
import app.marginalia.ui.kit.Gap
import app.marginalia.ui.kit.Ink
import app.marginalia.ui.kit.Ribbon
import app.marginalia.ui.kit.noRipple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The postcard as it will be sent, shown first; sharing is a deliberate second tap. */
@Composable
fun PostcardSheet(store: Store, w: World, p: Progress, kind: Card.Kind) {
    val ctx = LocalContext.current
    val today = store.today()
    val bmp by produceState<Bitmap?>(null, kind, w) {
        value = withContext(Dispatchers.Default) { runCatching { Card.draw(ctx, w, p, kind, today) }.getOrNull() }
    }
    Box(Modifier.fillMaxSize().background(Color(0xE61A120C)).noRipple { Ui.postcard = null }) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.weight(1f, fill = false).aspectRatio(1080f / 1350f).background(Ink.paper)
                    .border(1.dp, Ink.paperEdge).noRipple { },
            ) {
                bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
            }
            Gap(18.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Ribbon(tr("Закрыть", "Close"), Modifier.weight(1f), color = Ink.lapis) { Ui.postcard = null }
                Ribbon(tr("Поделиться", "Share"), Modifier.weight(1f), enabled = bmp != null) {
                    bmp?.let { Card.share(ctx, it, Card.caption(w, p, kind, today)) }
                }
            }
        }
    }
}
