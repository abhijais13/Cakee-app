package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoFontFamily

/**
 * Pure Kotlin Code-128B encoder so generated cake & order barcodes are real,
 * standards-compliant scannable barcodes without external native dependencies.
 */
object Code128Encoder {
    private val patterns = arrayOf(
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312",
        "132212", "221213", "221312", "231212", "112232", "122132", "122231", "113222",
        "123122", "123221", "223211", "221132", "221231", "213212", "223112", "312131",
        "311222", "321122", "321221", "312212", "322112", "322211", "212123", "212321",
        "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121",
        "313121", "211331", "231131", "213113", "213311", "213131", "311123", "311321",
        "331121", "312113", "312311", "332111", "314111", "221411", "431111", "111224",
        "111422", "121124", "121421", "141122", "141221", "112214", "112412", "122114",
        "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112",
        "421211", "212141", "214121", "412121", "111143", "111341", "131141", "114113",
        "114311", "411113", "411311", "113141", "114131", "311141", "411131",
        "211412", // 103 Start A
        "211214", // 104 Start B
        "211232"  // 105 Start C
    )
    private const val STOP_PATTERN = "2331112"

    fun encode(data: String): List<Int> {
        val sanitized = data.filter { it.code in 32..126 }.ifEmpty { "PC0000" }
        val codes = mutableListOf(104) // Start Code B
        var checksum = 104

        sanitized.forEachIndexed { index, ch ->
            val value = ch.code - 32
            codes.add(value)
            checksum += value * (index + 1)
        }
        codes.add(checksum % 103)

        val widths = mutableListOf<Int>()
        codes.forEach { code ->
            val pattern = patterns[code]
            pattern.forEach { digit -> widths.add(digit - '0') }
        }
        STOP_PATTERN.forEach { digit -> widths.add(digit - '0') }
        return widths
    }
}

@Composable
fun BarcodeCard(
    code: String,
    modifier: Modifier = Modifier,
    barHeight: Dp = 54.dp,
    caption: String? = null
) {
    val widths = remember(code) { Code128Encoder.encode(code) }
    val totalModules = remember(widths) { widths.sum().coerceAtLeast(1) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .background(Color.White)
            ) {
                val quietZoneModules = 8f
                val moduleWidth = size.width / (totalModules + quietZoneModules * 2f)
                var x = quietZoneModules * moduleWidth
                widths.forEachIndexed { index, w ->
                    val barW = w * moduleWidth
                    if (index % 2 == 0) {
                        drawRect(
                            color = Color(0xFF1F1613),
                            topLeft = Offset(x, 0f),
                            size = Size(barW, size.height)
                        )
                    }
                    x += barW
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = code,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                letterSpacing = 1.6.sp,
                color = Color(0xFF2B1C18),
                textAlign = TextAlign.Center
            )
            if (!caption.isNullOrBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF7B6259),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
