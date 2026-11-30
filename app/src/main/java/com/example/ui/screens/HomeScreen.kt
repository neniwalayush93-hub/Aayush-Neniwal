package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategories
import com.example.data.model.BookmarkApp
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategorySpec
import com.example.data.model.UiState
import com.example.i18n.LocalLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppCard
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StoreFooter
import com.example.ui.theme.LocalStoreColors
import java.util.Locale

@Composable
fun HomeScreen(
    appsState: UiState<List<StoreApp>>,
    categories: List<StoreCategorySpec>,
    favoriteIds: Set<String>,
    recentViews: List<BookmarkApp>,
    onOpenSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onToggleFavorite: (StoreApp, Boolean) -> Unit,
    onOpenDeveloperPortal: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSafety: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenContact: () -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalLanguage.current
    val storeColors = LocalStoreColors.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenDeveloperPortal)
                        .testTag("home_hero_banner")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_marketplace),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF060B16).copy(alpha = 0.92f),
                                        Color(0xFF060B16).copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .padding(20.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = storeColors.accentCyan.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, storeColors.accentCyan.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = storeColors.accentCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.independentBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = storeColors.accentCyan
                                    )
                                }
                            }
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6E4FF),
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Search Shortcut Bar
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = storeColors.glassSurface,
                    border = BorderStroke(1.dp, storeColors.glassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.navExplore,
                            tint = storeColors.accentCyan
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Categories Horizontal Grid
            item {
                SectionHeader(title = strings.categoriesTitle, icon = Icons.Default.Category)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(categories, key = { it.slug }) { cat ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = storeColors.glassSurface,
                            border = BorderStroke(1.dp, storeColors.glassBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectCategory(cat.slug) }
                                .testTag("category_chip_${cat.slug}")
                        ) {
                            Text(
                                text = AppCategories.localizedName(cat.slug, currentLanguage),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Dynamic Catalog Sections
            when (appsState) {
                is UiState.Loading -> {
                    item { LoadingStateBox() }
                }
                is UiState.Error -> {
                    item { ErrorStateCard(appsState.message) }
                }
                is UiState.Success -> {
                    val allApps = appsState.data
                    if (allApps.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = strings.noAppsFound,
                                subtitle = strings.noAppsHint
                            )
                        }
                    } else {
                        val featuredApps = allApps.filter { it.featured }.ifEmpty { allApps.take(4) }
                        val trendingApps = allApps.filter { it.trending }
                            .ifEmpty { allApps.sortedByDescending { it.downloadCount }.take(6) }
                        val newestApps = allApps.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(6)
                        val popularApps = allApps.sortedByDescending { it.downloadCount }.take(8)
                        val lightweightCollection = allApps.filter { it.apkSizeMb <= 20.0 }.take(5)

                        // Featured Apps Carousel
                        item {
                            SectionHeader(title = strings.featuredTitle, icon = Icons.Default.AutoAwesome)
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(featuredApps, key = { it.id }) { app ->
                                    FeaturedMiniCard(
                                        app = app,
                                        onClick = { onOpenApp(app.id) }
                                    )
                                }
                            }
                        }

                        // Trending Apps
                        item {
                            SectionHeader(title = strings.trendingTitle, icon = Icons.Default.TrendingUp)
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(trendingApps, key = { it.id }) { app ->
                                    FeaturedMiniCard(
                                        app = app,
                                        onClick = { onOpenApp(app.id) }
                                    )
                                }
                            }
                        }

                        // Curated Collections
                        if (lightweightCollection.isNotEmpty()) {
                            item {
                                SectionHeader(title = strings.collectionsTitle, icon = Icons.Default.Bolt)
                                Spacer(Modifier.height(8.dp))
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = strings.lightweightPicksLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = storeColors.accentCyan
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(lightweightCollection, key = { "col_${it.id}" }) { app ->
                                            FeaturedMiniCard(
                                                app = app,
                                                onClick = { onOpenApp(app.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Newest Apps
                        item {
                            SectionHeader(title = strings.newestTitle, icon = Icons.Default.AutoAwesome)
                        }
                        items(newestApps.take(4), key = { "new_${it.id}" }) { app ->
                            val isFav = app.id in favoriteIds
                            AppCard(
                                app = app,
                                isFavorite = isFav,
                                onClick = { onOpenApp(app.id) },
                                onToggleFavorite = { onToggleFavorite(app, isFav) }
                            )
                        }

                        // Popular Apps
                        item {
                            SectionHeader(title = strings.popularTitle, icon = Icons.Default.Download)
                        }
                        items(popularApps, key = { "pop_${it.id}" }) { app ->
                            val isFav = app.id in favoriteIds
                            AppCard(
                                app = app,
                                isFavorite = isFav,
                                onClick = { onOpenApp(app.id) },
                                onToggleFavorite = { onToggleFavorite(app, isFav) }
                            )
                        }
                    }
                }
            }

            // Recently Viewed Strip
            if (recentViews.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.recentlyViewedTitle, icon = Icons.Default.Star)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentViews, key = { "rec_${it.appId}" }) { item ->
                            GlassCard(
                                modifier = Modifier.width(150.dp),
                                onClick = { onOpenApp(item.appId) }
                            ) {
                                AppIconBadge(name = item.appName, iconUrl = item.iconUrl, size = 44.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.developerName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Store Footer
            item {
                StoreFooter(
                    onOpenAbout = onOpenAbout,
                    onOpenSafety = onOpenSafety,
                    onOpenLegal = onOpenLegal,
                    onOpenContact = onOpenContact
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val storeColors = LocalStoreColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = storeColors.accentCyan,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FeaturedMiniCard(
    app: StoreApp,
    onClick: () -> Unit
) {
    val storeColors = LocalStoreColors.current
    val currentLanguage = LocalLanguage.current
    GlassCard(
        modifier = Modifier.width(210.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconBadge(name = app.name, iconUrl = app.iconUrl, size = 48.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.developerVerified) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = storeColors.accentCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = AppCategories.localizedName(app.category, currentLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = storeColors.accentViolet,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = app.shortDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "★ ${String.format(Locale.US, "%.1f", app.averageRating)}",
                style = MaterialTheme.typography.labelSmall,
                color = storeColors.starGold
            )
            Text(
                text = "${app.downloadCount} ↓",
                style = MaterialTheme.typography.labelSmall,
                color = storeColors.accentCyan
            )
        }
    }
}
