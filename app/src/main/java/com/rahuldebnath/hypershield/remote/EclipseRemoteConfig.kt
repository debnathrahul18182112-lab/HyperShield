package com.rahuldebnath.hypershield.remote

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

enum class RemoteBannerType(val wireValue: String) {
    INFO("info"),
    WARNING("warning"),
    ERROR("error"),
    SUCCESS("success"),
    ;

    companion object {
        fun fromRaw(raw: String?): RemoteBannerType = when (raw?.trim()?.lowercase()) {
            "warning", "warn" -> WARNING
            "error", "danger", "critical", "alert" -> ERROR
            "success", "ok", "positive" -> SUCCESS
            else -> INFO
        }
    }
}

enum class DynamicModuleType(val wireValue: String) {
    URL("url"),
    INLINE_HTML("inline_html"),
    ;

    companion object {
        fun fromRaw(raw: String?, hasInlineHtml: Boolean): DynamicModuleType = when (raw?.trim()?.lowercase()) {
            "inline_html", "inlinehtml", "html" -> INLINE_HTML
            "url", "web", "webview", "link" -> URL
            else -> if (hasInlineHtml) INLINE_HTML else URL
        }
    }
}

data class EclipseRemoteBanner(
    val id: String,
    val enabled: Boolean,
    val type: RemoteBannerType,
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val actionUrl: String? = null,
    val dismissible: Boolean = true,
) {
    val dismissalKey: String
        get() = "$id|${type.wireValue}|$title|$message"

    val isRenderable: Boolean
        get() = enabled && (title.isNotBlank() || message.isNotBlank())
}

data class EclipseDynamicModule(
    val id: String,
    val title: String,
    val description: String,
    val enabled: Boolean,
    val type: DynamicModuleType,
    val url: String? = null,
    val inlineHtml: String? = null,
    val badge: String? = null,
) {
    val hasValidPayload: Boolean
        get() = when (type) {
            DynamicModuleType.URL -> EclipseRemoteParser.isSafeHttpUrl(url)
            DynamicModuleType.INLINE_HTML -> !inlineHtml.isNullOrBlank()
        }
}

data class EclipseRemoteConfig(
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = DEFAULT_MAINTENANCE_MESSAGE,
    val banner: EclipseRemoteBanner? = null,
    val featureFlags: Map<String, Boolean> = emptyMap(),
    val remoteVars: Map<String, String> = emptyMap(),
    val dynamicModules: List<EclipseDynamicModule> = emptyList(),
    val lastUpdatedMs: Long = 0L,
) {
    val enabledDynamicModules: List<EclipseDynamicModule>
        get() = dynamicModules.filter { it.enabled && it.hasValidPayload }

    fun isFeatureEnabled(key: String, default: Boolean = false): Boolean =
        featureFlags[key] ?: default

    fun getRemoteVar(key: String, default: String = ""): String =
        remoteVars[key] ?: default

    companion object {
        const val DEFAULT_MAINTENANCE_MESSAGE =
            "HyperShield is undergoing scheduled maintenance. Please check back shortly."
    }
}

object EclipseRemoteParser {

    fun isSafeHttpUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val trimmed = rawUrl.trim()
        return try {
            val uri = Uri.parse(trimmed)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host
            (scheme == "https" || scheme == "http") && !host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun parseAppConfig(
        rawJson: String,
        appId: String,
        updatedAtMs: Long = System.currentTimeMillis(),
    ): EclipseRemoteConfig? {
        if (rawJson.isBlank()) return null
        return try {
            val root = JSONObject(rawJson)
            val appsObj = root.optJSONObject("apps")
            val appObj = appsObj?.optJSONObject(appId) ?: return null

            val maintenanceMode = optBooleanFlexible(
                obj = appObj,
                keys = listOf("maintenanceMode", "maintenance_mode"),
                default = false,
            )
            val maintenanceMessage = optStringFlexible(
                obj = appObj,
                keys = listOf("maintenanceMessage", "maintenance_message"),
            ).ifBlank { EclipseRemoteConfig.DEFAULT_MAINTENANCE_MESSAGE }

            val banner = parseBanner(appObj.optJSONObject("banner"))
            val featureFlags = parseFeatureFlags(
                appObj.optJSONObject("featureFlags") ?: appObj.optJSONObject("feature_flags"),
            )
            val remoteVars = parseRemoteVars(
                appObj.optJSONObject("remoteVars") ?: appObj.optJSONObject("remote_vars"),
            )
            val dynamicModules = parseDynamicModules(
                appObj.optJSONArray("dynamicModules") ?: appObj.optJSONArray("dynamic_modules"),
            )

            EclipseRemoteConfig(
                maintenanceMode = maintenanceMode,
                maintenanceMessage = maintenanceMessage,
                banner = banner,
                featureFlags = featureFlags,
                remoteVars = remoteVars,
                dynamicModules = dynamicModules,
                lastUpdatedMs = updatedAtMs,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseBanner(obj: JSONObject?): EclipseRemoteBanner? {
        if (obj == null) return null
        val enabled = optBooleanFlexible(obj, listOf("enabled", "active", "visible"), default = false)
        val title = optStringFlexible(obj, listOf("title", "heading"))
        val message = optStringFlexible(obj, listOf("message", "body", "text"))
        if (title.isBlank() && message.isBlank()) return null

        val id = optStringFlexible(obj, listOf("id", "key")).ifBlank {
            "${title.hashCode()}_${message.hashCode()}"
        }
        val type = RemoteBannerType.fromRaw(optStringFlexible(obj, listOf("type", "severity", "level")))
        val actionLabel = optStringFlexible(obj, listOf("actionLabel", "action_label", "ctaLabel", "cta_label"))
            .takeIf { it.isNotBlank() }
        val rawActionUrl = optStringFlexible(obj, listOf("actionUrl", "action_url", "url", "link"))
            .takeIf { it.isNotBlank() }
        val safeActionUrl = rawActionUrl?.takeIf { isSafeHttpUrl(it) }
        val dismissible = optBooleanFlexible(obj, listOf("dismissible", "canDismiss", "can_dismiss"), default = true)

        return EclipseRemoteBanner(
            id = id,
            enabled = enabled,
            type = type,
            title = title,
            message = message,
            actionLabel = actionLabel,
            actionUrl = safeActionUrl,
            dismissible = dismissible,
        )
    }

    private fun parseFeatureFlags(obj: JSONObject?): Map<String, Boolean> {
        if (obj == null) return emptyMap()
        val result = LinkedHashMap<String, Boolean>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.isNullOrBlank() || obj.isNull(key)) continue
            val value = obj.opt(key)
            val parsed = when (value) {
                is Boolean -> value
                is Number -> value.toInt() != 0
                is String -> value.equals("true", ignoreCase = true) || value == "1"
                else -> false
            }
            result[key] = parsed
        }
        return result
    }

    private fun parseRemoteVars(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val result = LinkedHashMap<String, String>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.isNullOrBlank() || obj.isNull(key)) continue
            val value = obj.opt(key)?.toString() ?: continue
            result[key] = value
        }
        return result
    }

    private fun parseDynamicModules(array: JSONArray?): List<EclipseDynamicModule> {
        if (array == null || array.length() == 0) return emptyList()
        val result = ArrayList<EclipseDynamicModule>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val title = optStringFlexible(item, listOf("title", "name"))
            if (title.isBlank()) continue

            val id = optStringFlexible(item, listOf("id", "key", "slug")).ifBlank { "module_$i" }
            val description = optStringFlexible(item, listOf("description", "subtitle", "summary"))
            val enabled = optBooleanFlexible(item, listOf("enabled", "active"), default = true)
            val rawUrl = optStringFlexible(item, listOf("url", "webUrl", "web_url")).takeIf { it.isNotBlank() }
            val inlineHtml = optStringFlexible(item, listOf("inline_html", "inlineHtml", "html"))
                .takeIf { it.isNotBlank() }
            val type = DynamicModuleType.fromRaw(
                raw = optStringFlexible(item, listOf("type", "mode", "renderType", "render_type")),
                hasInlineHtml = inlineHtml != null && rawUrl == null,
            )
            val safeUrl = rawUrl?.takeIf { isSafeHttpUrl(it) }
            val badge = optStringFlexible(item, listOf("badge", "tag", "label")).takeIf { it.isNotBlank() }

            val module = EclipseDynamicModule(
                id = id,
                title = title,
                description = description,
                enabled = enabled,
                type = type,
                url = safeUrl,
                inlineHtml = inlineHtml,
                badge = badge,
            )
            if (module.hasValidPayload) {
                result.add(module)
            }
        }
        return result
    }

    private fun optStringFlexible(obj: JSONObject, keys: List<String>): String {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.optString(key, "").trim()
            if (value.isNotEmpty()) return value
        }
        return ""
    }

    private fun optBooleanFlexible(obj: JSONObject, keys: List<String>, default: Boolean): Boolean {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            return when (val raw = obj.opt(key)) {
                is Boolean -> raw
                is Number -> raw.toInt() != 0
                is String -> raw.equals("true", ignoreCase = true) || raw == "1"
                else -> default
            }
        }
        return default
    }
}
