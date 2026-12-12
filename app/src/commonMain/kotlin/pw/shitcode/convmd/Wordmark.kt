package pw.shitcode.convmd

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val LETTERS = "M424.9 262.4Q424.9 281.1 436.3 291.7Q447.7 302.2 466.0 302.2Q483.6 302.2 493.3 293.4Q503.0 284.7 503.0 272.6V271.4H477.8V272.5Q477.8 276.9 475.2 280.2Q472.6 283.6 465.7 283.6Q458.4 283.6 454.9 278.6Q451.3 273.7 451.3 264.2V258.3Q451.3 248.9 455.1 244.0Q458.8 239.0 465.7 239.0Q471.6 239.0 474.8 242.0Q477.9 245.0 477.9 249.9V251.2H503.1L502.9 249.4Q502.0 237.3 492.8 228.8Q483.5 220.4 466.0 220.4Q447.7 220.4 436.3 230.9Q424.9 241.4 424.9 260.1Z M509.7 262.4Q509.7 281.1 521.3 291.6Q532.9 302.2 551.2 302.2Q569.4 302.2 581.0 291.6Q592.7 281.1 592.7 262.4V260.1Q592.7 241.4 581.0 230.9Q569.4 220.4 551.2 220.4Q532.9 220.4 521.3 230.9Q509.7 241.4 509.7 260.1ZM536.1 258.3Q536.1 248.1 540.2 243.8Q544.4 239.6 551.2 239.6Q557.9 239.6 562.0 243.8Q566.2 248.1 566.2 258.3V264.2Q566.2 274.5 562.2 278.7Q558.2 283.0 551.2 283.0Q544.2 283.0 540.1 278.7Q536.1 274.5 536.1 264.2Z M605.4 300.0H631.2V249.4Q633.0 244.9 636.6 242.7Q640.2 240.4 644.0 240.4Q648.8 240.4 651.4 242.8Q654.0 245.2 654.0 251.4V300.0H679.8V252.4Q679.8 234.6 672.0 227.8Q664.1 221.0 652.1 221.0Q645.1 221.0 639.3 223.8Q633.4 226.6 631.1 230.7H630.7L630.3 222.6H605.4Z M685.3 222.6 714.7 300.0H738.9L768.1 222.6H745.2L730.7 265.0Q729.9 267.7 729.4 269.8Q729.0 271.9 728.7 274.3H728.2Q727.9 271.9 727.6 269.8Q727.2 267.7 726.3 265.0L711.8 222.6Z M811.8 300.0H837.6V249.6Q839.4 244.8 842.4 242.6Q845.5 240.4 849.7 240.4Q854.7 240.4 857.1 243.5Q859.5 246.6 859.5 252.6V300.0H885.4V249.6Q887.2 245.1 890.3 242.7Q893.5 240.4 897.8 240.4Q902.6 240.5 904.9 243.5Q907.3 246.5 907.3 252.3V300.0H933.1V254.2Q933.1 236.3 925.8 228.7Q918.4 221.1 907.0 221.1Q899.5 221.1 892.3 224.6Q885.0 228.2 881.5 234.6H881.3Q878.7 228.2 872.5 224.6Q866.4 221.1 858.2 221.1Q852.0 221.1 846.2 223.6Q840.5 226.0 837.4 230.9H837.0L836.6 222.6H811.8Z M945.2 262.5Q945.2 279.9 954.3 290.7Q963.3 301.5 979.6 301.5Q986.4 301.5 991.7 298.7Q997.1 296.0 999.3 291.7H999.6L1000.0 300.0H1024.8V188.0H999.1V229.9Q996.5 226.0 991.4 223.6Q986.3 221.2 979.5 221.2Q964.4 221.2 954.8 231.9Q945.2 242.6 945.2 260.1ZM971.6 264.1V258.5Q971.6 250.1 975.4 245.1Q979.1 240.2 985.8 240.2Q991.1 240.2 994.3 242.7Q997.4 245.3 999.0 249.2V273.4Q997.3 277.2 994.0 279.8Q990.6 282.4 985.7 282.4Q978.9 282.4 975.3 277.5Q971.6 272.6 971.6 264.1Z"

@Composable
fun Wordmark() {
    val color = MaterialTheme.colorScheme.onSurface
    val letters = remember { PathParser().parsePathString(LETTERS).toPath() }
    val height = 18.dp
    Canvas(Modifier.size(height * (599.9f / 114.1f), height).semantics { contentDescription = "conv.md" }) {
        scale(size.height / 114.1f, pivot = Offset.Zero) {
            translate(-424.9f, -188.0f) {
                drawPath(letters, color)
                drawCircle(Color(0xFF34A853), 12.8f, Offset(784.2f, 287.2f))
            }
        }
    }
}
