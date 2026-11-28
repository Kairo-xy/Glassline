package app.glassline.core.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import app.glassline.core.model.AppCategory
import app.glassline.core.model.AppEntry
import app.glassline.core.model.AppKey
import app.glassline.core.model.AppOverride
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val packageManager = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _removedPackages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val removedPackages: SharedFlow<String> = _removedPackages.asSharedFlow()

    private val _changedPackages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val changedPackages: SharedFlow<String> = _changedPackages.asSharedFlow()

    @Volatile private var latestHiddenKeys: Set<String> = emptySet()
    @Volatile private var latestOverrides: Map<String, AppCategory> = emptyMap()
    @Volatile private var latestCustomCategoryAssignments: Map<String, String> = emptyMap()
    @Volatile private var latestAppOverrides: Map<String, AppOverride> = emptyMap()
    @Volatile private var refreshJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            if (!packageName.isNullOrBlank()) {
                _removedPackages.tryEmit(packageName)
                _changedPackages.tryEmit(packageName)
            }
            refresh()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            if (!packageName.isNullOrBlank()) _changedPackages.tryEmit(packageName)
            refresh()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            if (!packageName.isNullOrBlank()) _changedPackages.tryEmit(packageName)
            refresh()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            packageNames?.forEach { _changedPackages.tryEmit(it) }
            refresh()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            if (!replacing) {
                packageNames?.forEach { _removedPackages.tryEmit(it) }
            }
            refresh()
        }
    }

    init {
        runCatching { launcherApps.registerCallback(callback) }
        refresh()
    }

    fun updateFilters(
        hiddenKeys: Set<String>,
        overrides: Map<String, AppCategory>,
        customCategoryAssignments: Map<String, String> = emptyMap(),
        appOverrides: Map<String, AppOverride> = emptyMap(),
    ) {
        latestHiddenKeys = hiddenKeys
        latestOverrides = overrides
        latestCustomCategoryAssignments = customCategoryAssignments
        latestAppOverrides = appOverrides
        refresh()
    }

    fun refresh() {
        val hiddenSnapshot = latestHiddenKeys
        val overridesSnapshot = latestOverrides
        val customCatSnapshot = latestCustomCategoryAssignments
        val appOverridesSnapshot = latestAppOverrides
        refreshJob?.cancel()
        refreshJob = scope.launch {
            _apps.value = queryInstalledApps(
                hiddenKeys = hiddenSnapshot,
                overrides = overridesSnapshot,
                customCategoryAssignments = customCatSnapshot,
                appOverrides = appOverridesSnapshot,
            )
        }
    }

    private fun queryInstalledApps(
        hiddenKeys: Set<String>,
        overrides: Map<String, AppCategory>,
        customCategoryAssignments: Map<String, String>,
        appOverrides: Map<String, AppOverride>,
    ): List<AppEntry> {
        val result = mutableListOf<AppEntry>()
        val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(android.os.Process.myUserHandle()))
        for (profile in profiles) {
            val serial = runCatching { userManager.getSerialNumberForUser(profile) }.getOrDefault(0L)
            val activities: List<LauncherActivityInfo> = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            for (activity in activities) {
                val component = activity.componentName
                if (component.packageName == context.packageName) continue
                val key = AppKey(
                    packageName = component.packageName,
                    className = component.className,
                    userSerial = serial,
                )
                val appInfo = activity.applicationInfo
                val rawLabel = activity.label?.toString().orEmpty().ifBlank { component.packageName }
                val perAppOverride = appOverrides[key.id]
                val effectiveLabel = perAppOverride?.customLabel?.takeIf { it.isNotBlank() } ?: rawLabel

                val category = CategorizerEngine.categorize(
                    packageName = component.packageName,
                    label = effectiveLabel,
                    androidCategory = appInfo.category,
                    overrides = overrides,
                    appKeyId = key.id,
                )
                val customCatId = customCategoryAssignments[key.id]
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val installTime = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getPackageInfo(
                            component.packageName,
                            PackageManager.PackageInfoFlags.of(0L),
                        ).firstInstallTime
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getPackageInfo(component.packageName, 0).firstInstallTime
                    }
                }.getOrDefault(0L)

                result += AppEntry(
                    key = key,
                    label = effectiveLabel,
                    category = category,
                    customCategoryId = customCatId,
                    isHidden = hiddenKeys.contains(key.id) || hiddenKeys.contains(component.packageName),
                    isSystemApp = isSystem,
                    installTimeMs = installTime,
                )
            }
        }
        return result.sortedBy { it.label.lowercase() }
    }

    fun launchApp(key: AppKey, sourceBounds: Rect? = null): Boolean {
        val userHandle = runCatching {
            userManager.getUserForSerialNumber(key.userSerial)
        }.getOrNull() ?: android.os.Process.myUserHandle()
        val component = ComponentName(key.packageName, key.className)
        return runCatching {
            launcherApps.startMainActivity(component, userHandle, sourceBounds, null)
            true
        }.getOrElse {
            runCatching {
                val launchIntent = packageManager.getLaunchIntentForPackage(key.packageName) ?: return false
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            }.getOrDefault(false)
        }
    }

    fun openAppInfo(key: AppKey, sourceBounds: Rect? = null) {
        val userHandle = runCatching {
            userManager.getUserForSerialNumber(key.userSerial)
        }.getOrNull() ?: android.os.Process.myUserHandle()
        val component = ComponentName(key.packageName, key.className)
        runCatching {
            launcherApps.startAppDetailsActivity(component, userHandle, sourceBounds, null)
        }
    }

    fun requestUninstall(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dispose() {
        refreshJob?.cancel()
        runCatching { launcherApps.unregisterCallback(callback) }
    }
}
