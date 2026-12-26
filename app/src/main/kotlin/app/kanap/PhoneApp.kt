package app.kanap

import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import app.kanap.download.MpvCleanupWorker
import app.kanap.download.SyncWorker
import app.kit.update.UpdateController
import app.kit.update.UpdateSource
import com.google.android.material.color.DynamicColors
import kotlinx.coroutines.MainScope

class PhoneApp : KanapApp() {
    val updates by lazy {
        UpdateController(
            context = this,
            scope = MainScope(),
            source =
                UpdateSource(
                    owner = "kacigaya",
                    repo = "kanap",
                    userAgent = "Kanap/${BuildConfig.VERSION_NAME}",
                ) { version ->
                    "kanap-$version-${Build.SUPPORTED_ABIS.first()}.apk"
                },
            currentVersion = BuildConfig.VERSION_NAME,
        )
    }

    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val mode =
                when (preferences.getValue(preferences.theme)) {
                    "system" -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    "light" -> AppCompatDelegate.MODE_NIGHT_NO
                    "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                    else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                }
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        if (preferences.getValue(preferences.dynamicColors)) {
            DynamicColors.applyToActivitiesIfAvailable(this)
        }

        val workManager = WorkManager.getInstance(applicationContext)

        scheduleUserDataSync(workManager)

        if (!preferences.getValue(preferences.mpvMigrated)) {
            scheduleMpvCleanup(workManager)
        }
    }

    private fun scheduleUserDataSync(workManager: WorkManager) {
        val constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        val syncWorkRequest =
            OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(constraints).build()

        workManager.enqueueUniqueWork(
            uniqueWorkName = "syncUserData",
            existingWorkPolicy = ExistingWorkPolicy.KEEP,
            request = syncWorkRequest,
        )
    }

    private fun scheduleMpvCleanup(workManager: WorkManager) {
        val cleanupRequest = OneTimeWorkRequestBuilder<MpvCleanupWorker>().build()

        workManager.enqueueUniqueWork(
            uniqueWorkName = "mpv_cleanup",
            existingWorkPolicy = ExistingWorkPolicy.KEEP,
            request = cleanupRequest,
        )
    }
}
