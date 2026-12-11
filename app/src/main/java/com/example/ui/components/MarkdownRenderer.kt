package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BuildBoxTheme
import com.example.ui.theme.CodeTypography
import com.example.ui.theme.SemanticSuccess

sealed class MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock()
    data class Blockquote(val lines: List<String>) : MarkdownBlock()
    data class BulletItem(val text: String, val indentLevel: Int = 0) : MarkdownBlock()
    data class OrderedItem(val number: String, val text: String, val indentLevel: Int = 0) : MarkdownBlock()
    data class TaskItem(val checked: Boolean, val text: String, val indentLevel: Int = 0) : MarkdownBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock()
    data class ImageBlock(val alt: String, val imageUrl: String, val linkUrl: String? = null) : MarkdownBlock()
    data object Divider : MarkdownBlock()
}

object MarkdownParser {
    private val headingRegex = Regex("""^(#{1,6})\s+(.+?)\s*#*\s*$""")
    private val fenceStartRegex = Regex("""^(`{3,}|~{3,})(.*)$""")
    private val hrRegex = Regex("""^\s*([-*_])(?:\s*\1){2,}\s*$""")
    private val taskRegex = Regex("""^(\s*)[-*+]\s+\[([ xX])]\s+(.+)$""")
    private val bulletRegex = Regex("""^(\s*)[-*+]\s+(.+)$""")
    private val orderedRegex = Regex("""^(\s*)(\d+[.)])\s+(.+)$""")
    private val linkedImageRegex = Regex("""^\s*\[!\[([^]]*)]\(([^)\s]+)(?:\s+"[^"]*")?\)]\(([^)\s]+)\)\s*$""")
    private val imageRegex = Regex("""^\s*!\[([^]]*)]\(([^)\s]+)(?:\s+"[^"]*")?\)\s*$""")
    private val htmlImgRegex = Regex("""<img\s+[^>]*src=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val htmlAltRegex = Regex("""alt=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val tableSepRegex = Regex("""^\s*\|?(?:\s*:?-+:?\s*\|)+\s*:?-+:?\s*\|?\s*$""")

    fun parse(rawMarkdown: String): List<MarkdownBlock> {
        val lines = rawMarkdown.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0
        val paragraphBuffer = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraphBuffer.isNotEmpty()) {
                val joined = cleanInlineHtml(paragraphBuffer.joinToString(" ").trim())
                if (joined.isNotBlank()) {
                    blocks += MarkdownBlock.Paragraph(joined)
                }
                paragraphBuffer.clear()
            }
        }

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            // Blank line
            if (trimmed.isEmpty()) {
                flushParagraph()
                i++
                continue
            }

            // Fenced code block
            val fenceMatch = fenceStartRegex.matchEntire(trimmed)
            if (fenceMatch != null) {
                flushParagraph()
                val fenceChar = fenceMatch.groupValues[1].first()
                val fenceLen = fenceMatch.groupValues[1].length
                val lang = fenceMatch.groupValues[2].trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size) {
                    val cur = lines[i].trim()
                    if (cur.length >= fenceLen && cur.all { it == fenceChar }) {
                        i++
                        break
                    }
                    codeLines += lines[i]
                    i++
                }
                blocks += MarkdownBlock.CodeBlock(language = lang, code = codeLines.joinToString("\n"))
                continue
            }

            // HTML comment skip
            if (trimmed.startsWith("<!--")) {
                flushParagraph()
                if (!trimmed.contains("-->")) {
                    i++
                    while (i < lines.size && !lines[i].contains("-->")) i++
                }
                i++
                continue
            }

            // Standalone HTML <img> tag
            val htmlImgMatch = htmlImgRegex.find(trimmed)
            if (htmlImgMatch != null && trimmed.startsWith("<")) {
                flushParagraph()
                val src = htmlImgMatch.groupValues[1]
                val alt = htmlAltRegex.find(trimmed)?.groupValues?.get(1).orEmpty()
                blocks += MarkdownBlock.ImageBlock(alt = alt, imageUrl = src)
                i++
                continue
            }

            // Linked image [![alt](img)](link)
            val linkedImg = linkedImageRegex.matchEntire(trimmed)
            if (linkedImg != null) {
                flushParagraph()
                blocks += MarkdownBlock.ImageBlock(
                    alt = linkedImg.groupValues[1],
                    imageUrl = linkedImg.groupValues[2],
                    linkUrl = linkedImg.groupValues[3]
                )
                i++
                continue
            }

            // Standalone image ![alt](img)
            val imgMatch = imageRegex.matchEntire(trimmed)
            if (imgMatch != null) {
                flushParagraph()
                blocks += MarkdownBlock.ImageBlock(
                    alt = imgMatch.groupValues[1],
                    imageUrl = imgMatch.groupValues[2]
                )
                i++
                continue
            }

            // Heading
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                flushParagraph()
                blocks += MarkdownBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = cleanInlineHtml(headingMatch.groupValues[2])
                )
                i++
                continue
            }

            // Horizontal rule
            if (hrRegex.matches(trimmed)) {
                flushParagraph()
                blocks += MarkdownBlock.Divider
                i++
                continue
            }

            // Markdown table (header + separator + rows)
            if (trimmed.contains("|") && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
                flushParagraph()
                val headers = splitTableRow(trimmed)
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val rowLine = lines[i].trim()
                    if (rowLine.isEmpty() || !rowLine.contains("|")) break
                    rows += splitTableRow(rowLine)
                    i++
                }
                if (headers.isNotEmpty()) {
                    blocks += MarkdownBlock.Table(headers = headers, rows = rows)
                }
                continue
            }

            // Blockquote
            if (trimmed.startsWith(">")) {
                flushParagraph()
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    val q = lines[i].trim().removePrefix(">").trim()
                    if (q.isNotEmpty()) quoteLines += cleanInlineHtml(q)
                    i++
                }
                if (quoteLines.isNotEmpty()) {
                    blocks += MarkdownBlock.Blockquote(quoteLines)
                }
                continue
            }

            // Task list item
            val taskMatch = taskRegex.matchEntire(line)
            if (taskMatch != null) {
                flushParagraph()
                val indent = taskMatch.groupValues[1].length / 2
                val checked = taskMatch.groupValues[2].equals("x", ignoreCase = true)
                blocks += MarkdownBlock.TaskItem(checked = checked, text = cleanInlineHtml(taskMatch.groupValues[3]), indentLevel = indent)
                i++
                continue
            }

            // Bullet list item
            val bulletMatch = bulletRegex.matchEntire(line)
            if (bulletMatch != null) {
                flushParagraph()
                val indent = bulletMatch.groupValues[1].length / 2
                blocks += MarkdownBlock.BulletItem(text = cleanInlineHtml(bulletMatch.groupValues[2]), indentLevel = indent)
                i++
                continue
            }

            // Ordered list item
            val orderedMatch = orderedRegex.matchEntire(line)
            if (orderedMatch != null) {
                flushParagraph()
                val indent = orderedMatch.groupValues[1].length / 2
                blocks += MarkdownBlock.OrderedItem(
                    number = orderedMatch.groupValues[2],
                    text = cleanInlineHtml(orderedMatch.groupValues[3]),
                    indentLevel = indent
                )
                i++
                continue
            }

            // Pure HTML wrapper line without text (e.g. <div align="center">, </p>)
            val stripped = cleanInlineHtml(trimmed)
            if (stripped.isBlank()) {
                flushParagraph()
                i++
                continue
            }

            paragraphBuffer += stripped
            i++
        }

        flushParagraph()
        return blocks
    }

    private fun splitTableRow(line: String): List<String> {
        val core = line.trim().removePrefix("|").removeSuffix("|")
        return core.split("|").map { cleanInlineHtml(it.trim()) }
    }

    internal fun cleanInlineHtml(text: String): String {
        return text
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</?(?:div|p|span|center|details|summary|kbd|sup|sub|strong|b|em|i|h[1-6]|a)(?:\s+[^>]*)?>""", RegexOption.IGNORE_CASE), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }
}

@Composable
fun GitHubMarkdownView(
    markdown: String,
    rawBaseUrl: String = "",
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { MarkdownParser.parse(markdown) }
    val extended = BuildBoxTheme.extended
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        SelectionContainer {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                blocks.forEach { block ->
                    when (block) {
                        is MarkdownBlock.Heading -> {
                            val style = when (block.level) {
                                1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                3 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                else -> MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.padding(top = if (block.level <= 2) 6.dp else 2.dp)) {
                                MarkdownInlineText(
                                    text = block.text,
                                    style = style,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    linkColor = linkColor,
                                    inlineCodeBg = codeBg
                                )
                                if (block.level <= 2) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }

                        is MarkdownBlock.Paragraph -> {
                            MarkdownInlineText(
                                text = block.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                linkColor = linkColor,
                                inlineCodeBg = codeBg
                            )
                        }

                        is MarkdownBlock.CodeBlock -> {
                            MarkdownCodeBlockView(
                                language = block.language,
                                code = block.code
                            )
                        }

                        is MarkdownBlock.Blockquote -> {
                            Surface(
                                shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
                                color = BrandIndigo.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(BrandIndigo)
                                    )
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        block.lines.forEach { line ->
                                            MarkdownInlineText(
                                                text = line,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                linkColor = linkColor,
                                                inlineCodeBg = codeBg
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is MarkdownBlock.BulletItem -> {
                            val indentDp = (block.indentLevel.coerceIn(0, 4) * 14).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = indentDp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                MarkdownInlineText(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                    linkColor = linkColor,
                                    inlineCodeBg = codeBg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is MarkdownBlock.OrderedItem -> {
                            val indentDp = (block.indentLevel.coerceIn(0, 4) * 14).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = indentDp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = block.number,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                MarkdownInlineText(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                    linkColor = linkColor,
                                    inlineCodeBg = codeBg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is MarkdownBlock.TaskItem -> {
                            val indentDp = (block.indentLevel.coerceIn(0, 4) * 14).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = indentDp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (block.checked) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                MarkdownInlineText(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                    linkColor = linkColor,
                                    inlineCodeBg = codeBg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is MarkdownBlock.Table -> {
                            MarkdownTableView(
                                headers = block.headers,
                                rows = block.rows,
                                linkColor = linkColor,
                                inlineCodeBg = codeBg
                            )
                        }

                        is MarkdownBlock.ImageBlock -> {
                            MarkdownImageView(
                                block = block,
                                rawBaseUrl = rawBaseUrl
                            )
                        }

                        MarkdownBlock.Divider -> {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownCodeBlockView(language: String, code: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = BuildBoxTheme.extended.surfaceLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "code" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ الكود",
                        tint = if (copied) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = code,
                    style = CodeTypography.CodeSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MarkdownTableView(
    headers: List<String>,
    rows: List<List<String>>,
    linkColor: Color,
    inlineCodeBg: Color
) {
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = BuildBoxTheme.extended.surfaceLow,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            // Header row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(vertical = 8.dp, horizontal = 6.dp)
            ) {
                headers.forEach { header ->
                    Box(
                        modifier = Modifier
                            .width(135.dp)
                            .padding(horizontal = 6.dp)
                    ) {
                        MarkdownInlineText(
                            text = header,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            linkColor = linkColor,
                            inlineCodeBg = inlineCodeBg
                        )
                    }
                }
            }
            HorizontalDivider(color = borderColor)
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .background(
                            if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .padding(vertical = 7.dp, horizontal = 6.dp)
                ) {
                    for (c in headers.indices) {
                        val cell = row.getOrElse(c) { "" }
                        Box(
                            modifier = Modifier
                                .width(135.dp)
                                .padding(horizontal = 6.dp)
                        ) {
                            MarkdownInlineText(
                                text = cell,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                linkColor = linkColor,
                                inlineCodeBg = inlineCodeBg
                            )
                        }
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun MarkdownImageView(
    block: MarkdownBlock.ImageBlock,
    rawBaseUrl: String
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val resolvedUrl = remember(block.imageUrl, rawBaseUrl) {
        val raw = block.imageUrl.trim()
        when {
            raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> raw
            rawBaseUrl.isNotBlank() -> rawBaseUrl.trimEnd('/') + "/" + raw.trimStart('/', '.')
            else -> raw
        }
    }

    val modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .let { m ->
            if (!block.linkUrl.isNullOrBlank()) {
                m.clickable { runCatching { uriHandler.openUri(block.linkUrl) } }
            } else m
        }

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(resolvedUrl)
            .crossfade(true)
            .build(),
        contentDescription = block.alt.ifBlank { "صورة README" },
        contentScale = ContentScale.Fit,
        modifier = modifier.heightIn(max = 240.dp),
        error = {
            if (block.alt.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = block.alt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    )
}

@Composable
fun MarkdownInlineText(
    text: String,
    style: TextStyle,
    color: Color,
    linkColor: Color,
    inlineCodeBg: Color,
    modifier: Modifier = Modifier
) {
    val annotated = remember(text, linkColor, inlineCodeBg) {
        buildInlineMarkdownAnnotatedString(text, linkColor, inlineCodeBg)
    }
    Text(
        text = annotated,
        style = style.copy(color = color),
        modifier = modifier
    )
}

internal fun buildInlineMarkdownAnnotatedString(
    input: String,
    linkColor: Color,
    inlineCodeBg: Color
): AnnotatedString {
    val tokenRegex = Regex(
        """(`[^`]+`)|(\[([^\]]+)]\(([^)\s]+)\))|(\*\*\*[^*]+\*\*\*)|(\*\*[^*]+\*\*)|(__[^_]+__)|(~~[^~]+~~)|(\*[^*\n]+\*)|(_[^_\n]+_)"""
    )
    return buildAnnotatedString {
        var cursor = 0
        for (match in tokenRegex.findAll(input)) {
            if (match.range.first > cursor) {
                append(input.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("`") && token.endsWith("`") && token.length >= 2 -> {
                    val code = token.substring(1, token.length - 1)
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = inlineCodeBg,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    append(" $code ")
                    pop()
                }
                match.groups[2] != null -> {
                    val label = match.groupValues[3]
                    val url = match.groupValues[4]
                    pushLink(
                        LinkAnnotation.Url(
                            url = url,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        )
                    )
                    append(label)
                    pop()
                }
                token.startsWith("***") && token.endsWith("***") && token.length > 6 -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                    append(token.substring(3, token.length - 3))
                    pop()
                }
                (token.startsWith("**") && token.endsWith("**") && token.length > 4) ||
                    (token.startsWith("__") && token.endsWith("__") && token.length > 4) -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(token.substring(2, token.length - 2))
                    pop()
                }
                token.startsWith("~~") && token.endsWith("~~") && token.length > 4 -> {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    append(token.substring(2, token.length - 2))
                    pop()
                }
                (token.startsWith("*") && token.endsWith("*") && token.length > 2) ||
                    (token.startsWith("_") && token.endsWith("_") && token.length > 2) -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(token.substring(1, token.length - 1))
                    pop()
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < input.length) {
            append(input.substring(cursor))
        }
    }
}
