package com.example.dailyyoga.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import kotlinx.coroutines.launch

private data class OnboardingPage(val icon: ImageVector, @StringRes val title: Int, @StringRes val body: Int)

private val InfoPages = listOf(
    OnboardingPage(Icons.Outlined.SelfImprovement, R.string.onboarding_title_1, R.string.onboarding_body_1),
    OnboardingPage(Icons.Outlined.Timer, R.string.onboarding_title_2, R.string.onboarding_body_2),
    OnboardingPage(Icons.Outlined.CalendarMonth, R.string.onboarding_title_3, R.string.onboarding_body_3),
)

object OnboardingTestTags {
    const val NEXT = "onboarding_next"
    const val FINISH = "onboarding_finish"
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) currentOnFinished()
    }
    OnboardingContent(
        uiState = uiState,
        onSelectGoal = viewModel::selectGoal,
        onFinish = viewModel::completeOnboarding,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingContent(
    uiState: OnboardingUiState,
    onSelectGoal: (Int) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageCount = InfoPages.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pageCount - 1

    Column(modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            if (page < InfoPages.size) {
                val info = InfoPages[page]
                PageLayout(info.icon, stringResource(info.title), stringResource(info.body))
            } else {
                PageLayout(
                    Icons.Outlined.Flag,
                    stringResource(R.string.onboarding_goal_title),
                    stringResource(R.string.onboarding_goal_body),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        uiState.goalOptions.forEach { minutes ->
                            FilterChip(
                                selected = minutes == uiState.selectedGoalMinutes,
                                onClick = { onSelectGoal(minutes) },
                                label = { Text(stringResource(R.string.minutes_short, minutes)) },
                            )
                        }
                    }
                }
            }
        }

        if (uiState.errorMessage != null) {
            Text(
                uiState.errorMessage,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PagerIndicator(pageCount, pagerState.currentPage)
            Spacer(Modifier.weight(1f))
            if (isLastPage) {
                Button(
                    onClick = onFinish,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.testTag(OnboardingTestTags.FINISH),
                ) { Text(stringResource(R.string.onboarding_get_started)) }
            } else {
                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(pageCount - 1) } }) {
                    Text(stringResource(R.string.action_skip))
                }
                Button(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                    modifier = Modifier.testTag(OnboardingTestTags.NEXT),
                ) { Text(stringResource(R.string.action_next)) }
            }
        }
    }
}

@Composable
private fun PageLayout(
    icon: ImageVector,
    title: String,
    body: String,
    extra: @Composable (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(160.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(88.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        extra?.invoke()
    }
}

@Composable
private fun PagerIndicator(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            val color = if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.size(if (index == current) 10.dp else 8.dp).clip(CircleShape).background(color))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreview() = DailyYogaTheme {
    OnboardingContent(OnboardingUiState(), onSelectGoal = {}, onFinish = {})
}
