package org.rider.night.ui.component.common.shimmers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.rider.night.ui.theme.NightRiderTheme

@Composable
fun HomeTabShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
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

        Spacer(Modifier.height(36.dp))

        // Up next section
        Bone(
            Modifier
                .width(70.dp)
                .height(10.dp)
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Bone(
                Modifier
                    .width(155.dp)
                    .height(26.dp)
            )
            Bone(
                Modifier
                    .width(42.dp)
                    .height(14.dp)
            )
        }

        Spacer(Modifier.height(22.dp))

        // Featured ride
        FeaturedRideShimmer()

        Spacer(Modifier.height(36.dp))

        // Popular routes
        Bone(
            Modifier
                .width(75.dp)
                .height(10.dp)
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Bone(
                Modifier
                    .width(165.dp)
                    .height(26.dp)
            )
            Bone(
                Modifier
                    .width(50.dp)
                    .height(14.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RouteCardShimmer(Modifier.weight(1f))
            RouteCardShimmer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(30.dp))

        // Safety banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    CardBackground,
                    RoundedCornerShape(18.dp),
                )
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Bone(
                Modifier.size(26.dp),
                shape = RoundedCornerShape(8.dp),
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Bone(
                    Modifier
                        .width(180.dp)
                        .height(14.dp)
                )
                Bone(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                )
            }
        }
    }
}

private val CardBackground = Color(0xFF15191F)

@Composable
private fun ActionCardShimmer(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(150.dp)
            .background(CardBackground, RoundedCornerShape(22.dp))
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

@Composable
private fun FeaturedRideShimmer() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(26.dp))
            .padding(16.dp),
    ) {
        // Ride image placeholder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Bone(
                Modifier
                    .fillMaxSize(),
                shape = RoundedCornerShape(18.dp),
            )
        }

        Spacer(Modifier.height(18.dp))

        Bone(
            Modifier
                .width(145.dp)
                .height(12.dp)
        )
        Spacer(Modifier.height(12.dp))
        Bone(
            Modifier
                .width(210.dp)
                .height(26.dp)
        )
        Spacer(Modifier.height(12.dp))
        Bone(
            Modifier
                .width(175.dp)
                .height(14.dp)
        )

        Spacer(Modifier.height(24.dp))

        Bone(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Bone(
                Modifier
                    .width(65.dp)
                    .height(14.dp)
            )
            Bone(
                Modifier
                    .width(70.dp)
                    .height(14.dp)
            )
            Bone(
                Modifier
                    .width(85.dp)
                    .height(14.dp)
            )
        }

        Spacer(Modifier.height(18.dp))
        Bone(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
        )
        Spacer(Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(4) {
                Bone(
                    Modifier.size(28.dp),
                    shape = CircleShape,
                )
            }

            Spacer(Modifier.width(4.dp))
            Bone(
                Modifier
                    .width(115.dp)
                    .height(14.dp),
            )
        }
    }
}

@Composable
private fun RouteCardShimmer(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(112.dp)
            .background(CardBackground, RoundedCornerShape(20.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Bone(
            Modifier
                .size(82.dp)
                .background(Color.Transparent),
            shape = RoundedCornerShape(12.dp),
        )

        Column(
            modifier = Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Bone(
                Modifier
                    .width(70.dp)
                    .height(9.dp)
            )
            Bone(
                Modifier
                    .width(95.dp)
                    .height(14.dp)
            )
            Bone(
                Modifier
                    .width(75.dp)
                    .height(11.dp)
            )
        }
    }
}


@Preview
@Composable
fun HomeTabShimmerPreview() {
    NightRiderTheme() {
        HomeTabShimmer()
    }
}