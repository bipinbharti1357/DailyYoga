package com.example.dailyyoga.feature.splash

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object SplashTestTags {
    const val LOGO = "splash_logo"
}

/**
 * Same size as the system splash icon (Android 12+ draws an icon without a background at 288dp),
 * so the logo stays exactly where the system splash left it.
 */
private val LOGO_SIZE = 288.dp
private val LOGO_LIFT = 48.dp

@Composable
fun SplashScreen(
    onNavigate: (StartDestination) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    LaunchedEffect(uiState) {
        (uiState as? SplashUiState.Ready)?.let { currentOnNavigate(it.destination) }
    }
    LightSystemBarIcons()
    SplashContent()
}

/** The splash is dark in both themes, so the status and navigation bar icons go light while it shows. */
@Composable
private fun LightSystemBarIcons() {
    if (LocalInspectionMode.current) return
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatus = controller?.isAppearanceLightStatusBars
        val lightNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            lightStatus?.let { controller.isAppearanceLightStatusBars = it }
            lightNavigation?.let { controller.isAppearanceLightNavigationBars = it }
        }
    }
}

@Composable
fun SplashContent(modifier: Modifier = Modifier) {
    val lift = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { lift.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing)) }
        delay(250)
        textAlpha.animateTo(1f, tween(durationMillis = 500))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorResource(R.color.splash_background)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null, // the app name is right below it
            modifier = Modifier
                .size(LOGO_SIZE)
                .graphicsLayer { translationY = -LOGO_LIFT.toPx() * lift.value }
                .testTag(SplashTestTags.LOGO),
        )
        Column(
            modifier = Modifier
                .offset(y = 104.dp)
                .graphicsLayer {
                    alpha = textAlpha.value
                    translationY = 12.dp.toPx() * (1f - textAlpha.value)
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = colorResource(R.color.splash_title),
            )
            Text(
                stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = colorResource(R.color.splash_tagline),
            )
        }
    }
}

@Preview(showSystemUi = true)
@Composable
private fun SplashPreview() = DailyYogaTheme { SplashContent() }
