package org.rider.night.ui.component.common.shimmers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun ActionCardShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(150.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Bone(
            Modifier.size(42.dp),
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(Modifier.height(2.dp))

        Bone(
            Modifier
                .fillMaxWidth(0.85f)
                .height(18.dp)
        )
        Bone(
            Modifier
                .fillMaxWidth(0.65f)
                .height(12.dp)
        )
    }
}

@Preview
@Composable
fun ActionCardShimmerPreview() {
    NightRiderTheme() {
        ActionCardShimmer()
    }
}