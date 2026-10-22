package org.rider.night.ui.component.common.shimmers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun HomeGreetingHeaderShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Bone(
                    Modifier
                        .width(135.dp)
                        .height(14.dp)
                )
                Bone(
                    Modifier
                        .width(220.dp)
                        .height(34.dp)
                )
            }

            Bone(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
            )
        }

        Spacer(Modifier.height(28.dp))

        // Primary action cards
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ActionCardShimmer(Modifier.weight(1f))
            ActionCardShimmer(Modifier.weight(1f))
        }
    }
}

@Preview
@Composable
fun HomeGreetingHeaderShimmerPreview() {
    NightRiderTheme() {
        HomeGreetingHeaderShimmer()
    }
}