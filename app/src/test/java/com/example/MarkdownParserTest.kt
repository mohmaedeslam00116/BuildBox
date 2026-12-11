package com.example

import com.example.ui.components.MarkdownBlock
import com.example.ui.components.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parse_extractsHeadingsCodeBlocksTablesTasksAndQuotes() {
        val sample = """
            # BuildBox Android
            > Native mobile CI controller

            - [x] Setup `SIGNING_KEY_BASE64`
            - [ ] Run release build

            | Feature | Status |
            | --- | --- |
            | Markdown | Ready |

            ```kotlin
            fun greet() = println("hello")
            ```
        """.trimIndent()

        val blocks = MarkdownParser.parse(sample)

        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)
        assertEquals("BuildBox Android", (blocks[0] as MarkdownBlock.Heading).text)

        assertTrue(blocks[1] is MarkdownBlock.Blockquote)
        assertTrue(blocks[2] is MarkdownBlock.TaskItem)
        assertTrue((blocks[2] as MarkdownBlock.TaskItem).checked)
        assertTrue(blocks[3] is MarkdownBlock.TaskItem)
        assertTrue(!(blocks[3] as MarkdownBlock.TaskItem).checked)

        val table = blocks[4] as MarkdownBlock.Table
        assertEquals(listOf("Feature", "Status"), table.headers)
        assertEquals(listOf(listOf("Markdown", "Ready")), table.rows)

        val code = blocks[5] as MarkdownBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertEquals("fun greet() = println(\"hello\")", code.code)
    }
}
