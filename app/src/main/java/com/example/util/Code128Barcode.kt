package com.example.util

/**
 * Pure Kotlin Code128 (Set B) barcode bar-width encoder matching the HTML prototype.
 */
object Code128Encoder {
  private val PATTERNS =
    "212222,222122,222221,121223,121322,131222,122213,122312,132212,221213,221312,231212,112232,122132,122231,113222,123122,123221,223211,221132,221231,213212,223112,312131,311222,321122,321221,312212,322112,322211,212123,212321,232121,111323,131123,131321,112313,132113,132311,211313,231113,231311,112133,112331,132131,113123,113321,133121,313121,211331,231131,213113,213311,213131,311123,311321,331121,312113,312311,332111,314111,221411,431111,111224,111422,121124,121421,141122,141221,112214,112412,122114,122411,142112,142211,241211,221114,413111,241112,134111,111242,121142,121241,114212,124112,124211,411212,421112,421211,212141,214121,412121,111143,111341,131141,114113,114311,411113,411311,113141,114131,311141,411131,211412,211214,211232,2331112"
      .split(",")

  data class BarRect(val x: Int, val width: Int)

  data class EncodedBarcode(val totalWidth: Int, val bars: List<BarRect>)

  fun encode(text: String): EncodedBarcode {
    val sanitized = text.filter { it.code in 32..126 }.ifEmpty { "0000" }
    val codes = mutableListOf(104)
    var checksum = 104
    sanitized.forEachIndexed { idx, ch ->
      val v = ch.code - 32
      codes.add(v)
      checksum += v * (idx + 1)
    }
    codes.add(checksum % 103)
    codes.add(106)

    var x = 10
    val bars = mutableListOf<BarRect>()
    for (k in codes) {
      val pattern = PATTERNS.getOrNull(k) ?: continue
      for (j in pattern.indices) {
        val w = pattern[j].digitToInt()
        if (j % 2 == 0) {
          bars.add(BarRect(x, w))
        }
        x += w
      }
    }
    return EncodedBarcode(totalWidth = x + 10, bars = bars)
  }

  fun toSvg(text: String, heightPx: Int = 48): String {
    val encoded = encode(text)
    val rects =
      encoded.bars.joinToString("") { """<rect x="${it.x}" y="0" width="${it.width}" height="$heightPx"/>""" }
    return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${encoded.totalWidth} $heightPx" preserveAspectRatio="none" style="width:100%;height:${heightPx}px;background:#fff"><g fill="#000">$rects</g></svg>"""
  }

  private var seq = 0

  fun generateAutoBarcode(): String {
    val millis = System.currentTimeMillis().toString().takeLast(8)
    val suffix = (seq++ % 10).toString()
    return millis + suffix
  }
}
