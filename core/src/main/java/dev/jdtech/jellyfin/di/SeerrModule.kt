package dev.jdtech.jellyfin.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.jdtech.jellyfin.api.JellyfinApi
import dev.jdtech.jellyfin.seerr.SeerrClient
import dev.jdtech.jellyfin.seerr.SeerrRepository
import dev.jdtech.jellyfin.settings.domain.AppPreferences
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object SeerrModule {
    @Singleton
    @Provides
    fun provideSeerrRepository(
        jellyfinApi: JellyfinApi,
        appPreferences: AppPreferences,
    ): SeerrRepository {
        val requestTimeout = appPreferences.getValue(appPreferences.requestTimeout)
        val connectTimeout = appPreferences.getValue(appPreferences.connectTimeout)
        val socketTimeout = appPreferences.getValue(appPreferences.socketTimeout)
        val httpClient =
            OkHttpClient.Builder()
                .callTimeout(requestTimeout, TimeUnit.MILLISECONDS)
                .connectTimeout(connectTimeout, TimeUnit.MILLISECONDS)
                .readTimeout(socketTimeout, TimeUnit.MILLISECONDS)
                .writeTimeout(socketTimeout, TimeUnit.MILLISECONDS)
                .build()
        return SeerrRepository(SeerrClient(httpClient), jellyfinApi, appPreferences)
    }
}
