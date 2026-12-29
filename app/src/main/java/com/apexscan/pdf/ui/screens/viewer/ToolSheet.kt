package com.apexscan.pdf.ui.screens.viewer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexscan.pdf.R
import com.apexscan.pdf.data.PdfToolType
import com.apexscan.pdf.ui.components.ApexIcon
import com.apexscan.pdf.ui.components.ApexIconId

data class ViewerTool(
    val icon: ImageVector,
    val label: Int,
    val tint: Color,
    val action: () -> Unit
) {
    val apexIcon: ApexIconId? get() = viewerLabelToApexIcon(label)
}

/** Bảng công cụ dạng lưới 4 cột, có thể chia tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolGridSheet(
    tabs: List<Pair<Int, List<ViewerTool>>>,
    background: Color,
    content: Color,
    tiled: Boolean,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = background, contentColor = content) {
        if (tabs.size > 1) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                tabs.forEachIndexed { i, (title, _) ->
                    Column(
                        Modifier.weight(1f).clickable { tab = i }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(title), color = content.copy(alpha = if (i == tab) 1f else 0.55f), fontSize = 14.sp, maxLines = 1)
                        Box(Modifier.padding(top = 6.dp).width(28.dp).height(2.dp).background(if (i == tab) content else Color.Transparent))
                    }
                }
            }
        }
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 20.dp)) {
            tabs[tab].second.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    row.forEach { tool ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onDismiss(); tool.action() }.padding(4.dp, 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val resolvedApex = tool.apexIcon
                            if (resolvedApex != null) {
                                ApexIcon(
                                    id = resolvedApex,
                                    contentDescription = null,
                                    modifier = Modifier.size(if (tiled) 58.dp else 50.dp),
                                    tile = true,
                                    tint = Color.White,
                                    animate = false
                                )
                            } else {
                                Box(
                                    Modifier.size(if (tiled) 68.dp else 52.dp)
                                        .clip(if (tiled) RoundedCornerShape(8.dp) else CircleShape)
                                        .background(tool.tint.copy(alpha = if (tiled) 0.18f else 0.08f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(tool.icon, null, tint = tool.tint, modifier = Modifier.size(28.dp)) }
                            }
                            Text(stringResource(tool.label), color = content, fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
