package com.theriders.ui.pages.exploreRides.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.ObsidianBlack

private val ChipInk = Color(0xFFC9D0DA)

/**
 * Pill chip used across Explore routes: filled cyan when [selected]. [dropdown] adds a chevron (it opens the sheet).
 * 48dp touch target around a 36dp pill.
 */
@Composable
fun ExploreChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Checkbox,
    dropdown: Boolean = false,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .selectable(selected = selected, role = role, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(36.dp)
                .clip(shape)
                .background(if (selected) ElectricCyan else Color.Transparent)
                .border(1.dp, if (selected) ElectricCyan else GraphiteSlate, shape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (selected) ObsidianBlack else ChipInk,
                maxLines = 1,
            )
            if (dropdown) {
                Icon(
                    painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = if (selected) ObsidianBlack else ChipInk,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
