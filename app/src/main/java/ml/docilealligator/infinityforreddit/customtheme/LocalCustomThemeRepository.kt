package ml.docilealligator.infinityforreddit.customtheme

import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class LocalCustomThemeRepository(database: RedditDataRoomDatabase) {
    val allCustomThemes = database.customThemeDao().getAllCustomThemes()
    val currentLightCustomTheme = database.customThemeDao().getLightCustomThemeLiveData()
    val currentDarkCustomTheme = database.customThemeDao().getDarkCustomThemeLiveData()
    val currentAmoledCustomTheme = database.customThemeDao().getAmoledCustomThemeLiveData()

    val currentLightCustomThemeFlow = database.customThemeDaoKt().getLightCustomThemeFlow()
    val currentDarkCustomThemeFlow = database.customThemeDaoKt().getDarkCustomThemeFlow()
    val currentAmoledCustomThemeFlow = database.customThemeDaoKt().getAmoledCustomThemeFlow()
}
