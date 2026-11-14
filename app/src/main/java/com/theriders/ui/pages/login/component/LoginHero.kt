package com.theriders.ui.pages.login.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import com.theriders.R
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.DeepViolet
import com.theriders.ui.theme.contants.ElectricViolet
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.LogoTextTextStyle
import com.theriders.ui.theme.contants.NightIndigo
import com.theriders.ui.theme.contants.RoyalViolet
import com.theriders.ui.theme.contants.SteelGray
import com.theriders.ui.theme.contants.fontFamily
import com.theriders.ui.preview.PreviewSamples
import androidx.compose.foundation.layout.Arrangement

/** Purple hero at the top of the identifier screen: brand bar, Skip, and the three map pins. */
@Composable
fun LoginHero(
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier
) {
    val heroImages = remember {
        listOf(
            "https://res.cloudinary.com/dtw4srjan/image/upload/v1793478210/bikers_club.png",
            "https://res.cloudinary.com/dtw4srjan/image/upload/v1793481557/unnamed.png",
            "https://res.cloudinary.com/dtw4srjan/image/upload/v1793481456/bikes_club.png"
        )
    }

    var currentImageIndex by remember {
        mutableIntStateOf(0)
    }
    val imageScale = remember {
        Animatable(1f)
    }

    val context = LocalContext.current
    val imageLoader = context.imageLoader

    // Prefetch the next image immediately.
    LaunchedEffect(currentImageIndex) {
        val nextIndex = (currentImageIndex + 1) % heroImages.size
        imageScale.snapTo(0.8f)

        imageLoader.enqueue(
            ImageRequest.Builder(context)
                .data(heroImages[nextIndex])
                .build()
        )

        imageScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 10_000,
                easing = LinearEasing
            )
        )
        currentImageIndex = nextIndex
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(NightIndigo, Color(0xFF1B1235), DeepViolet))
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.58f)
            val radius = size.width * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RoyalViolet.copy(alpha = 0.45f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }

        AsyncImage(
            model = heroImages[currentImageIndex],
            contentDescription = null,
            modifier = imageModifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = imageScale.value
                    scaleY = imageScale.value
                },
            alignment = Alignment.Center
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = 0.dp, y = (-24).dp)
                .padding(bottom = 24.dp)
        ) {
            heroImages.forEachIndexed { index, _ ->
                key(index) {
                    Spacer(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (index == currentImageIndex) {
                                    Color.White
                                } else {
                                    Color(0x6753AEFF)
                                },
                                shape = CircleShape
                            )
                    )

                    Spacer(Modifier.width(8.dp))
                }
            }
        }
    }
}

@Composable
fun LoginTopBar(onSkip: () -> Unit, skipEnabled: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_launcher_background),
                contentDescription = null,
                tint = null,
                modifier = Modifier.fillMaxSize()
            )
            Icon(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                tint = IceWhite,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.2f),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = stringResource(R.string.the_riders),
                style = LogoTextTextStyle.copy(fontSize = 20.sp),
                color = IceWhite,
            )
            Text(
                text = stringResource(R.string.login_brand_caption),
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                color = SteelGray,
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.login_skip),
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = IceWhite,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(enabled = skipEnabled, onClick = onSkip)
                .padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun PinCluster(modifier: Modifier = Modifier) {
    Box(modifier.height(176.dp), contentAlignment = Alignment.TopCenter) {
        GlowRing(
            Modifier
                .align(Alignment.BottomCenter)
                .width(280.dp)
                .height(28.dp)
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MapPin(size = 56.dp, icon = R.drawable.ic_map_outline, iconSize = 22.dp)
            Spacer(Modifier.width(40.dp))
            MapPin(
                size = 104.dp,
                icon = R.drawable.ic_route,
                iconSize = 38.dp,
                showInnerRing = true
            )
            Spacer(Modifier.width(40.dp))
            MapPin(size = 56.dp, icon = R.drawable.ic_users_outline, iconSize = 22.dp)
        }
    }
}

/** Teardrop pin whose tip points left: a square with one sharp corner, rotated 45°. */
@Composable
private fun MapPin(
    size: Dp,
    @DrawableRes icon: Int,
    iconSize: Dp,
    showInnerRing: Boolean = false,
) {
    val pinShape = RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomEndPercent = 50,
        bottomStartPercent = 0,
    )
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = 45f }
                .shadow(
                    elevation = size * 0.28f,
                    shape = pinShape,
                    ambientColor = RoyalViolet,
                    spotColor = ElectricViolet,
                )
                // Gradient runs top-left → bottom-right locally = top → bottom once rotated.
                .background(Brush.linearGradient(listOf(ElectricViolet, RoyalViolet)), pinShape)
        )
        if (showInnerRing) {
            Box(
                Modifier
                    .fillMaxSize(0.78f)
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            )
        }
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = IceWhite,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun GlowRing(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawOval(color = RoyalViolet.copy(alpha = 0.12f))
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, ElectricViolet.copy(alpha = 0.85f), Color.Transparent)
            ),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

@Preview
@Composable
private fun LoginHeroPreview() {
    TheRidersTheme {
        Box(Modifier.fillMaxSize()) { LoginHero(modifier = Modifier.height(200.dp)) }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun LoginTopBarPreview() {
    TheRidersTheme {
        Column(
            Modifier.padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LoginTopBar(onSkip = {}, skipEnabled = true)
            LoginTopBar(onSkip = {}, skipEnabled = false)
        }
    }
}
