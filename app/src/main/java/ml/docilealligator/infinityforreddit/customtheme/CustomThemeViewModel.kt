package ml.docilealligator.infinityforreddit.customtheme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import retrofit2.Retrofit

class CustomThemeViewModel : ViewModel {
    private val local: LocalCustomThemeRepository?
    private val online: OnlineCustomThemeRepository?

    constructor(database: RedditDataRoomDatabase) {
        local = LocalCustomThemeRepository(database)
        online = null
    }

    constructor(executor: Executor, retrofit: Retrofit, database: RedditDataRoomDatabase) {
        local = null
        online = OnlineCustomThemeRepository(executor, retrofit, database, viewModelScope)
    }

    val allCustomThemes
        get() = local?.allCustomThemes

    val currentLightThemeLiveData
        get() = checkNotNull(local).currentLightCustomTheme

    val currentDarkThemeLiveData
        get() = checkNotNull(local).currentDarkCustomTheme

    val currentAmoledThemeLiveData
        get() = local?.currentAmoledCustomTheme

    val onlineCustomThemeMetadata
        get() = checkNotNull(online).onlineCustomThemeMetadata

    class Factory private constructor(private val createThemeModel: () -> CustomThemeViewModel) :
        ViewModelProvider.NewInstanceFactory() {
        constructor(database: RedditDataRoomDatabase) : this({ CustomThemeViewModel(database) })

        constructor(
            executor: Executor,
            retrofit: Retrofit,
            database: RedditDataRoomDatabase,
        ) : this({ CustomThemeViewModel(executor, retrofit, database) })

        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            checkNotNull(modelClass.cast(createThemeModel()))
    }
}
