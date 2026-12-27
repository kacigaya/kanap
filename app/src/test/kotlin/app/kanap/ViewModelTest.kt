package app.kanap

import android.provider.Settings
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.test.core.app.ApplicationProvider
import app.kanap.data.JellyfinRepositoryImpl
import app.kanap.data.JellyfinRepositoryOfflineImpl
import app.kanap.viewmodel.AddServerViewModel
import app.kanap.viewmodel.CollectionViewModel
import app.kanap.viewmodel.DownloaderViewModel
import app.kanap.viewmodel.DownloadsViewModel
import app.kanap.viewmodel.EpisodeViewModel
import app.kanap.viewmodel.ExploreViewModel
import app.kanap.viewmodel.FavoritesViewModel
import app.kanap.viewmodel.HomeViewModel
import app.kanap.viewmodel.ItemActionsViewModel
import app.kanap.viewmodel.LibraryViewModel
import app.kanap.viewmodel.LoginViewModel
import app.kanap.viewmodel.MainViewModel
import app.kanap.viewmodel.MediaViewModel
import app.kanap.viewmodel.MovieViewModel
import app.kanap.viewmodel.PermissionViewModel
import app.kanap.viewmodel.PersonViewModel
import app.kanap.viewmodel.PlayerViewModel
import app.kanap.viewmodel.SearchViewModel
import app.kanap.viewmodel.SeasonViewModel
import app.kanap.viewmodel.ServerAddressesViewModel
import app.kanap.viewmodel.ServersViewModel
import app.kanap.viewmodel.SettingsFileEditViewModel
import app.kanap.viewmodel.SettingsViewModel
import app.kanap.viewmodel.ShowViewModel
import app.kanap.viewmodel.UsersViewModel
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ViewModelTest {
    private val app = ApplicationProvider.getApplicationContext<KanapApp>()

    @Before
    fun setDeviceId() {
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ANDROID_ID, "test")
    }

    @Test
    fun androidCreatesEveryViewModel() {
        val factory = AndroidViewModelFactory.getInstance(app)
        listOf(
                AddServerViewModel::class.java,
                CollectionViewModel::class.java,
                DownloaderViewModel::class.java,
                DownloadsViewModel::class.java,
                EpisodeViewModel::class.java,
                FavoritesViewModel::class.java,
                HomeViewModel::class.java,
                ItemActionsViewModel::class.java,
                LibraryViewModel::class.java,
                LoginViewModel::class.java,
                MainViewModel::class.java,
                MediaViewModel::class.java,
                MovieViewModel::class.java,
                PermissionViewModel::class.java,
                PersonViewModel::class.java,
                ExploreViewModel::class.java,
                SearchViewModel::class.java,
                SeasonViewModel::class.java,
                ServerAddressesViewModel::class.java,
                ServersViewModel::class.java,
                SettingsFileEditViewModel::class.java,
                SettingsViewModel::class.java,
                ShowViewModel::class.java,
                UsersViewModel::class.java,
            )
            .forEach { assertNotNull(factory.create(it)) }
        assertNotNull(PlayerViewModel(app, SavedStateHandle()).player)
    }

    @Test
    fun repositoryFollowsOfflineMode() {
        assertTrue(app.repository is JellyfinRepositoryImpl)
        app.preferences.setValue(app.preferences.offlineMode, true)
        assertTrue(app.repository is JellyfinRepositoryOfflineImpl)
    }
}
