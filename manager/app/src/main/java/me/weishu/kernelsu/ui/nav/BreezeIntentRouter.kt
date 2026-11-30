package me.weishu.kernelsu.ui.nav

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import kotlinx.coroutines.channels.ReceiveChannel
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.model.FlashIt
import me.weishu.kernelsu.data.service.DownloadService
import me.weishu.kernelsu.ksuApp

private const val SCHEME_KSU = "ksu"
private const val HOST_ACTION = "action"
private const val HOST_WEBUI = "webui"
private const val PARAM_ID = "id"
private const val PARAM_TOKEN = "token"

/** MIME types a file manager may report for a module zip; application/zip is only the common one. */
private val ZIP_MIME_TYPES =
    setOf("application/zip", "application/x-zip-compressed", "application/x-zip")

/**
 * Breeze's intent routing.
 *
 * Mirrors the upstream dispatcher's logic, which is private there, but pushes into Breeze's own
 * graph. The intent contract itself - `ksu://` deep links, zip handling, the download service
 * token - is upstream's and unchanged.
 *
 * Nothing here opens a dialog or an activity: both hosts arrive as callbacks, because the
 * composition root is the only layer allowed to know about screens.
 */
private sealed interface BreezePendingAction {
    data class InstallModule(
        val uri: Uri,
        val requiresConfirmation: Boolean,
    ) : BreezePendingAction

    data class ExecuteAction(val moduleId: String) : BreezePendingAction

    data class OpenWebUI(val uri: Uri) : BreezePendingAction
}

private sealed interface KsuDeepLink {
    data class Action(val moduleId: String) : KsuDeepLink
    data class WebUi(val moduleId: String) : KsuDeepLink
}

/**
 * Result of inspecting a data URI. A token failure is kept distinct from "not a deep link" so the
 * router can warn the user about a link that looked like `ksu://` but carried the wrong secret,
 * instead of silently dropping it the way an unrelated intent is dropped.
 */
private sealed interface DeepLinkParse {
    data class Valid(val link: KsuDeepLink) : DeepLinkParse
    data object TokenFailed : DeepLinkParse
    data object NotADeepLink : DeepLinkParse
}

private fun buildInternalWebUiUri(moduleId: String): Uri {
    return Uri.Builder()
        .scheme(SCHEME_KSU)
        .authority(HOST_WEBUI)
        .appendQueryParameter(PARAM_ID, moduleId)
        .build()
}

private fun parseValidatedDeepLink(uri: Uri?): DeepLinkParse {
    if (uri?.scheme != SCHEME_KSU) return DeepLinkParse.NotADeepLink

    val host = uri.host
    if (host != HOST_ACTION && host != HOST_WEBUI) return DeepLinkParse.NotADeepLink

    // Both hosts are token-gated. A missing or wrong token is a verification failure rather than
    // a malformed link, so it is reported to the user and still not routed.
    val token = uri.getQueryParameter(PARAM_TOKEN)?.takeIf { it.isNotBlank() }
        ?: return DeepLinkParse.TokenFailed
    if (token != ksuApp.settingsRepository.intentToken) return DeepLinkParse.TokenFailed

    val moduleId = uri.getQueryParameter(PARAM_ID)?.takeIf { it.isNotBlank() }
        ?: return DeepLinkParse.NotADeepLink

    return DeepLinkParse.Valid(
        when (host) {
            HOST_ACTION -> KsuDeepLink.Action(moduleId)
            else -> KsuDeepLink.WebUi(moduleId)
        }
    )
}

private sealed interface ResolvedIntent {
    data class Route(val action: BreezePendingAction) : ResolvedIntent
    data object TokenVerificationFailed : ResolvedIntent
    data object Ignore : ResolvedIntent
}

private fun resolveIntent(intent: Intent): ResolvedIntent {
    // DownloadService notification: install module
    if (intent.action == DownloadService.ACTION_INSTALL_MODULE) {
        val token = intent.getStringExtra(DownloadService.EXTRA_TOKEN)?.takeIf { it.isNotBlank() }
            ?: return ResolvedIntent.Ignore
        if (token != ksuApp.settingsRepository.intentToken) return ResolvedIntent.Ignore
        val uriString =
            intent.getStringExtra(DownloadService.EXTRA_MODULE_URI) ?: return ResolvedIntent.Ignore
        return ResolvedIntent.Route(
            BreezePendingAction.InstallModule(
                uri = uriString.toUri(),
                requiresConfirmation = true,
            )
        )
    }

    // File manager: open ZIP
    val viewUri = intent.data
    if (viewUri != null && viewUri.scheme == "content" && intent.type in ZIP_MIME_TYPES) {
        return ResolvedIntent.Route(
            BreezePendingAction.InstallModule(
                uri = viewUri,
                requiresConfirmation = true,
            )
        )
    }

    return when (val parsed = parseValidatedDeepLink(intent.data)) {
        is DeepLinkParse.Valid -> ResolvedIntent.Route(
            when (val link = parsed.link) {
                is KsuDeepLink.Action -> BreezePendingAction.ExecuteAction(link.moduleId)
                is KsuDeepLink.WebUi -> BreezePendingAction.OpenWebUI(buildInternalWebUiUri(link.moduleId))
            }
        )

        DeepLinkParse.TokenFailed -> ResolvedIntent.TokenVerificationFailed
        DeepLinkParse.NotADeepLink -> ResolvedIntent.Ignore
    }
}

/** Collects incoming [Intent]s and routes them. */
@SuppressLint("StringFormatInvalid")
@Composable
fun BreezeIntentRouter(
    intentChannel: ReceiveChannel<Intent>,
    onOpenWebUI: (Uri) -> Unit,
    onRequestInstallModule: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val navigator = LocalBreezeNavigator.current
    val isSafeMode = Natives.isSafeMode
    val isManager = Natives.isManager

    LaunchedEffect(intentChannel) {
        for (intent in intentChannel) {
            // A non-manager build is deliberately silent: the link itself verified fine, this
            // install simply cannot act on it, so a "verification failed" toast would mislead.
            if (!isManager) continue
            when (val resolved = resolveIntent(intent)) {
                is ResolvedIntent.TokenVerificationFailed -> {
                    Toast.makeText(
                        context,
                        resources.getString(R.string.deep_link_token_invalid),
                        Toast.LENGTH_SHORT
                    ).show()
                }

                is ResolvedIntent.Ignore -> Unit

                is ResolvedIntent.Route -> when (val action = resolved.action) {
                    is BreezePendingAction.InstallModule -> {
                        if (isSafeMode) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.safe_mode_module_disabled),
                                Toast.LENGTH_SHORT
                            ).show()
                            continue
                        }
                        if (action.requiresConfirmation) {
                            onRequestInstallModule(action.uri)
                        } else {
                            navigator.push(BreezeRoute.Flash(FlashIt.FlashModules(listOf(action.uri))))
                        }
                    }

                    is BreezePendingAction.ExecuteAction -> {
                        navigator.push(
                            BreezeRoute.ExecuteModuleAction(
                                action.moduleId,
                                fromShortcut = true
                            )
                        )
                    }

                    is BreezePendingAction.OpenWebUI -> onOpenWebUI(action.uri)
                }
            }
        }
    }
}
