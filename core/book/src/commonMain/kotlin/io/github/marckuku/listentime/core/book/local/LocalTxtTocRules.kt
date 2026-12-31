package io.github.marckuku.listentime.core.book.local

import io.github.marckuku.listentime.core.book.model.Book

/**
 * Built-in chapter heading regex presets for local TXT books, curated from Legado's battle-tested
 * rules so Chinese web novels, classical novels, numbered chapters and English books split cleanly.
 */
data class LocalTxtTocRule(
    val id: String,
    val regex: String,
    val volumeRegex: String? = null,
)

object LocalTxtTocRules {
    const val AUTO_ID = Book.LOCAL_TOC_RULE_AUTO
    const val CN_CLASSIC_ID = "cn_classic"
    const val CN_NUMBERED_ID = "cn_numbered"
    const val EN_CHAPTER_ID = "en_chapter"
    const val CHUNK_ID = "chunk"
    const val CUSTOM_ID = "custom"

    val cnClassic = LocalTxtTocRule(
        id = CN_CLASSIC_ID,
        regex = "^[ 　\\t]{0,4}(?:序章|楔子|正文(?!完|结)|终章|后记|尾声|番外|前言|引子|第\\s{0,4}[\\d〇零一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+?\\s{0,4}(?:章|节(?!课)|卷|集(?![合和])|部(?![分赛游])|回(?![合来事去])|话|篇(?!张))).{0,36}$", // ui-text: data
        volumeRegex = "^[ 　\\t]{0,4}第\\s{0,4}[\\d〇零一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+?\\s{0,4}(?:卷|部(?![分赛游])|集(?![合和])).{0,36}$", // ui-text: data
    )

    val cnNumbered = LocalTxtTocRule(
        id = CN_NUMBERED_ID,
        regex = "^[ 　\\t]{0,4}(?:序章|楔子|正文(?!完|结)|终章|后记|尾声|番外|(?:\\d{1,5}|[零一二两三四五六七八九十百千万]{1,8})章?[、.．:：\\-_— 　\\t]).{1,36}$", // ui-text: data
    )

    val enChapter = LocalTxtTocRule(
        id = EN_CHAPTER_ID,
        regex = "^[ \\t]{0,4}(?:[Cc]hapter|[Ss]ection|[Pp]art|[Ee]pisode|[Pp]rologue|[Ee]pilogue)(?:\\s+[\\dIVXLCDM]+)?(?:[.:\\-—\\s].{0,44})?$",
    )

    /** Ordered list of regex rules probed by [AUTO_ID]. */
    val autoCandidates: List<LocalTxtTocRule> = listOf(cnClassic, cnNumbered, enChapter)

    /** All selectable preset rule IDs shown in the re-split UI (excluding custom). */
    val presetIds: List<String> = listOf(AUTO_ID, CN_CLASSIC_ID, CN_NUMBERED_ID, EN_CHAPTER_ID, CHUNK_ID)

    fun byId(id: String): LocalTxtTocRule? = autoCandidates.firstOrNull { it.id == id }
}
