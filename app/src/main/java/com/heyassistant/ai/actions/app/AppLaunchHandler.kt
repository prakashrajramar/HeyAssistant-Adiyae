package com.heyassistant.ai.actions.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.heyassistant.ai.domain.model.ActionExecutionResult
import java.util.Locale

class AppLaunchHandler(
    private val context: Context
) {
    fun launchApp(appNameQuery: String): ActionExecutionResult {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val normalizedQuery = appNameQuery.trim().lowercase(Locale.ROOT)
        if (normalizedQuery.isEmpty()) {
            return ActionExecutionResult.Failure("Tell me which app you'd like to open.")
        }

        val exactMatch = resolveInfos.firstOrNull { info ->
            info.loadLabel(pm).toString().trim().lowercase(Locale.ROOT) == normalizedQuery
        }
        val containsMatch = exactMatch ?: resolveInfos.firstOrNull { info ->
            info.loadLabel(pm).toString().trim().lowercase(Locale.ROOT).contains(normalizedQuery)
        }

        if (containsMatch == null) {
            return ActionExecutionResult.Failure(
                "I couldn't find an installed app matching \"$appNameQuery\"."
            )
        }

        val packageName = containsMatch.activityInfo.packageName
        val appLabel = containsMatch.loadLabel(pm).toString()
        val launchIntent = pm.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return ActionExecutionResult.Failure("Unable to launch $appLabel.")

        return runCatching {
            context.startActivity(launchIntent)
            ActionExecutionResult.Success(
                spokenMessage = "Opening $appLabel.",
                actionSummary = "Opened $appLabel"
            )
        }.getOrElse { error ->
            ActionExecutionResult.Failure("Failed to open $appLabel: ${error.message}")
        }
    }
}
