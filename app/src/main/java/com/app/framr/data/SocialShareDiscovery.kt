package com.app.framr.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CuratedSocialApp(
    val displayName: String,
    val priority: Int,
    val packages: Set<String>
) {
    QUICK_SHARE(
        displayName = "Quick Share",
        priority = 0,
        packages = setOf("com.google.android.gms", "com.samsung.android.app.sharelive")
    ),
    WHATSAPP(
        displayName = "WhatsApp",
        priority = 1,
        packages = setOf("com.whatsapp")
    ),
    WHATSAPP_BUSINESS(
        displayName = "WA Business",
        priority = 2,
        packages = setOf("com.whatsapp.w4b")
    ),
    TELEGRAM(
        displayName = "Telegram",
        priority = 3,
        packages = setOf(
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.thunderdog.challegram",
            "tw.nekomimi.nekogram"
        )
    ),
    INSTAGRAM(
        displayName = "Instagram",
        priority = 4,
        packages = setOf("com.instagram.android")
    ),
    TIKTOK(
        displayName = "TikTok",
        priority = 5,
        packages = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
    ),
    FACEBOOK(
        displayName = "Facebook",
        priority = 6,
        packages = setOf("com.facebook.katana", "com.facebook.lite")
    ),
    MESSENGER(
        displayName = "Messenger",
        priority = 7,
        packages = setOf("com.facebook.orca", "com.facebook.mlite")
    ),
    X(
        displayName = "X",
        priority = 8,
        packages = setOf("com.twitter.android")
    ),
    THREADS(
        displayName = "Threads",
        priority = 9,
        packages = setOf("com.instagram.barcelona")
    ),
    DISCORD(
        displayName = "Discord",
        priority = 10,
        packages = setOf("com.discord")
    ),
    YOUTUBE(
        displayName = "YouTube",
        priority = 11,
        packages = setOf("com.google.android.youtube")
    ),
    SNAPCHAT(
        displayName = "Snapchat",
        priority = 12,
        packages = setOf("com.snapchat.android")
    ),
    LINE(
        displayName = "LINE",
        priority = 13,
        packages = setOf("jp.naver.line.android")
    ),
    PINTEREST(
        displayName = "Pinterest",
        priority = 14,
        packages = setOf("com.pinterest")
    ),
    GMAIL(
        displayName = "Gmail",
        priority = 15,
        packages = setOf("com.google.android.gm")
    ),
    MESSAGES(
        displayName = "Pesan",
        priority = 16,
        packages = setOf(
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.samsung.android.messaging"
        )
    ),
    GOOGLE_DRIVE(
        displayName = "Drive",
        priority = 17,
        packages = setOf("com.google.android.apps.docs")
    ),
    REDDIT(
        displayName = "Reddit",
        priority = 18,
        packages = setOf("com.reddit.frontpage")
    )
}

data class DiscoveredShareTarget(
    val app: CuratedSocialApp,
    val label: String,
    val packageName: String,
    val activityName: String
)

/**
 * Discovers Quick Share and installed social/messaging apps on the user's Android device
 * using PackageManager.queryIntentActivities + <queries> (zero runtime permissions required).
 */
object SocialShareDiscovery {

    private const val PREFS_NAME = "framr_share_usage_v1"
    private const val CACHE_TTL_MS = 90_000L

    private data class CacheEntry(
        val targets: List<DiscoveredShareTarget>,
        val savedAtMs: Long
    )

    private val memoryCache = java.util.concurrent.ConcurrentHashMap<String, CacheEntry>()

    private fun cacheKey(isMultiple: Boolean, hasVideo: Boolean, hasImage: Boolean): String =
        "${if (isMultiple) 'M' else 'S'}_${if (hasVideo) 'V' else '-'}_${if (hasImage) 'I' else '-'}"

    fun recordUsage(context: Context, app: CuratedSocialApp) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val countKey = "cnt_${app.name}"
        val timeKey = "ts_${app.name}"
        val nextCount = prefs.getInt(countKey, 0) + 1
        prefs.edit()
            .putInt(countKey, nextCount)
            .putLong(timeKey, System.currentTimeMillis())
            .apply()
    }

    fun sortTargetsByUsage(
        context: Context,
        targets: List<DiscoveredShareTarget>
    ): List<DiscoveredShareTarget> {
        if (targets.size <= 1) return targets
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return targets.sortedWith(
            compareByDescending<DiscoveredShareTarget> { prefs.getInt("cnt_${it.app.name}", 0) }
                .thenByDescending { prefs.getLong("ts_${it.app.name}", 0L) }
                .thenBy { it.app.priority }
        )
    }

    fun getCachedTargets(
        context: Context,
        isMultiple: Boolean,
        hasVideo: Boolean,
        hasImage: Boolean
    ): List<DiscoveredShareTarget> {
        val entry = memoryCache[cacheKey(isMultiple, hasVideo, hasImage)]
            ?: memoryCache[cacheKey(false, false, true)]
            ?: return emptyList()
        return sortTargetsByUsage(context, entry.targets)
    }

    suspend fun prewarm(context: Context) {
        discoverInstalledTargets(context, isMultiple = false, hasVideo = false, hasImage = true)
    }

    suspend fun discoverInstalledTargets(
        context: Context,
        isMultiple: Boolean,
        hasVideo: Boolean,
        hasImage: Boolean
    ): List<DiscoveredShareTarget> = withContext(Dispatchers.IO) {
        val key = cacheKey(isMultiple, hasVideo, hasImage)
        val cached = memoryCache[key]
        if (cached != null && (System.currentTimeMillis() - cached.savedAtMs) < CACHE_TTL_MS) {
            return@withContext sortTargetsByUsage(context, cached.targets)
        }
        val pm = context.packageManager
        val action = if (isMultiple) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
        val mimeCandidates = buildList {
            if (hasImage && hasVideo) {
                add("*/*")
                add("image/*")
                add("video/*")
            } else if (hasVideo) {
                add("video/*")
                add("*/*")
            } else {
                add("image/*")
                add("*/*")
            }
        }

        val allResolved = mutableListOf<ResolveInfo>()
        for (mime in mimeCandidates) {
            val intent = Intent(action).apply { type = mime }
            val list = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        intent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                }
            }.getOrDefault(emptyList())
            allResolved.addAll(list)
        }

        val matchedByApp = LinkedHashMap<CuratedSocialApp, DiscoveredShareTarget>()

        for (ri in allResolved) {
            val ai = ri.activityInfo ?: continue
            if (!ai.exported) continue
            val pkg = ai.packageName ?: continue
            val cls = ai.name ?: continue
            if (pkg == context.packageName) continue

            // Special matching for Google Play Services Quick Share / Samsung Quick Share
            if (pkg == "com.google.android.gms" || pkg == "com.samsung.android.app.sharelive") {
                val clsLower = cls.lowercase()
                val labelStr = runCatching { ri.loadLabel(pm).toString() }.getOrDefault("")
                val labelLower = labelStr.lowercase()
                val isQuickShare = pkg == "com.samsung.android.app.sharelive" ||
                    clsLower.contains("nearby.sharing") ||
                    clsLower.contains("sharesheet") ||
                    labelLower.contains("quick share") ||
                    labelLower.contains("berbagi langsung") ||
                    labelLower.contains("nearby share")
                if (isQuickShare && !matchedByApp.containsKey(CuratedSocialApp.QUICK_SHARE)) {
                    matchedByApp[CuratedSocialApp.QUICK_SHARE] = DiscoveredShareTarget(
                        app = CuratedSocialApp.QUICK_SHARE,
                        label = "Quick Share",
                        packageName = pkg,
                        activityName = cls
                    )
                }
                continue
            }

            val curated = CuratedSocialApp.entries.firstOrNull { app ->
                app != CuratedSocialApp.QUICK_SHARE && pkg in app.packages
            } ?: continue

            val existing = matchedByApp[curated]
            if (existing == null || isPreferredActivityFor(curated, cls, existing.activityName)) {
                matchedByApp[curated] = DiscoveredShareTarget(
                    app = curated,
                    label = curated.displayName,
                    packageName = pkg,
                    activityName = cls
                )
            }
        }

        val raw = matchedByApp.values.sortedBy { it.app.priority }
        memoryCache[key] = CacheEntry(raw, System.currentTimeMillis())
        sortTargetsByUsage(context, raw)
    }

    /**
     * When an app registers multiple share activities (e.g., Instagram Feed vs Stories vs Direct),
     * prefer the primary share / chat / feed entry so tapping feels clean and predictable.
     */
    private fun isPreferredActivityFor(
        app: CuratedSocialApp,
        candidateCls: String,
        currentCls: String
    ): Boolean {
        val cand = candidateCls.lowercase()
        val cur = currentCls.lowercase()
        return when (app) {
            CuratedSocialApp.INSTAGRAM -> {
                val candScore = when {
                    cand.contains("direct") -> 3
                    cand.contains("sharehandler") || cand.contains("feed") -> 2
                    else -> 1
                }
                val curScore = when {
                    cur.contains("direct") -> 3
                    cur.contains("sharehandler") || cur.contains("feed") -> 2
                    else -> 1
                }
                candScore > curScore
            }
            CuratedSocialApp.WHATSAPP, CuratedSocialApp.WHATSAPP_BUSINESS -> {
                cand.contains("contactpicker") && !cur.contains("contactpicker")
            }
            CuratedSocialApp.FACEBOOK -> {
                cand.contains("composer") && !cur.contains("composer")
            }
            else -> false
        }
    }
}
