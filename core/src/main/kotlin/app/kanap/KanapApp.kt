package app.kanap

import android.app.Application
import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.work.Configuration
import androidx.work.WorkManager
import app.kanap.core.BuildConfig
import app.kanap.data.AppPreferences
import app.kanap.data.JellyfinApi
import app.kanap.data.JellyfinRepository
import app.kanap.data.JellyfinRepositoryImpl
import app.kanap.data.JellyfinRepositoryOfflineImpl
import app.kanap.data.MIGRATION_6_7
import app.kanap.data.SeerrClient
import app.kanap.data.SeerrRepository
import app.kanap.data.ServerDatabase
import app.kanap.data.ServerDatabaseDao
import app.kanap.data.SetupRepository
import app.kanap.data.SetupRepositoryImpl
import app.kanap.download.Downloader
import app.kanap.download.DownloaderImpl
import app.kanap.util.ReleaseTree
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.network.cachecontrol.CacheControlCacheStrategy
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import java.util.concurrent.TimeUnit
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import timber.log.Timber

val Context.kanap: KanapApp
    get() = applicationContext as KanapApp

open class KanapApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    val preferences by lazy {
        AppPreferences(getSharedPreferences(packageName + "_preferences", MODE_PRIVATE))
    }
    val database: ServerDatabaseDao by lazy {
        Room.databaseBuilder(this, ServerDatabase::class.java, "servers")
            .setDriver(AndroidSQLiteDriver())
            .addMigrations(MIGRATION_6_7)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
            .getServerDatabaseDao()
    }
    val api: JellyfinApi by lazy { createApi() }
    val setup: SetupRepository by lazy { SetupRepositoryImpl(api, database, preferences) }
    val seerr by lazy { SeerrRepository(SeerrClient(seerrHttpClient()), api, preferences) }
    val downloader: Downloader by lazy {
        DownloaderImpl(this, database, repository, preferences, WorkManager.getInstance(this))
    }

    private val onlineRepository by lazy {
        JellyfinRepositoryImpl(this, api, database, preferences)
    }
    private val offlineRepository by lazy {
        JellyfinRepositoryOfflineImpl(this, api, database, preferences)
    }
    val repository: JellyfinRepository
        get() =
            if (preferences.getValue(preferences.offlineMode)) offlineRepository
            else onlineRepository

    override fun onCreate() {
        super.onCreate()
        Timber.plant(if (BuildConfig.DEBUG) Timber.DebugTree() else ReleaseTree())
    }

    @OptIn(ExperimentalCoilApi::class, ExperimentalTime::class)
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(cacheStrategy = { CacheControlCacheStrategy() }))
                add(SvgDecoder.Factory())
            }
            .diskCachePolicy(
                if (preferences.getValue(preferences.imageCache)) CachePolicy.ENABLED
                else CachePolicy.DISABLED,
            )
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(preferences.getValue(preferences.imageCacheSize) * 1024L * 1024)
                    .build()
            }
            .crossfade(true)
            .build()

    private fun createApi(): JellyfinApi {
        val api =
            JellyfinApi.getInstance(
                context = this,
                requestTimeout = preferences.getValue(preferences.requestTimeout),
                connectTimeout = preferences.getValue(preferences.connectTimeout),
                socketTimeout = preferences.getValue(preferences.socketTimeout),
            )
        val serverId = preferences.getValue(preferences.currentServer) ?: return api
        val server = runBlocking { database.getServerWithAddressAndUser(serverId) } ?: return api
        val address = server.address ?: return api
        api.api.update(baseUrl = address.address, accessToken = server.user?.accessToken)
        api.userId = server.user?.id
        return api
    }

    private fun seerrHttpClient(): OkHttpClient {
        val socketTimeout = preferences.getValue(preferences.socketTimeout)
        return OkHttpClient.Builder()
            .callTimeout(preferences.getValue(preferences.requestTimeout), TimeUnit.MILLISECONDS)
            .connectTimeout(preferences.getValue(preferences.connectTimeout), TimeUnit.MILLISECONDS)
            .readTimeout(socketTimeout, TimeUnit.MILLISECONDS)
            .writeTimeout(socketTimeout, TimeUnit.MILLISECONDS)
            .build()
    }
}
