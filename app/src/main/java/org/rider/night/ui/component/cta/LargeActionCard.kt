package org.rider.night.ui.component.cta

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.R
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun LargeActionCard(
    modifier: Modifier = Modifier,
    @DrawableRes iconResId: Int,
    isPrimary: Boolean = false,
    @StringRes labelResId: Int,
    @StringRes descriptionResId: Int,
    onClick: () -> Unit,
) {
    val backgroundColor =
        if (isPrimary) {
            MaterialTheme.colorScheme.primaryContainer
        } else MaterialTheme.colorScheme.surfaceContainer

    val titleColor =
        if (isPrimary) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.secondary
        }

    val descriptionColor = if (isPrimary) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    val iconTint =
        if (isPrimary) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.primary
        }

    val iconBackground =
        if (isPrimary) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(backgroundColor)
            .then(
                if (!isPrimary) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(22.dp)
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        ActionableIcon(
            shape = RoundedCornerShape(12.dp),
            contentPadding = 12.dp,
            tint = iconTint,
            icon = iconResId,
            backgroundColor = iconBackground,
            borderStrokeWidth = 0.dp,
        ) {}

        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(labelResId),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
            )

            Text(
                text = stringResource(descriptionResId),
                style = MaterialTheme.typography.bodySmall,
                color = descriptionColor,
            )
        }
    }
}


@Preview
@Composable
fun LargeActionCardPreview(
) {
    NightRiderTheme() {
        LargeActionCard(
            iconResId = R.drawable.ic_maps,
            isPrimary = false,
            labelResId = R.string.create_a_ride,
            descriptionResId = R.string.lead_the_way,
            onClick = {}
        )
    }
}

@Preview
@Composable
fun LargeActionCardPreview2(
) {
    NightRiderTheme() {
        LargeActionCard(
            iconResId = R.drawable.ic_plus,
            isPrimary = true,
            labelResId = R.string.create_a_ride,
            descriptionResId = R.string.lead_the_way,
            onClick = {}
        )
    }
}
