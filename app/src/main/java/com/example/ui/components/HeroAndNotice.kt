package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.MonBetThemeDefaults

@Composable
fun HeroBanner(
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_stadium)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(192.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.heroGradientStart)
            .testTag("hero_banner")
    ) {
        AsyncImage(
            model = R.drawable.img_hero_stadium,
            contentDescription = stringResource(R.string.cd_hero_stadium),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Rich directional scrim ensuring sharp legibility over stadium floodlights
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to colors.heroGradientStart.copy(alpha = 0.96f),
                        0.55f to colors.heroGradientStart.copy(alpha = 0.80f),
                        1.0f to colors.heroGradientEnd.copy(alpha = 0.35f)
                    )
                )
        )

        // Subtle lime glow accent line along bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(colors.accentLime, Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.accentLime.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, colors.accentLime.copy(alpha = 0.55f))
            ) {
                Text(
                    text = stringResource(R.string.hero_badge),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentLime,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.hero_title),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.92f)
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.hero_tagline),
                style = MaterialTheme.typography.titleSmall,
                color = colors.accentLime
            )
        }
    }
}

@Composable
fun TestModeNoticeCard(
    modifier: Modifier = Modifier
) {
    val colors = MonBetThemeDefaults.colors
    val noticeTitle = stringResource(R.string.notice_title)
    val noticeBody = stringResource(R.string.notice_body)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("test_mode_notice"),
        shape = RoundedCornerShape(12.dp),
        color = colors.noticeBg,
        border = BorderStroke(1.dp, colors.noticeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Science,
                contentDescription = stringResource(R.string.cd_notice_info),
                tint = colors.noticeText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(noticeTitle)
                    }
                    append(" ")
                    append(noticeBody)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.noticeText
            )
        }
    }
}
