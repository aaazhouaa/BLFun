package app.islet.client.core.domain

import app.islet.client.core.model.video.DanmakuItem
import org.junit.Assert.*
import org.junit.Test

class DanmakuFilterPolicyTest {
    private val options = DanmakuFilterOptions(false, false, false, false, false, false, false, emptySet())
    private fun item(text: String, mode: Int = 1, time: Long = 0, color: Int = 0xFFFFFF) = DanmakuItem(time, mode, color, 1f, text)
    @Test fun retainsNonBlankStandardModesIncludingReverse() {
        val input = (0..9).map { item("mode$it", it) } + item(" \n ")
        assertEquals((1..6).map { "mode$it" }, filterDanmaku(input, options).map { it.text })
    }
    @Test fun scrollBlockRemovesAllScrollingDirections() {
        assertEquals(listOf(4, 5), filterDanmaku((1..6).map { item("$it", it) }, options.copy(blockScroll = true)).map { it.mode })
    }
    @Test fun fixedBlockRemovesBothPinnedDirections() {
        assertEquals(listOf(1, 2, 3), filterDanmaku((1..5).map { item("$it", it) }, options.copy(blockFixed = true)).map { it.mode })
    }
    @Test fun colorBlockUsesExactWhiteRatherThanMaskedRgb() {
        val input = listOf(item("white"), item("alpha-white", color = -1), item("pink", color = 0xFB7299))
        assertEquals(listOf(input.first()), filterDanmaku(input, options.copy(blockColor = true)))
    }
    @Test fun keywordFilterIgnoresBlankKeysAndIsCaseSensitiveSubstring() {
        val input = listOf(item("Alpha"), item("alpha"), item("xAlphaY"), item("other"))
        assertEquals(listOf(input[1], input[3]), filterDanmaku(input, options.copy(keywordFilter = true, keywords = setOf(" ", "", "Alpha"))))
        assertEquals(input, filterDanmaku(input, options.copy(keywords = setOf("Alpha"))))
    }
    @Test fun dedupeKeepsFirstInputOccurrenceBeforeTimeSorting() {
        val first = item("same", time = 100); val earlier = item("same", time = 1); val other = item("other", time = 50)
        assertEquals(listOf(other, first), filterDanmaku(listOf(first, earlier, other), options.copy(dedupe = true)))
        assertEquals(listOf(earlier, other, first), filterDanmaku(listOf(first, earlier, other), options))
    }
    @Test fun removedItemDoesNotClaimDuplicateSlotAndEqualTimesKeepInputOrder() {
        val input = listOf(item("same", mode = 4), item("same", mode = 1), item("other", mode = 1))
        assertEquals(input.drop(1), filterDanmaku(input, options.copy(blockFixed = true, dedupe = true)))
    }
    @Test fun blockCountUsesMergedCountInsteadOfLikesOrMode() {
        val popular = item("热门").copy(likeCount = 99)
        val merged = item("合并").copy(count = 4)
        assertEquals(listOf(popular), filterDanmaku(listOf(popular, merged), options.copy(blockCount = true)))
    }
    @Test fun advancedAndCountFlagsDoNotReintroduceOriginallyRejectedModes() {
        val input = (1..9).map { item("$it", it) }
        assertEquals(filterDanmaku(input, options), filterDanmaku(input, options.copy(blockAdvanced = true, blockCount = true)))
    }

    @Test fun pureNumberBlockKeepsMixedText() {
        val input = listOf(item("2333"), item("１２３"), item("123木头人"), item("A-1"), item("太好听了"))
        assertEquals(listOf("123木头人", "A-1", "太好听了"),
            filterDanmaku(input, options.copy(blockPureNumber = true)).map { it.text })
    }

    @Test fun pureEmoteBlockRemovesBracketEmotesAndKaomoji() {
        val input = listOf(item("[doge]"), item("[doge][笑哭]"), item("太好听了[doge]"),
            item("(╯°□°）╯"), item("哈哈"))
        assertEquals(listOf("太好听了[doge]", "哈哈"),
            filterDanmaku(input, options.copy(blockPureEmote = true)).map { it.text })
        assertTrue(isPureDanmakuEmote("[doge]"))
        assertFalse(isPureDanmakuEmote("太好听了[doge]"))
    }

    @Test fun pureSymbolBlockRemovesPunctuationOnlyAndLeavesEmoteTextToItsOwnSwitch() {
        val input = listOf(item("!!!"), item("。。。"), item("233"), item("abc"), item("[doge]"), item("前排"))
        assertEquals(listOf("233", "abc", "[doge]", "前排"),
            filterDanmaku(input, options.copy(blockPureSymbol = true)).map { it.text })
    }

    @Test fun pureEmoteFlagTakesPrecedenceOverPureSymbolForKaomoji() {
        val kao = item("(╯°□°）╯")
        val symbols = item("...")
        assertFalse(isPureDanmakuSymbol(kao.text))
        assertTrue(isPureDanmakuSymbol(symbols.text))
        assertEquals(listOf(kao.text), filterDanmaku(listOf(kao, symbols), options.copy(blockPureSymbol = true)).map { it.text })
    }
}
