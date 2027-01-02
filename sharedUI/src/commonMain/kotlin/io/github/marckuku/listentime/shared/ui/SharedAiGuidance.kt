package io.github.marckuku.listentime.shared.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.marckuku.listentime.core.ai.AiConfig
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.ai_required_go_configure
import io.github.marckuku.listentime.shared.generated.resources.ai_required_go_settings
import io.github.marckuku.listentime.shared.generated.resources.ai_required_msg_disabled
import io.github.marckuku.listentime.shared.generated.resources.ai_required_msg_feature_off
import io.github.marckuku.listentime.shared.generated.resources.ai_required_msg_unconfigured
import io.github.marckuku.listentime.shared.generated.resources.ai_required_title_disabled
import io.github.marckuku.listentime.shared.generated.resources.ai_required_title_feature_off
import io.github.marckuku.listentime.shared.generated.resources.ai_required_title_unconfigured
import org.jetbrains.compose.resources.stringResource

/**
 * Global callback provided by the host root (Desktop / iOS / Android SharedUI) to jump directly to
 * the Smart Service (AI) settings page from any screen, player overlay, reader, or dialog.
 * Mirrors Android `LocalOpenAiSettings` 1:1.
 */
val LocalSharedOpenAiSettings = staticCompositionLocalOf<(() -> Unit)?> { null }

enum class SharedAiRequirementReason {
    Unconfigured,
    Disabled,
    FeatureDisabled,
}

/**
 * Returns `null` when AI (and optional per-feature toggle [featureEnabled]) is ready to run,
 * or the concrete [SharedAiRequirementReason] to present in [SharedAiRequiredDialog].
 */
fun sharedAiRequirementReason(
    config: AiConfig?,
    featureEnabled: Boolean = true,
): SharedAiRequirementReason? = when {
    config == null || !config.hasValidConnection -> SharedAiRequirementReason.Unconfigured
    !config.enabled -> SharedAiRequirementReason.Disabled
    !featureEnabled -> SharedAiRequirementReason.FeatureDisabled
    else -> null
}

/**
 * Unified guidance dialog shown when the user taps an AI feature entry while AI is unconfigured,
 * globally disabled, or its feature toggle is turned off. Mirrors Android `AiRequiredDialog` 1:1.
 */
@Composable
fun SharedAiRequiredDialog(
    reason: SharedAiRequirementReason,
    featureName: String,
    onDismiss: () -> Unit,
    onBeforeNavigate: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = LocalSharedOpenAiSettings.current,
) {
    val titleRes = when (reason) {
        SharedAiRequirementReason.Unconfigured -> Res.string.ai_required_title_unconfigured
        SharedAiRequirementReason.Disabled -> Res.string.ai_required_title_disabled
        SharedAiRequirementReason.FeatureDisabled -> Res.string.ai_required_title_feature_off
    }
    val message = when (reason) {
        SharedAiRequirementReason.Unconfigured -> stringResource(Res.string.ai_required_msg_unconfigured, featureName)
        SharedAiRequirementReason.Disabled -> stringResource(Res.string.ai_required_msg_disabled, featureName)
        SharedAiRequirementReason.FeatureDisabled -> stringResource(Res.string.ai_required_msg_feature_off, featureName)
    }
    val confirmRes = when (reason) {
        SharedAiRequirementReason.Unconfigured -> Res.string.ai_required_go_configure
        SharedAiRequirementReason.Disabled, SharedAiRequirementReason.FeatureDisabled -> Res.string.ai_required_go_settings
    }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = { Text(message) },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(confirmRes),
                primary = true,
                enabled = onOpenSettings != null,
                onClick = {
                    onDismiss()
                    onBeforeNavigate?.invoke()
                    onOpenSettings?.invoke()
                },
            )
        },
    )
}
