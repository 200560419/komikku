package eu.kanade.tachiyomi.ui.library

import android.icu.text.Transliterator
import android.os.Build
import androidx.annotation.RequiresApi
import java.nio.charset.Charset
import java.util.concurrent.ConcurrentHashMap

/**
 * Computes the alphabetical / Pinyin initial bucket (`A`–`Z` or `#`) for a manga title
 * in memory without modifying the database schema.
 */
object TitleInitialHelper {

    const val OTHER_INITIAL = "#"

    private val charCache = ConcurrentHashMap<Int, String>()

    private val transliteratorLock = Any()
    private var transliteratorInitAttempted = false
    private var hanLatinTransliterator: Any? = null

    private val gb2312Charset: Charset? by lazy {
        runCatching { Charset.forName("GB2312") }.getOrNull()
    }

    // Verified GB2312 Level-1 Pinyin boundary codes (3,755 common Simplified Chinese characters)
    private val gb2312Starts = intArrayOf(
        0xB0A1, // A 啊
        0xB0C5, // B 芭
        0xB2C1, // C 擦
        0xB4EE, // D 搭
        0xB6EA, // E 蛾
        0xB7A2, // F 发
        0xB8C1, // G 噶
        0xB9FE, // H 哈
        0xBBF7, // J 击
        0xBFA6, // K 喀
        0xC0AC, // L 垃
        0xC2E8, // M 妈
        0xC4C3, // N 拿
        0xC5B6, // O 哦
        0xC5BE, // P 啪
        0xC6DA, // Q 期
        0xC8BB, // R 然
        0xC8F6, // S 撒
        0xCBFA, // T 塌
        0xCDDA, // W 挖
        0xCEF4, // X 昔
        0xD1B9, // Y 压
        0xD4D1, // Z 匝
    )
    private const val GB2312_LEVEL1_END = 0xD7F9 // 座
    private val gb2312Letters = charArrayOf(
        'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H',
        'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q',
        'R', 'S', 'T', 'W', 'X', 'Y', 'Z',
    )

    // Lightweight fallback map for frequent Traditional / non-GB2312-level-1 Hanzi on API < 29
    private val extraHanziInitials = mapOf(
        '愛' to "A", '惡' to "E", '擺' to "B", '邊' to "B", '變' to "B", '別' to "B",
        '補' to "B", '佈' to "B", '蒼' to "C", '層' to "C", '產' to "C", '長' to "C",
        '車' to "C", '塵' to "C", '稱' to "C", '城' to "C", '遲' to "C", '蟲' to "C",
        '寵' to "C", '處' to "C", '傳' to "C", '創' to "C", '純' to "C", '詞' to "C",
        '從' to "C", '錯' to "C", '達' to "D", '帶' to "D", '單' to "D", '當' to "D",
        '導' to "D", '燈' to "D", '點' to "D", '電' to "D", '調' to "D", '頂' to "D",
        '東' to "D", '動' to "D", '獨' to "D", '讀' to "D", '斷' to "D", '對' to "D",
        '隊' to "D", '頓' to "D", '奪' to "D", '墮' to "D", '發' to "F", '範' to "F",
        '飛' to "F", '風' to "F", '鳳' to "F", '複' to "F", '負' to "F", '該' to "G",
        '改' to "G", '蓋' to "G", '幹' to "G", '鋼' to "G", '個' to "G", '給' to "G",
        '關' to "G", '觀' to "G", '光' to "G", '廣' to "G", '歸' to "G", '鬼' to "G",
        '國' to "G", '過' to "G", '還' to "H", '漢' to "H", '號' to "H", '紅' to "H",
        '後' to "H", '護' to "H", '花' to "H", '華' to "H", '畫' to "H", '話' to "H",
        '懷' to "H", '壞' to "H", '歡' to "H", '幻' to "H", '黃' to "H",
        '會' to "H", '魂' to "H", '活' to "H", '擊' to "J", '機' to "J", '極' to "J",
        '記' to "J", '紀' to "J", '繼' to "J", '際' to "J", '家' to "J", '間' to "J",
        '見' to "J", '劍' to "J", '將' to "J", '講' to "J", '交' to "J", '教' to "J",
        '覺' to "J", '節' to "J", '結' to "J", '解' to "J", '界' to "J", '進' to "J",
        '經' to "J", '精' to "J", '驚' to "J", '競' to "J", '鏡' to "J", '救' to "J",
        '舊' to "J", '舉' to "J", '劇' to "J", '絕' to "J", '軍' to "J", '開' to "K",
        '來' to "L", '藍' to "L", '狼' to "L", '樂' to "L", '離' to "L", '裏' to "L",
        '歷' to "L", '麗' to "L", '連' to "L", '聯' to "L", '戀' to "L", '兩' to "L",
        '獵' to "L", '靈' to "L", '領' to "L", '流' to "L", '龍' to "L", '樓' to "L",
        '陸' to "L", '錄' to "L", '亂' to "L", '論' to "L", '羅' to "L", '落' to "L",
        '馬' to "M", '買' to "M", '賣' to "M", '滿' to "M", '漫' to "M", '貓' to "M",
        '麼' to "M", '沒' to "M", '門' to "M", '夢' to "M", '滅' to "M", '鳴' to "M",
        '命' to "M", '魔' to "M", '難' to "N", '腦' to "N", '內' to "N", '鳥' to "N",
        '農' to "N", '歐' to "O", '盤' to "P", '龐' to "P", '飄' to "P", '貧' to "P",
        '品' to "P", '破' to "P", '齊' to "Q", '騎' to "Q", '氣' to "Q", '千' to "Q",
        '錢' to "Q", '槍' to "Q", '強' to "Q", '親' to "Q", '輕' to "Q", '情' to "Q",
        '請' to "Q", '秋' to "Q", '區' to "Q", '驅' to "Q", '全' to "Q", '權' to "Q",
        '讓' to "R", '熱' to "R", '認' to "R", '榮' to "R", '如' to "R", '軟' to "R",
        '殺' to "S", '傷' to "S", '賞' to "S", '上' to "S", '設' to "S", '神' to "S",
        '聖' to "S", '師' to "S", '時' to "S", '實' to "S", '識' to "S", '世' to "S",
        '試' to "S", '視' to "S", '獸' to "S", '書' to "S", '術' to "S", '樹' to "S",
        '雙' to "S", '誰' to "S", '說' to "S", '死' to "S", '四' to "S", '送' to "S",
        '歲' to "S", '孫' to "S", '鎖' to "S", '他' to "T", '台' to "T", '談' to "T",
        '湯' to "T", '堂' to "T", '討' to "T", '特' to "T", '體' to "T", '天' to "T",
        '條' to "T", '鐵' to "T", '聽' to "T", '通' to "T", '同' to "T", '頭' to "T",
        '圖' to "T", '團' to "T", '萬' to "W", '網' to "W", '為' to "W", '偽' to "W",
        '問' to "W", '無' to "W", '舞' to "W", '係' to "X", '戲' to "X", '俠' to "X",
        '線' to "X", '現' to "X", '獻' to "X", '鄉' to "X", '響' to "X", '想' to "X",
        '向' to "X", '象' to "X", '小' to "X", '寫' to "X", '新' to "X", '信' to "X",
        '興' to "X", '星' to "X", '選' to "X", '學' to "X", '雪' to "X", '尋' to "X",
        '壓' to "Y", '亞' to "Y", '煙' to "Y", '嚴' to "Y", '言' to "Y", '顏' to "Y",
        '演' to "Y", '陽' to "Y", '養' to "Y", '樣' to "Y", '藥' to "Y", '業' to "Y",
        '葉' to "Y", '醫' to "Y", '義' to "Y", '藝' to "Y", '異' to "Y", '陰' to "Y",
        '銀' to "Y", '隱' to "Y", '應' to "Y", '英' to "Y", '擁' to "Y", '優' to "Y",
        '遊' to "Y", '有' to "Y", '與' to "Y", '語' to "Y", '獄' to "Y", '預' to "Y",
        '元' to "Y", '園' to "Y", '員' to "Y", '遠' to "Y", '願' to "Y", '約' to "Y",
        '月' to "Y", '雲' to "Y", '運' to "Y", '雜' to "Z", '載' to "Z", '贊' to "Z",
        '戰' to "Z", '張' to "Z", '這' to "Z", '真' to "Z", '鎮' to "Z",
        '爭' to "Z", '證' to "Z", '職' to "Z", '紙' to "Z", '製' to "Z", '質' to "Z",
        '終' to "Z", '種' to "Z", '眾' to "Z", '重' to "Z", '諸' to "Z", '轉' to "Z",
        '裝' to "Z", '壯' to "Z", '準' to "Z", '資' to "Z", '總' to "Z", '縱' to "Z",
        '組' to "Z", '最' to "Z", '罪' to "Z", '尊' to "Z", '作' to "Z",
    )

    fun getInitial(title: String): String {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return OTHER_INITIAL

        val codePoint = trimmed.codePointAt(0)
        charCache[codePoint]?.let { return it }

        val initial = computeInitialForCodePoint(codePoint)
        charCache.putIfAbsent(codePoint, initial)
        return initial
    }

    fun compareInitials(a: String, b: String): Int {
        if (a == b) return 0
        if (a == OTHER_INITIAL) return 1
        if (b == OTHER_INITIAL) return -1
        return a.compareTo(b)
    }

    private fun computeInitialForCodePoint(codePoint: Int): String {
        if (codePoint in 'A'.code..'Z'.code) {
            return codePoint.toChar().toString()
        }
        if (codePoint in 'a'.code..'z'.code) {
            return codePoint.toChar().uppercaseChar().toString()
        }
        if (Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN) {
            val hanzi = String(Character.toChars(codePoint))
            return resolveHanziInitial(hanzi) ?: OTHER_INITIAL
        }
        return OTHER_INITIAL
    }

    private fun resolveHanziInitial(hanzi: String): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            transliterateWithIcu(hanzi)?.let { return it }
        }
        return fallbackHanziInitial(hanzi)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun transliterateWithIcu(hanzi: String): String? {
        val instance = getOrCreateTransliterator() ?: return null
        return runCatching {
            val transliterated = synchronized(transliteratorLock) {
                instance.transliterate(hanzi)
            }
            val firstAscii = transliterated.trim().firstOrNull()?.uppercaseChar()
            if (firstAscii != null && firstAscii in 'A'..'Z') {
                firstAscii.toString()
            } else {
                null
            }
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun getOrCreateTransliterator(): Transliterator? {
        if (!transliteratorInitAttempted) {
            synchronized(transliteratorLock) {
                if (!transliteratorInitAttempted) {
                    hanLatinTransliterator = runCatching {
                        Transliterator.getInstance("Han-Latin; Latin-ASCII")
                    }.getOrNull()
                    transliteratorInitAttempted = true
                }
            }
        }
        return hanLatinTransliterator as? Transliterator
    }

    private fun fallbackHanziInitial(hanzi: String): String? {
        if (hanzi.length == 1) {
            extraHanziInitials[hanzi[0]]?.let { return it }
        }
        val charset = gb2312Charset ?: return null
        val bytes = runCatching { hanzi.toByteArray(charset) }.getOrNull() ?: return null
        if (bytes.size != 2) return null

        val code = ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
        if (code < gb2312Starts[0] || code > GB2312_LEVEL1_END) {
            return null
        }

        for (i in gb2312Starts.indices.reversed()) {
            if (code >= gb2312Starts[i]) {
                return gb2312Letters[i].toString()
            }
        }
        return null
    }
}
