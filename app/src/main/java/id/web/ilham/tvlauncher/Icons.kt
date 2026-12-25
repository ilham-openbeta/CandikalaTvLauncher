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
    const val Wifi = "M12,20l-2.5,-3.1a4,4 0,0 1,5 0zM5.6,12.1a10,10 0,0 1,12.8 0l-2,2.4a7,7 0,0 0,-8.8 0zM1.5,7.2a16.5,16.5 0,0 1,21 0l-2,2.4a13.5,13.5 0,0 0,-17 0z"
    const val Picture = "M3,3h18v18h-18zM5,5v14h14v-14zM6,17l4,-5l3,3.5l2,-2.5l3,4z"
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
fun IconButton(path: String, description: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.size(40.dp).onFocusChanged { focused = it.isFocused }.clip(CircleShape)
            .background(if (focused) Color.White else Color.Transparent)
            .clickable(onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(path, 20.dp, if (focused) Color(0xFF0C1117) else Color.White) }
}
