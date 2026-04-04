package com.kangraemin.stash.features.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kangraemin.stash.domain.model.ShortsCategory
import com.kangraemin.stash.ui.theme.StashTheme

private data class CategoryFilterItem(
    val label: String,
    val category: String?,
)

private val categoryFilterItems = listOf(
    CategoryFilterItem("전체", null),
) + ShortsCategory.entries.map { CategoryFilterItem(it.displayName, it.name) }

@Composable
fun CategoryFilterChips(
    selected: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categoryFilterItems.forEach { item ->
            FilterChip(
                selected = selected == item.category,
                onClick = { onSelected(item.category) },
                label = { Text(item.label) },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CategoryFilterChipsPreview() {
    StashTheme {
        CategoryFilterChips(
            selected = null,
            onSelected = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CategoryFilterChipsSelectedPreview() {
    StashTheme {
        CategoryFilterChips(
            selected = ShortsCategory.FOOD.name,
            onSelected = {},
        )
    }
}
