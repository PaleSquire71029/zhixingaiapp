package us.zhixing.ai.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {
    @Test
    fun parsesHeadingsAndParagraphs() {
        val blocks = parseMarkdown("# Main title\n\nA normal paragraph.")
        assertEquals(2, blocks.size)
        assertTrue(blocks[0] is MdBlock.Heading)
        assertEquals(1, (blocks[0] as MdBlock.Heading).level)
        assertEquals("A normal paragraph.", (blocks[1] as MdBlock.Paragraph).text)
    }

    @Test
    fun keepsAnUnclosedCodeFenceAsAStreamingBlock() {
        val block = parseMarkdown("~~~kotlin\nprintln(1 + 1)").single() as MdBlock.CodeBlock
        assertEquals("kotlin", block.language)
        assertFalse(block.closed)
        assertTrue(block.code.contains("println"))
    }

    @Test
    fun parsesTablesAndPreservesCellValues() {
        val table = parseMarkdown("| Name | Value |\n| --- | ---: |\n| A | 12 |")
            .single() as MdBlock.Table
        assertEquals(listOf("Name", "Value"), table.header)
        assertEquals("12", table.rows.single()[1])
        assertEquals(MdAlign.END, table.alignments[1])
    }
}
