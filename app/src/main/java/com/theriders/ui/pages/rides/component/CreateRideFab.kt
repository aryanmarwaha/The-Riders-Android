package com.theriders.ui.pages.rides.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.theriders.R
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.ObsidianBlack

/** Floating "Create ride" on the Rides tab; [expanded] shows the label, otherwise just "+". */
@Composable
fun CreateRideFab(expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.create_a_ride)
    ExtendedFloatingActionButton(
        text = {
            Text(
                stringResource(R.string.rides_create_ride_fab),
                fontWeight = FontWeight.SemiBold
            )
        },
        icon = {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        },
        onClick = onClick,
        expanded = expanded,
        shape = RoundedCornerShape(18.dp),
        containerColor = ElectricCyan,
        contentColor = ObsidianBlack,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 8.dp
        ),
        modifier = modifier.semantics { contentDescription = description },
    )
}

/**
 * True near the top of the list or while scrolling up; false while scrolling down. Drives [CreateRideFab]'s label.
 */
@Composable
fun LazyListState.rememberFabExpanded(): Boolean {
    val state = this
    var expanded by remember(state) { mutableStateOf(true) }
    LaunchedEffect(state) {
        var lastIndex = state.firstVisibleItemIndex
        var lastOffset = state.firstVisibleItemScrollOffset
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                expanded = when {
                    index == 0 && offset < TOP_THRESHOLD_PX -> true
                    index < lastIndex || (index == lastIndex && offset < lastOffset) -> true
                    index > lastIndex || (index == lastIndex && offset > lastOffset) -> false
                    else -> expanded
                }
                lastIndex = index
                lastOffset = offset
            }
    }
    return expanded
}

private const val TOP_THRESHOLD_PX = 48

@Preview
@Composable
private fun CreateRideFabPreview() {
    TheRidersTheme {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CreateRideFab(expanded = true, onClick = {})
            CreateRideFab(expanded = false, onClick = {})
        }
    }
}
