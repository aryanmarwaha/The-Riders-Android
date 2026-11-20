package com.theriders.ui.pages.bottomNavPage.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.R
import com.theriders.ui.theme.TheRidersTheme

/** Placeholder for tabs that have no content yet (Home, until it gets its own feed). */
@Composable
fun ComingSoonTab(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(R.string.rides_coming_soon),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Preview(widthDp = 390, heightDp = 400)
@Composable
private fun ComingSoonTabPreview() {
    TheRidersTheme { ComingSoonTab() }
}
