package com.heyassistant.ai.actions.navigation

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.heyassistant.ai.domain.model.ActionExecutionResult

class NavigationHandler(
    private val context: Context
) {
    fun searchWeb(query: String): ActionExecutionResult {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val fallbackBrowserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chosen = if (searchIntent.resolveActivity(context.packageManager) != null) {
            searchIntent
        } else {
            fallbackBrowserIntent
        }

        return runCatching {
            context.startActivity(chosen)
            ActionExecutionResult.Success(
                spokenMessage = "Searching the web for $query.",
                actionSummary = "Web search: $query"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("No browser or search app is available to search for $query.")
        }
    }

    fun openWebsite(url: String): ActionExecutionResult {
        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
        if (parsed == null || (scheme != "https" && scheme != "http")) {
            return ActionExecutionResult.Failure("That doesn't look like a valid website URL.")
        }

        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult.Success(
                spokenMessage = "Opening ${parsed.host ?: url}.",
                actionSummary = "Opened $url"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("No web browser found to open $url.")
        }
    }

    fun navigateTo(destination: String): ActionExecutionResult {
        val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(destination)}")
        val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (mapsIntent.resolveActivity(context.packageManager) != null) {
            return runCatching {
                context.startActivity(mapsIntent)
                ActionExecutionResult.Success(
                    spokenMessage = "Starting navigation to $destination.",
                    actionSummary = "Maps navigation: $destination"
                )
            }.getOrElse {
                ActionExecutionResult.Failure("Unable to launch maps navigation.")
            }
        }

        val browserMaps = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://maps.google.com/?q=${Uri.encode(destination)}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(browserMaps)
            ActionExecutionResult.Success(
                spokenMessage = "Opening directions to $destination in your browser.",
                actionSummary = "Directions: $destination"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("No maps or browser app is available for navigation.")
        }
    }
}
