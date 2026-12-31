package com.droidosgram.app.ui.chats

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.droidosgram.app.core.AssetKind
import com.droidosgram.app.core.RichText
import com.droidosgram.app.core.SpanType
import com.droidosgram.app.core.TdAsset
import com.droidosgram.app.core.TextSpan
import com.droidosgram.app.ui.components.AppleEmoji
import com.droidosgram.app.ui.components.AppleEmojiImage
import com.droidosgram.app.ui.components.EmojiText
import com.droidosgram.app.ui.theme.DroidTheme
import dev.mediacache.alphavideo.AlphaVideoView
import java.io.File
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * TDLib delivers animated stickers and custom emoji as gzip-compressed Lottie JSON (`.tgs`).
 * We decompress off the main thread and hand the JSON to Lottie.
 */
@Composable
fun rememberTgsComposition(path: String?): LottieComposition? {
    val json by produceState<String?>(initialValue = null, key1 = path) {
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (!file.exists()) return@runCatching null
                    val bytes = file.inputStream().use { raw ->
                        GZIPInputStream(raw).use { it.readBytes() }
                    }
                    bytes.toString(Charsets.UTF_8)
                }.getOrNull()
            }
        }
    }
    val current = json
    if (current.isNullOrBlank()) return null
    val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(current))
    return composition
}

private const val RICH_TAG = "DroidOSGram"

/**
 * Renders a TDLib-backed sticker / custom emoji asset: Lottie for `.tgs`, Coil for `.webp`
 * thumbnails or static stickers, alpha-aware video for `.webm` WebM/VP9 stickers and animated
 * custom emoji, and the original emoji character as a graceful fallback.
 */
@Composable
fun TdAssetView(
    asset: TdAsset?,
    modifier: Modifier = Modifier,
    fallbackText: String = asset?.emoji.orEmpty(),
    contentScale: ContentScale = ContentScale.Fit,
    fallbackFontSize: TextUnit = 22.sp,
    showFallback: Boolean = true,
) {
    val colors = DroidTheme.colors
    val path = asset?.path
    when {
        asset != null && asset.kind == AssetKind.Lottie && !path.isNullOrBlank() -> {
            val composition = rememberTgsComposition(path)
            if (composition != null) {
                LottieAnimation(
                    composition = composition,
                    iterations = LottieConstants.IterateForever,
                    modifier = modifier,
                    contentScale = contentScale,
                )
            } else if (showFallback) {
                FallbackEmoji(fallbackText, fallbackFontSize, modifier, colors.textPrimary)
            }
        }
        asset != null && asset.kind == AssetKind.Video && !path.isNullOrBlank() -> {
            AlphaVideoEmoji(path, fallbackText, fallbackFontSize, modifier, colors.textPrimary, showFallback)
        }
        asset != null && asset.kind == AssetKind.Image && !path.isNullOrBlank() -> {
            val file = remember(path) { File(path) }
            if (file.exists()) {
                AsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = contentScale,
                    modifier = modifier,
                )
            } else if (showFallback) {
                FallbackEmoji(fallbackText, fallbackFontSize, modifier, colors.textPrimary)
            }
        }
        else -> if (showFallback) FallbackEmoji(fallbackText, fallbackFontSize, modifier, colors.textPrimary)
    }
}

/**
 * Plays a local VP9/WebM sticker with its alpha channel intact. The fallback emoji is shown
 * only until the player reports the clip as loaded (and replaces the player on decode errors);
 * once playing, the animated custom emoji fully replaces the original text emoji.
 */
@Composable
private fun AlphaVideoEmoji(
    path: String,
    fallbackText: String,
    fallbackFontSize: TextUnit,
    modifier: Modifier,
    fallbackColor: Color,
    showFallback: Boolean,
) {
    var failed by remember(path) { mutableStateOf(false) }
    var loaded by remember(path) { mutableStateOf(false) }
    if (failed) {
        if (showFallback) FallbackEmoji(fallbackText, fallbackFontSize, modifier, fallbackColor)
        return
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewHolder = remember(path) { arrayOfNulls<AlphaVideoView>(1) }
    DisposableEffect(lifecycleOwner, path) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewHolder[0]?.setPaused(false)
                Lifecycle.Event.ON_PAUSE -> viewHolder[0]?.setPaused(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // The Unicode emoji is only a loading/error fallback for regular stickers. Custom
        // emoji pass showFallback = false so the real emoji is never drawn; once the WebM is
        // playing the fallback is removed even for stickers, so it cannot show through the
        // transparent areas of the artwork.
        if (showFallback && !loaded) {
            FallbackEmoji(fallbackText, fallbackFontSize, Modifier.fillMaxSize(), fallbackColor)
        }
        key(path) {
            AndroidView(
                factory = { context ->
                    AlphaVideoView(context).apply {
                        setAutoPlay(true)
                        setLoop(true)
                        setStorage(AlphaVideoView.STORAGE_NONE)
                        setCallback(object : AlphaVideoView.PlayerCallback {
                            override fun onLoad(totalFrames: Int, width: Int, height: Int, decoder: String?) {
                                loaded = true
                                Log.d(RICH_TAG, "alpha video loaded decoder=${decoder ?: "unknown"}")
                            }
                            override fun onError(error: String?, code: String?) {
                                Log.w(RICH_TAG, "alpha video decode failed code=${code ?: "unknown"}")
                                failed = true
                            }
                            override fun onEnd() = Unit
                            override fun onPreloadComplete(frames: Int, timeMs: Double) = Unit
                        })
                        viewHolder[0] = this
                        setPaused(!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
                        setSource(path)
                    }
                },
                onRelease = { view ->
                    if (viewHolder[0] === view) viewHolder[0] = null
                    view.setCallback(null)
                    view.release()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun FallbackEmoji(text: String, fontSize: TextUnit, modifier: Modifier, color: Color) {
    if (text.isBlank()) return
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        EmojiText(text = text, fontSize = fontSize, color = color, maxLines = 1)
    }
}

class RichTextRender(
    val annotated: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent>,
)

/**
 * Builds the [AnnotatedString] for a [RichText]: TDLib text entities become span styles /
 * clickable links, `textEntityTypeCustomEmoji` entities become inline content slots backed
 * by [TdAssetView], and Unicode emoji become inline slots backed by Apple emoji artwork.
 */
@Composable
fun rememberRichText(
    rich: RichText,
    linkColor: Color,
    emojiSize: TextUnit = 22.sp,
): RichTextRender {
    val colors = DroidTheme.colors
    val context = LocalContext.current
    return remember(rich, linkColor, colors.isDark, emojiSize, context) {
        buildRich(context, rich, linkColor, colors.textSecondary, emojiSize) { emojiId, fallback ->
            val asset = rich.emoji[emojiId]
            TdAssetView(
                asset = asset,
                modifier = Modifier.fillMaxSize(),
                fallbackText = fallback.ifBlank { asset?.emoji.orEmpty() },
                fallbackFontSize = emojiSize,
                showFallback = false,
            )
        }
    }
}

@Composable
fun RichTextView(
    rich: RichText,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    linkColor: Color = DroidTheme.colors.accent,
    emojiSize: TextUnit = 22.sp,
) {
    val render = rememberRichText(rich, linkColor, emojiSize)
    Text(
        text = render.annotated,
        style = style.copy(color = color),
        modifier = modifier,
        inlineContent = render.inlineContent,
    )
}

private data class RichReplacement(
    val start: Int,
    val end: Int,
    val custom: Boolean,
    val emojiId: Long,
    val appleKey: String?,
    val fallback: String,
)

private fun buildRich(
    context: Context,
    rich: RichText,
    linkColor: Color,
    secondaryColor: Color,
    emojiSize: TextUnit,
    customEmojiContent: @Composable (emojiId: Long, fallback: String) -> Unit,
): RichTextRender {
    val text = rich.text
    val inline = HashMap<String, InlineTextContent>()
    if (text.isEmpty()) return RichTextRender(AnnotatedString(""), emptyMap())

    val customSpans = rich.spans
        .filter { it.type == SpanType.CustomEmoji && it.end > it.start && it.start >= 0 && it.end <= text.length }
        .sortedBy { it.start }
        .fold(mutableListOf<TextSpan>()) { acc, span ->
            if (acc.isEmpty() || span.start >= acc.last().end) acc.add(span)
            acc
        }
    val styleSpans = rich.spans.filter { it.type != SpanType.CustomEmoji && it.end > it.start }

    val replacements = ArrayList<RichReplacement>()
    for (span in customSpans) {
        replacements.add(
            RichReplacement(
                start = span.start,
                end = span.end,
                custom = true,
                emojiId = span.emojiId,
                appleKey = null,
                fallback = text.substring(span.start, span.end),
            ),
        )
    }
    for (cluster in AppleEmoji.clusters(context, text)) {
        val overlapsCustom = customSpans.any { cluster.start < it.end && cluster.end > it.start }
        if (!overlapsCustom) {
            replacements.add(
                RichReplacement(
                    start = cluster.start,
                    end = cluster.end,
                    custom = false,
                    emojiId = 0L,
                    appleKey = cluster.key,
                    fallback = text.substring(cluster.start, cluster.end),
                ),
            )
        }
    }
    replacements.sortBy { it.start }
    val ordered = ArrayList<RichReplacement>(replacements.size)
    var lastEnd = -1
    for (replacement in replacements) {
        if (replacement.start >= lastEnd) {
            ordered.add(replacement)
            lastEnd = replacement.end
        }
    }

    val mapping = IntArray(text.length + 1)
    var inlineIndex = 0
    val annotated = buildAnnotatedString {
        fun appendPlain(from: Int, to: Int) {
            if (to <= from) return
            val outStart = length
            append(text.substring(from, to))
            for (k in from until to) mapping[k] = outStart + (k - from)
            mapping[to] = outStart + (to - from)
        }

        var cursor = 0
        for (replacement in ordered) {
            if (replacement.start < cursor) continue
            appendPlain(cursor, replacement.start)
            val outStart = length
            val id = (if (replacement.custom) "ce_" else "ae_") +
                "${replacement.start}_${replacement.end}_${inlineIndex++}"
            appendInlineContent(id, alternateText = replacement.fallback)
            mapping[replacement.start] = outStart
            for (k in replacement.start + 1..replacement.end) mapping[k] = outStart + 1
            inline[id] = InlineTextContent(
                placeholder = Placeholder(
                    width = emojiSize,
                    height = emojiSize,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
            ) {
                if (replacement.custom) {
                    customEmojiContent(replacement.emojiId, replacement.fallback)
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppleEmojiImage(
                            key = replacement.appleKey.orEmpty(),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            cursor = replacement.end
        }
        appendPlain(cursor, text.length)
        mapping[text.length] = length

        for (span in styleSpans) {
            val s = span.start.coerceIn(0, text.length)
            val e = span.end.coerceIn(0, text.length)
            if (e <= s) continue
            val localStart = mapping[s]
            val localEnd = mapping[e]
            if (localEnd <= localStart) continue
            val url = span.url
            if (span.type == SpanType.Link && !url.isNullOrBlank()) {
                withLink(
                    LinkAnnotation.Url(
                        url = url,
                        styles = TextLinkStyles(
                            style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        ),
                    ),
                ) {
                    addStyle(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium), localStart, localEnd)
                }
            } else {
                addStyle(spanStyleFor(span, linkColor, secondaryColor), localStart, localEnd)
            }
        }
    }
    return RichTextRender(annotated, inline)
}

private fun spanStyleFor(span: TextSpan, linkColor: Color, secondaryColor: Color): SpanStyle = when (span.type) {
    SpanType.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
    SpanType.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
    SpanType.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
    SpanType.Strike -> SpanStyle(textDecoration = TextDecoration.LineThrough)
    SpanType.Spoiler -> SpanStyle(background = secondaryColor.copy(alpha = 0.75f), color = Color.Transparent)
    SpanType.Code -> SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp)
    SpanType.Pre -> SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp)
    SpanType.Quote -> SpanStyle(color = secondaryColor)
    SpanType.Link -> SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
    SpanType.Mention -> SpanStyle(color = linkColor, fontWeight = FontWeight.Medium)
    SpanType.CustomEmoji -> SpanStyle()
}
