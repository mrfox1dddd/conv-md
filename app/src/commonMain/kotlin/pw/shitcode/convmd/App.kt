package pw.shitcode.convmd

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.*
import kotlin.time.TimeSource

@Composable
fun App() {
    val sys = isSystemInDarkTheme()
    var dark by remember { mutableStateOf(sys) }
    var ru by remember { mutableStateOf(prefersRussian()) }
    var q by remember { mutableStateOf(90f) }
    var uid by remember { mutableStateOf(0) }
    val files = remember { mutableStateListOf<Item>() }
    val codec = remember { imageCodec() }
    val scope = rememberCoroutineScope()
    val s = if (ru) RU else EN
    val ffmpegOk by produceState(true) { value = ffmpegAvailable() }

    fun patch(id: Int, f: (Item) -> Item) { val ix = files.indexOfFirst { it.id == id }; if (ix >= 0) files[ix] = f(files[ix]) }

    fun reset(i: Item, t: String) = patch(i.id) {
        if (it.state == St.Busy) it
        else { discard(it.out); it.copy(target = t, state = St.Idle, out = null, err = null) }
    }

    fun add() = scope.launch {
        pickFiles().forEach { p ->
            val c = catOf(p.name); val opts = FMT[c].orEmpty()
            val own = p.name.substringAfterLast('.', "").uppercase().replace("JPEG", "JPG")
            val t = opts.firstOrNull { it.uppercase() != own } ?: opts.firstOrNull().orEmpty()
            val thumb = if (c == Cat.Image) withContext(Dispatchers.IO) {
                runCatching { codec.thumb(p.file.readBytes()) }.getOrNull()
            } else null
            files += Item(++uid, p.name, p.file, p.size, c, t, thumb = thumb)
        }
    }

    suspend fun convert(i: Item) {
        patch(i.id) { it.copy(state = St.Busy, err = null) }
        val started = TimeSource.Monotonic.markNow()

        suspend fun settle() = delay(600 - started.elapsedNow().inWholeMilliseconds)
        try {
            val out = withContext(Dispatchers.Default) {
                when (i.cat) {
                    Cat.Image -> Out.Mem(codec.convert(i.src.readBytes(), i.target, q.toInt()))
                    Cat.Doc -> convertDoc(i.name, i.target, i.src.readBytes().decodeToString())?.let { Out.Mem(it.encodeToByteArray()) }
                    Cat.Audio, Cat.Video -> transcode(i.src, i.target)
                    else -> null
                }
            }
            settle()
            if (out == null) patch(i.id) { it.copy(state = St.Fail, err = s.unsup) }
            else patch(i.id) { it.copy(state = St.Done, out = out, outName = i.name.substringBeforeLast('.') + "." + i.target.lowercase()) }
        } catch (e: Throwable) {
            val hint = ffmpegInstallHint()
            val message = when {
                e is NoFfmpeg && hint.isNotBlank() -> "${s.noFfmpeg} · $hint"
                e is NoFfmpeg -> s.noFfmpeg
                else -> e.message ?: "error"
            }
            patch(i.id) { it.copy(state = St.Fail, err = message) }
        }
    }

    fun downloadAll() = scope.launch {
        val d = files.filter { it.out != null }
        if (d.size == 1) saveFile(d[0].outName, listOf(d[0].outName to d[0].out!!))
        else if (d.size > 1) {
            val seen = mutableMapOf<String, Int>()
            val list = d.map { i ->
                val n = seen[i.outName] ?: 0; seen[i.outName] = n + 1
                val name = if (n == 0) i.outName else i.outName.substringBeforeLast('.') + " ($n)." + i.outName.substringAfterLast('.')
                Pair(name, i.out!!)
            }
            saveFile("conv-md.zip", list)
        }
    }

    MaterialTheme(colorScheme = animated(if (dark) DarkCs else LightCs), typography = appTypography()) {
        val cs = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().background(cs.surface).windowInsetsPadding(WindowInsets.safeDrawing), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 680.dp).fillMaxSize().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    Logo(); Spacer(Modifier.width(10.dp)); Wordmark()
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { ru = !ru }) {
                        AnimatedContent(ru, transitionSpec = { (scaleIn(bouncy()) + fadeIn()) togetherWith (scaleOut() + fadeOut()) }) { Flag(it) }
                    }
                    val spin by animateFloatAsState(if (dark) 360f else 0f, bouncy())
                    IconButton(onClick = { dark = !dark }) {
                        Icon(if (dark) LightModeIcon else DarkModeIcon, null, Modifier.graphicsLayer { rotationZ = spin }, tint = cs.onSurfaceVariant)
                    }
                }

                var last by remember { mutableStateOf(emptyList<Item>()) }
                val current = files.toList()
                SideEffect { if (current.isNotEmpty()) last = current }
                val shown = current.ifEmpty { last }

                val needsFfmpeg = shown.any { it.cat == Cat.Audio || it.cat == Cat.Video }
                AnimatedVisibility(
                    !ffmpegOk && needsFfmpeg,
                    enter = expandVertically(bouncy()) + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(16.dp))
                            .background(cs.errorContainer).padding(12.dp),
                    ) {
                        Text(s.noFfmpeg, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onErrorContainer)
                        Text(ffmpegInstallHint(), fontSize = 12.sp, color = cs.onErrorContainer)
                    }
                }

                AnimatedContent(
                    files.isEmpty(), Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = { (fadeIn(tween(240)) + scaleIn(bouncy(), initialScale = 0.92f)) togetherWith fadeOut(tween(180)) },
                ) { empty ->
                    if (empty) {
                        Box(Modifier.fillMaxSize().padding(bottom = 16.dp), Alignment.Center) {
                            Column(
                                Modifier.appear().fillMaxWidth().heightIn(min = 320.dp, max = 460.dp)
                                    .clip(RoundedCornerShape(28.dp)).background(cs.surfaceContainer)
                                    .dashed(cs.outline, 28.dp).clickable { add() }.padding(24.dp),
                                Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
                            ) {
                                val corner by rememberInfiniteTransition().animateFloat(
                                    35f, 50f, infiniteRepeatable(tween(3500), RepeatMode.Reverse),
                                )
                                Box(Modifier.size(80.dp).clip(RoundedCornerShape(corner.toInt())).background(cs.primaryContainer), Alignment.Center) {
                                    Icon(Icons.Default.Add, null, Modifier.size(36.dp), tint = cs.onPrimaryContainer)
                                }
                                Text(s.dropT, fontSize = 24.sp, textAlign = TextAlign.Center, color = cs.onSurface)
                                Text(s.dropS, fontSize = 14.sp, textAlign = TextAlign.Center, color = cs.onSurfaceVariant)
                                Text(s.priv, fontSize = 12.sp, textAlign = TextAlign.Center, color = cs.onSurfaceVariant)
                            }
                        }
                    } else Column(Modifier.fillMaxSize()) {
                        val showQ = shown.any { it.cat == Cat.Image && it.target in listOf("JPG", "WebP") }
                        val cats = shown.map { it.cat }.filter { it in FMT }.distinct()
                        val showAll = shown.size > 1 && cats.isNotEmpty()
                        AnimatedVisibility(showAll || showQ, enter = expandVertically(bouncy()) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(cs.surfaceContainer).padding(16.dp).animateContentSize(bouncy())) {
                                AnimatedVisibility(showAll) {
                                    Box(Modifier.padding(bottom = if (showQ) 12.dp else 0.dp)) {
                                        AllMenu(s, cats) { c, f -> files.filter { it.cat == c }.forEach { reset(it, f) } }
                                    }
                                }
                                AnimatedVisibility(showQ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(s.quality, fontSize = 12.sp, color = cs.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Slider(q, { q = it }, Modifier.weight(1f), valueRange = 40f..100f)
                                            Text(q.toInt().toString(), Modifier.widthIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(cs.primaryContainer).padding(horizontal = 8.dp, vertical = 6.dp), textAlign = TextAlign.Center, color = cs.onPrimaryContainer)
                                        }
                                    }
                                }
                            }
                        }
                        val done = shown.count { it.out != null }; val busy = shown.any { it.state == St.Busy }
                        Text(s.files(shown.size) + if (done > 0) " · $done ${s.ready}" else "", Modifier.padding(12.dp, 12.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant)
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(shown, key = { it.id }) { i ->
                                FileRow(i, s, Modifier.animateItem(fadeInSpec = null).appear(), { reset(i, it) }) { discard(i.out); files.removeAll { it.id == i.id } }
                            }
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), Alignment.Center) {
                            Surface(Modifier.appear(), shape = CircleShape, color = cs.surfaceContainerHigh, shadowElevation = 6.dp) {
                                Row(Modifier.padding(6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                                    val addSrc = remember { MutableInteractionSource() }
                                    val goSrc = remember { MutableInteractionSource() }
                                    val dlSrc = remember { MutableInteractionSource() }
                                    DockItem(!busy) {
                                        TextButton({ add() }, Modifier.height(48.dp).pressScale(addSrc), interactionSource = addSrc) {
                                            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(s.add)
                                        }
                                    }
                                    DockItem(!busy && shown.any { it.opts.isNotEmpty() && it.state == St.Idle }) {
                                        Button(
                                            {
                                                if (files.none { it.state == St.Busy }) scope.launch {
                                                    files.filter { it.opts.isNotEmpty() && it.state == St.Idle }.map { it.id }.forEach { id ->
                                                        files.firstOrNull { it.id == id && it.state == St.Idle }?.let { convert(it) }
                                                    }
                                                }
                                            },
                                            Modifier.height(48.dp).pressScale(goSrc), interactionSource = goSrc,
                                        ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null); Spacer(Modifier.width(8.dp)); Text(s.go) }
                                    }
                                    DockItem(done > 0) {
                                        FilledTonalButton({ downloadAll() }, Modifier.height(48.dp).pressScale(dlSrc), interactionSource = dlSrc) { Text(s.dlall) }
                                    }
                                    DockItem(!busy && shown.size > 1) { IconButton({ files.forEach { discard(it.out) }; files.clear() }) { Icon(Icons.Default.Delete, null) } }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DockItem(visible: Boolean, content: @Composable () -> Unit) =
    AnimatedVisibility(
        visible,
        enter = expandHorizontally(bouncy(), clip = false) + scaleIn(bouncy()) + fadeIn(),
        exit = shrinkHorizontally(clip = false) + scaleOut() + fadeOut(),
    ) { content() }

@Composable
private fun FileRow(i: Item, s: S, modifier: Modifier, onTarget: (String) -> Unit, onRemove: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val sz = size(i.size, s.units)
    val meta = when {
        i.opts.isEmpty() -> "$sz · ${s.unsup}"
        i.state == St.Idle -> "$sz · ${s.to} ${i.target}"
        i.state == St.Busy -> "$sz · ${s.busy}"
        i.state == St.Done -> "$sz → ${size(i.out!!.size, s.units)}"
        else -> "$sz · ${s.fail}: ${i.err}"
    }
    val (shake, pop) = stateEffects(i.state)
    Row(
        modifier.then(shake).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.surfaceContainer).padding(14.dp, 12.dp, 8.dp, 12.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Box(pop) { Chip(i) }
        Column(Modifier.weight(1f)) {
            Text(i.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSurface)
            val metaColor by animateColorAsState(
                when (i.state) { St.Done -> cs.tertiary; St.Fail -> cs.error; else -> cs.onSurfaceVariant },
            )
            AnimatedContent(meta, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }) {
                Text(it, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = metaColor)
            }
            if (i.state == St.Busy) WavyProgress(Modifier.padding(top = 8.dp))
        }
        if (i.opts.isNotEmpty() && i.state != St.Busy) FormatChip(i.target, i.opts, onTarget)
        if (i.state != St.Busy) IconButton(onRemove) { Icon(Icons.Default.Close, null) }
    }
}

@Composable
private fun Chip(i: Item) {
    val bg = when (i.cat) {
        Cat.Image -> Color(0xFF4285F4); Cat.Doc -> Color(0xFFEA4335); Cat.Audio -> Color(0xFFFBBC04)
        Cat.Video -> Color(0xFF34A853); Cat.Other -> MaterialTheme.colorScheme.outlineVariant
    }
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).then(if (i.thumb == null) Modifier.background(bg) else Modifier),
        Alignment.Center,
    ) {
        if (i.thumb != null) Image(i.thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(i.name.substringAfterLast('.', "?").take(4).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F1F1F))
    }
}

@Composable
private fun FormatChip(value: String, opts: List<String>, onPick: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme; var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainerHigh)
                .clickable { open = true }.padding(start = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val turn by animateFloatAsState(if (open) 180f else 0f, bouncy())

            AnimatedContent(
                value,
                transitionSpec = {
                    (slideInVertically(bouncy()) { it } + fadeIn()) togetherWith
                            (slideOutVertically { -it } + fadeOut()) using SizeTransform(clip = false)
                },
            ) { Text(it, fontWeight = FontWeight.Medium, color = cs.onSurface) }
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.graphicsLayer { rotationZ = turn }, tint = cs.onSurfaceVariant)
        }
        DropdownMenu(open, { open = false }) { opts.forEach { o -> DropdownMenuItem({ Text(o) }, { open = false; onPick(o) }) } }
    }
}

@Composable
private fun AllMenu(s: S, cats: List<Cat>, onPick: (Cat, String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
            Text(s.all, Modifier.weight(1f)); Icon(Icons.Default.KeyboardArrowDown, null)
        }
        DropdownMenu(open, { open = false }) {
            cats.forEach { c ->
                Text(s.g[c].orEmpty(), Modifier.padding(16.dp, 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FMT[c].orEmpty().forEach { f -> DropdownMenuItem({ Text(f) }, { open = false; onPick(c, f) }) }
            }
        }
    }
}

@Composable
private fun Logo() = Canvas(Modifier.size(40.dp)) {
    val k = size.width / 512f; val c = Offset(346 * k, 256 * k)
    drawRoundRect(Color(0xFF4285F4), Offset(60 * k, 138 * k), Size(236 * k, 236 * k), CornerRadius(70 * k))
    drawCircle(Color(0xFFFBBC04), 122 * k, c)
    clipPath(Path().apply { addRoundRect(RoundRect(60 * k, 138 * k, 296 * k, 374 * k, 70 * k, 70 * k)) }) { drawCircle(Color(0xFFEA4335), 122 * k, c) }
}

private fun Modifier.dashed(color: Color, r: Dp) = drawBehind {
    val w = 2.dp.toPx()
    drawRoundRect(color, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(r.toPx() - w / 2),
        Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))))
}
