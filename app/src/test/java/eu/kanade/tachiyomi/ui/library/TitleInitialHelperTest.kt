package eu.kanade.tachiyomi.ui.library

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class TitleInitialHelperTest {

    @Test
    fun `ascii letters map to uppercase A to Z`() {
        TitleInitialHelper.getInitial("one piece") shouldBe "O"
        TitleInitialHelper.getInitial("Bleach") shouldBe "B"
        TitleInitialHelper.getInitial("  attack on titan") shouldBe "A"
    }

    @Test
    fun `hanzi map to pinyin initials via fallback or icu`() {
        TitleInitialHelper.getInitial("再漫画") shouldBe "Z"
        TitleInitialHelper.getInitial("海贼王") shouldBe "H"
        TitleInitialHelper.getInitial("进击的巨人") shouldBe "J"
        TitleInitialHelper.getInitial("進擊的巨人") shouldBe "J"
        TitleInitialHelper.getInitial("鬼灭之刃") shouldBe "G"
    }

    @Test
    fun `digits punctuation and japanese kana map to hash`() {
        TitleInitialHelper.getInitial("100天") shouldBe "#"
        TitleInitialHelper.getInitial("[短篇]") shouldBe "#"
        TitleInitialHelper.getInitial("あいう") shouldBe "#"
        TitleInitialHelper.getInitial("ワンピース") shouldBe "#"
        TitleInitialHelper.getInitial("") shouldBe "#"
        TitleInitialHelper.getInitial("   ") shouldBe "#"
    }

    @Test
    fun `compareInitials puts A to Z before hash`() {
        val sorted = listOf("#", "Z", "A", "M").sortedWith(TitleInitialHelper::compareInitials)
        sorted shouldBe listOf("A", "M", "Z", "#")
    }
}
