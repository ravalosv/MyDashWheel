package com.openauto.dash.mine

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.openauto.dash.DashColors
import com.openauto.dash.DashShape
import com.openauto.dash.DashSkin
import com.openauto.dash.LocalTileBare
import com.openauto.dash.SkinWindowFrame

private val LocalExplicitMapDesign = staticCompositionLocalOf { false }
private val LocalMapSkinFrame = staticCompositionLocalOf { false }

internal object MapSkinFrame {
    @Composable
    fun background(): Modifier {
        val rounded = DashColors.Skin == DashSkin.STANDARD &&
            !DashColors.Bare && !LocalTileBare.current && !LocalExplicitMapDesign.current
        val shape = if (rounded) Modifier.clip(DashShape.Large) else Modifier
        return shape.background(DashColors.Card)
    }

    @Composable
    fun ExplicitDesign(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalExplicitMapDesign provides true, content = content)
    }

    @Composable
    fun Tile(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalMapSkinFrame provides !LocalExplicitMapDesign.current, content = content)
    }

    @Composable
    fun Overlay() {
        if (LocalMapSkinFrame.current) SkinWindowFrame(Modifier.fillMaxSize())
    }
}
