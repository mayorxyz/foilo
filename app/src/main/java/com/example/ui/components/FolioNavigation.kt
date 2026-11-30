package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FolioTheme
import com.example.ui.theme.folioColors

data class FolioNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun FolioBottomBar(
    tabs: List<FolioNavTab>,
    currentRoute: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.folioColors
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val animEnabled = rememberAnimationsEnabled()

    Surface(
        color = colors.navSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = colors.border)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(64.dp)
                    .padding(horizontal = 16.dp)
            ) {
                val slotWidth = maxWidth / tabs.size.coerceAtLeast(1)
                val indicatorWidth = 32.dp
                val targetX = slotWidth * selectedIndex + (slotWidth - indicatorWidth) / 2f
                val indicatorX by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = if (animEnabled) {
                        spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    } else {
                        spring(stiffness = Spring.StiffnessHigh)
                    },
                    label = "nav_pill_indicator"
                )

                // Sliding 32x4dp accent pill indicator
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX, y = 2.dp)
                        .width(indicatorWidth)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val label = stringResource(tab.labelRes)
                        val tint = if (selected) colors.accentContent else colors.muted

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectTab(tab.route) }
                                )
                                .minimumInteractiveComponentSize()
                                .testTag(tab.testTag)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FolioFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Create or import",
    testTag: String = "browse_create_fab"
) {
    val colors = MaterialTheme.folioColors
    Surface(
        shape = CircleShape,
        color = colors.accent,
        contentColor = Color.White,
        onClick = onClick,
        modifier = modifier
            .size(56.dp)
            .pressScale(0.90f)
            .folioShadow(CircleShape, FolioElevation.Fab, accentColor = colors.accent)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = contentDescription,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun FolioNavigationLightPreview() {
    val sampleTabs = listOf(
        FolioNavTab("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        FolioNavTab("browse", R.string.nav_browse, Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_browse"),
        FolioNavTab("clean", R.string.nav_clean, Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices, "nav_clean"),
        FolioNavTab("tools", R.string.nav_tools, Icons.Rounded.Handyman, Icons.Outlined.Handyman, "nav_tools")
    )
    FolioTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 16.dp)) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                FolioFab(onClick = {})
            }
            FolioBottomBar(tabs = sampleTabs, currentRoute = "home", onSelectTab = {})
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1015)
@Composable
private fun FolioNavigationDarkPreview() {
    val sampleTabs = listOf(
        FolioNavTab("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        FolioNavTab("browse", R.string.nav_browse, Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_browse"),
        FolioNavTab("clean", R.string.nav_clean, Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices, "nav_clean"),
        FolioNavTab("tools", R.string.nav_tools, Icons.Rounded.Handyman, Icons.Outlined.Handyman, "nav_tools")
    )
    FolioTheme(darkTheme = true) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 16.dp)) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                FolioFab(onClick = {})
            }
            FolioBottomBar(tabs = sampleTabs, currentRoute = "browse", onSelectTab = {})
        }
    }
}
