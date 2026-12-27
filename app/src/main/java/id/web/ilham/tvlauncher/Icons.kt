package id.web.ilham.tvlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 24x24 path data. */
object Icons {
    const val Pip = "M2,4h20v16h-20zM4,6v12h16v-12zM11,11h8v6h-8z"
    const val Rocket = "M12,2c3.2,2 4.8,5 4.8,8.6l-1.3,5.4h-7l-1.3,-5.4c0,-3.6 1.6,-6.6 4.8,-8.6zM12,7.5a1.8,1.8 0,1 0,0.01 0zM7,12l-3,3.5v3.5l4,-2.5zM17,12l3,3.5v3.5l-4,-2.5zM10,17.5h4l-2,4.5z"
    const val Play = "M7,4l13,8l-13,8z"
    const val Pause = "M6,4h4v16h-4zM14,4h4v16h-4z"
    const val Next = "M5,5l10,7l-10,7zM16,5h3v14h-3z"
    const val Previous = "M19,5l-10,7l10,7zM5,5h3v14h-3z"
    const val Bell = "M12,22a2.2,2.2 0,0 0,2.2 -2.2h-4.4a2.2,2.2 0,0 0,2.2 2.2zM18.5,16v-5.5a6.5,6.5 0,0 0,-5 -6.3v-0.7a1.5,1.5 0,0 0,-3 0v0.7a6.5,6.5 0,0 0,-5 6.3v5.5l-2,2v1h17v-1z"
    const val Recent = "M12,2a10,10 0,1 1,-0.01 0zM12,4a8,8 0,1 0,0.01 0zM11,7h2v4.6l3.6,2.1l-1,1.7l-4.6,-2.7z"
    const val Gear = "M19.4,13a7.8,7.8 0,0 0,0 -2l2.1,-1.6l-2,-3.5l-2.5,1a7,7 0,0 0,-1.7,-1l-0.4,-2.6h-4l-0.4,2.6a7,7 0,0 0,-1.7,1l-2.5,-1l-2,3.5l2.1,1.6a7.8,7.8 0,0 0,0 2l-2.1,1.6l2,3.5l2.5,-1a7,7 0,0 0,1.7,1l0.4,2.6h4l0.4,-2.6a7,7 0,0 0,1.7,-1l2.5,1l2,-3.5zM12.9,15.5a3.5,3.5 0,1 1,0 -7a3.5,3.5 0,0 1,0 7z"
    const val Calendar = "M6,2h2v2h8v-2h2v2h3v18h-18v-18h3zM5,10v10h14v-10zM7,13h3v3h-3zM14,13h3v3h-3z"
    const val Grid = "M3,3h5v5h-5zM9.5,3h5v5h-5zM16,3h5v5h-5zM3,9.5h5v5h-5zM9.5,9.5h5v5h-5zM16,9.5h5v5h-5zM3,16h5v5h-5zM9.5,16h5v5h-5zM16,16h5v5h-5z"
}

@Composable
fun Icon(path: String, size: Dp, color: Color = Color.White) {
    val parsed = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(parsed, color) }
    }
}

@Composable
fun IconButton(path: String, description: String, size: Dp = 40.dp, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.size(size).onFocusChanged { focused = it.isFocused }.clip(CircleShape)
            .background(if (focused) Color.White else Color.Transparent)
            .clickable(onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(path, size / 2, if (focused) Color(0xFF0C1117) else Color.White) }
}
