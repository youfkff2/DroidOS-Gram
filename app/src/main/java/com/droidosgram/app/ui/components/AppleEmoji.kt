package com.droidosgram.app.ui.components

import android.content.Context
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.icu.text.BreakIterator
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

/**
 * Sized Apple-style emoji artwork sourced from `emoji-datasource-apple` (see the bundled MIT
 * notice). Emoji are looked up by canonical Unicode sequence and rendered from a 64 px sprite
 * sheet using per-glyph region decoding, so only the emoji actually on screen are kept in memory.
 */
object AppleEmoji {
    private const val CELL = 66
    private const val GLYPH = 64

    private val positions = AtomicReference<Map<String, Int>?>(null)
    private val bitmaps = object : LruCache<String, ImageBitmap>(512) {}
    private val decoderLock = Any()
    private var decoder: BitmapRegionDecoder? = null
    private var decoderFailed = false

    private fun positions(context: Context): Map<String, Int> {
        positions.get()?.let { return it }
        synchronized(this) {
            positions.get()?.let { return it }
            val map = HashMap<String, Int>(4096)
            runCatching {
                context.applicationContext.assets.open("apple_emoji/emoji_map.txt")
                    .bufferedReader()
                    .useLines { lines ->
                        lines.forEach { line ->
                            val ySep = line.lastIndexOf(' ')
                            if (ySep <= 0) return@forEach
                            val xSep = line.lastIndexOf(' ', ySep - 1)
                            if (xSep <= 0) return@forEach
                            val x = line.substring(xSep + 1, ySep).toIntOrNull() ?: return@forEach
                            val y = line.substring(ySep + 1).toIntOrNull() ?: return@forEach
                            map[line.substring(0, xSep)] = (x shl 8) or y
                        }
                    }
            }
            positions.set(map)
            return map
        }
    }

    private fun decoder(context: Context): BitmapRegionDecoder? {
        decoder?.let { return it }
        if (decoderFailed) return null
        synchronized(decoderLock) {
            decoder?.let { return it }
            if (decoderFailed) return null
            val created = runCatching {
                context.applicationContext.assets.open("apple_emoji/sheet64.png").use { input ->
                    BitmapRegionDecoder.newInstance(input, false)
                }
            }.getOrNull()
            if (created == null) decoderFailed = true else decoder = created
            return created
        }
    }

    /** Returns the emoji bitmap for a canonical key such as `1F602` or `1F44D-1F3FD`. */
    fun bitmap(context: Context, key: String): ImageBitmap? {
        bitmaps.get(key)?.let { return it }
        val pos = positions(context)[key] ?: return null
        val x = pos ushr 8
        val y = pos and 0xFF
        val source = decoder(context) ?: return null
        val decoded = synchronized(decoderLock) {
            runCatching {
                source.decodeRegion(
                    Rect(x * CELL + 1, y * CELL + 1, x * CELL + 1 + GLYPH, y * CELL + 1 + GLYPH),
                    null,
                )
            }.getOrNull()
        } ?: return null
        val image = decoded.asImageBitmap()
        bitmaps.put(key, image)
        return image
    }

    data class Cluster(val start: Int, val end: Int, val key: String)

    /** Finds the emoji grapheme clusters present in [text], in display order. */
    fun clusters(context: Context, text: String): List<Cluster> {
        if (text.isEmpty()) return emptyList()
        val map = positions(context)
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(text)
        val result = ArrayList<Cluster>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val key = canonicalKey(text, start, end)
            if (key != null && key in map) result.add(Cluster(start, end, key))
            start = end
            end = iterator.next()
        }
        return result
    }

    /** Canonicalizes a cluster by dropping VS16 and joining code points with hyphens. */
    fun canonicalKey(text: String, start: Int, end: Int): String? {
        val builder = StringBuilder()
        var i = start
        while (i < end) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            if (cp == 0xFE0F) continue
            if (builder.isNotEmpty()) builder.append('-')
            val hex = Integer.toHexString(cp).uppercase(Locale.US)
            if (hex.length < 4) repeat(4 - hex.length) { builder.append('0') }
            builder.append(hex)
        }
        return builder.toString().ifEmpty { null }
    }
}

/** Renders a single Apple emoji glyph; falls back to the system emoji if the artwork is missing. */
@Composable
fun AppleEmojiImage(
    key: String,
    modifier: Modifier = Modifier,
    fallback: String = "",
    fallbackFontSize: TextUnit = 16.sp,
    fallbackColor: Color = Color.Unspecified,
) {
    val context = LocalContext.current
    val bitmap = remember(key, context) { AppleEmoji.bitmap(context, key) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    } else if (fallback.isNotEmpty()) {
        Box(modifier = modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(text = fallback, fontSize = fallbackFontSize, color = fallbackColor, maxLines = 1)
        }
    }
}

data class EmojiAnnotatedText(
    val annotated: AnnotatedString,
    val inlineContent: Map<String, InlineTextContent>,
)

/**
 * Builds an [AnnotatedString] replacing every emoji grapheme cluster with an Apple emoji inline
 * image. Non-emoji text stays selectable and is rendered with the supplied typography.
 */
@Composable
fun rememberAppleEmojiText(
    text: String,
    placeholderSize: TextUnit? = null,
): EmojiAnnotatedText {
    val context = LocalContext.current
    return remember(text, placeholderSize, context) {
        val clusters = AppleEmoji.clusters(context, text)
        if (clusters.isEmpty()) {
            EmojiAnnotatedText(AnnotatedString(text), emptyMap())
        } else {
            val inline = HashMap<String, InlineTextContent>(clusters.size)
            val annotated = buildAnnotatedString {
                var cursor = 0
                var index = 0
                for (cluster in clusters) {
                    if (cluster.start < cursor) continue
                    if (cluster.start > cursor) append(text.substring(cursor, cluster.start))
                    val id = "apple_${index++}"
                    appendInlineContent(id, alternateText = text.substring(cluster.start, cluster.end))
                    inline[id] = InlineTextContent(
                        placeholder = Placeholder(
                            width = placeholderSize ?: 1.22.em,
                            height = placeholderSize ?: 1.22.em,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                        ),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppleEmojiImage(key = cluster.key, modifier = Modifier.fillMaxSize())
                        }
                    }
                    cursor = cluster.end
                }
                if (cursor < text.length) append(text.substring(cursor))
            }
            EmojiAnnotatedText(annotated, inline)
        }
    }
}

/** Drop-in replacement for Material [Text] that draws emoji with Apple-style artwork. */
@Composable
fun EmojiText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val rendered = rememberAppleEmojiText(text)
    if (rendered.inlineContent.isEmpty()) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
        )
    } else {
        Text(
            text = rendered.annotated,
            modifier = modifier,
            color = color,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            inlineContent = rendered.inlineContent,
        )
    }
}

@Composable
fun EmojiText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    EmojiText(
        text = text,
        modifier = modifier,
        color = color,
        style = LocalTextStyle.current.copy(fontSize = fontSize),
        maxLines = maxLines,
        overflow = overflow,
    )
}
