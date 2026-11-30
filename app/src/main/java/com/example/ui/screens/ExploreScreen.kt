package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategories
import com.example.data.model.AppSizeFilter
import com.example.data.model.AppSort
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategorySpec
import com.example.i18n.LocalLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppCard
import com.example.ui.components.EmptyStateView
import com.example.ui.viewmodel.ExploreFilterState

@Composable
fun ExploreScreen(
    apps: List<StoreApp>,
    categories: List<StoreCategorySpec>,
    filterState: ExploreFilterState,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onSortSelect: (AppSort) -> Unit,
    onSizeSelect: (AppSizeFilter) -> Unit,
    onLoadMore: () -> Unit,
    onOpenApp: (String) -> Unit,
    onToggleFavorite: (StoreApp, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalLanguage.current
    val visibleApps = apps.take(filterState.pageLimit)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }

            // Categories Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterState.categorySlug == null,
                            onClick = { onCategorySelect(null) },
                            label = { Text(strings.allCategories) }
                        )
                    }
                    items(categories, key = { it.slug }) { cat ->
                        FilterChip(
                            selected = filterState.categorySlug.equals(cat.slug, ignoreCase = true),
                            onClick = {
                                val next = if (filterState.categorySlug == cat.slug) null else cat.slug
                                onCategorySelect(next)
                            },
                            label = { Text(AppCategories.localizedName(cat.slug, currentLanguage)) }
                        )
                    }
                }
            }

            // Sort & Size Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filterState.sort == AppSort.POPULAR,
                                onClick = { onSortSelect(AppSort.POPULAR) },
                                label = { Text(strings.sortPopular) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterState.sort == AppSort.LATEST,
                                onClick = { onSortSelect(AppSort.LATEST) },
                                label = { Text(strings.sortLatest) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterState.sort == AppSort.RATING,
                                onClick = { onSortSelect(AppSort.RATING) },
                                label = { Text(strings.sortRating) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filterState.sizeFilter == AppSizeFilter.ALL,
                                onClick = { onSizeSelect(AppSizeFilter.ALL) },
                                label = { Text(strings.sizeAll) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterState.sizeFilter == AppSizeFilter.SMALL,
                                onClick = { onSizeSelect(AppSizeFilter.SMALL) },
                                label = { Text(strings.sizeSmall) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterState.sizeFilter == AppSizeFilter.MEDIUM,
                                onClick = { onSizeSelect(AppSizeFilter.MEDIUM) },
                                label = { Text(strings.sizeMedium) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterState.sizeFilter == AppSizeFilter.LARGE,
                                onClick = { onSizeSelect(AppSizeFilter.LARGE) },
                                label = { Text(strings.sizeLarge) }
                            )
                        }
                    }
                }
            }

            if (visibleApps.isEmpty()) {
                item {
                    EmptyStateView(
                        title = strings.noAppsFound,
                        subtitle = strings.noAppsHint
                    )
                }
            } else {
                items(visibleApps, key = { it.id }) { app ->
                    val isFav = app.id in favoriteIds
                    AppCard(
                        app = app,
                        isFavorite = isFav,
                        onClick = { onOpenApp(app.id) },
                        onToggleFavorite = { onToggleFavorite(app, isFav) }
                    )
                }

                if (apps.size > visibleApps.size) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OutlinedButton(
                                onClick = onLoadMore,
                                modifier = Modifier.testTag("explore_load_more")
                            ) {
                                Text("${strings.loadMore} (${visibleApps.size}/${apps.size})")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
