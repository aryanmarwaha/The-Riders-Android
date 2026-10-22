package org.rider.night.ui.component.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.rider.night.R
import org.rider.night.ui.theme.NightRiderTheme


@Composable
fun ShortUserGreetingHeader(
    modifier: Modifier = Modifier,
    firstName: String,
    nameInitials: String,
    @StringRes greetingResId: Int,
    profileImg: String?,
    @DrawableRes fallbackProfileResId: Int = R.drawable.ic_launcher_background,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(greetingResId, firstName),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )

            Text(
                text = stringResource(R.string.own_the_night),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (profileImg != null) {
                AsyncImage(
                    model = profileImg,
                    contentDescription = null,
//                    contentDescription = stringResource(R.string.profile_picture),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Image(
                    painter = painterResource(fallbackProfileResId),
                    contentDescription = null,
//                    contentDescription = stringResource(R.string.profile_picture),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )

                Text(
                    text = nameInitials,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
        }
    }
}


@Preview
@Composable
fun ShortUserGreetingHeaderPreview() {
    NightRiderTheme() {
        ShortUserGreetingHeader(
            firstName = "Aryan",
            nameInitials = "AM",
            greetingResId = R.string.good_evening_x,
            profileImg = null,
            fallbackProfileResId = R.drawable.ic_launcher_background
        )
    }
}