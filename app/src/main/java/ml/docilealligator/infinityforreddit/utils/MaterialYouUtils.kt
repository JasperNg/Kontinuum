package ml.docilealligator.infinityforreddit.utils

import android.app.WallpaperManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Build
import android.os.Handler
import androidx.annotation.ColorInt
import androidx.annotation.WorkerThread
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import org.greenrobot.eventbus.EventBus

object MaterialYouUtils {
    interface CheckThemeNameListener {
        fun themeNotExists()

        fun themeExists()
    }

    @JvmStatic
    fun checkThemeName(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        checkThemeNameListener: CheckThemeNameListener,
    ) {
        executor.execute {
            if (
                redditDataRoomDatabase.customThemeDao().getCustomTheme("Material You") != null ||
                    redditDataRoomDatabase.customThemeDao().getCustomTheme("Material You Dark") !=
                        null ||
                    redditDataRoomDatabase.customThemeDao().getCustomTheme("Material You Amoled") !=
                        null
            ) {
                handler.post(checkThemeNameListener::themeExists)
            } else {
                handler.post(checkThemeNameListener::themeNotExists)
            }
        }
    }

    @WorkerThread
    @JvmStatic
    fun changeThemeSync(
        context: Context,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        customThemeWrapper: CustomThemeWrapper,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        internalSharedPreferences: SharedPreferences,
    ) {
        try {
            Thread.sleep(2000)
        } catch (ignored: InterruptedException) {
            Thread.currentThread().interrupt()
            return
        }
        if (
            changeTheme(
                context,
                redditDataRoomDatabase,
                customThemeWrapper,
                lightThemeSharedPreferences,
                darkThemeSharedPreferences,
                amoledThemeSharedPreferences,
                internalSharedPreferences,
            )
        ) {
            EventBus.getDefault().post(RecreateActivityEvent())
        }
    }

    @JvmStatic
    fun changeThemeASync(
        context: Context,
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        customThemeWrapper: CustomThemeWrapper,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        internalSharedPreferences: SharedPreferences,
        materialYouListener: MaterialYouListener?,
    ) {
        val app = context.applicationContext
        handler.postDelayed(
            {
                executor.execute {
                    if (
                        changeTheme(
                            app,
                            redditDataRoomDatabase,
                            customThemeWrapper,
                            lightThemeSharedPreferences,
                            darkThemeSharedPreferences,
                            amoledThemeSharedPreferences,
                            internalSharedPreferences,
                        )
                    ) {
                        handler.post {
                            materialYouListener?.applied()
                            EventBus.getDefault().post(RecreateActivityEvent())
                        }
                    }
                }
            },
            2000L,
        )
    }

    @JvmStatic
    private fun changeTheme(
        context: Context,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        customThemeWrapper: CustomThemeWrapper,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        internalSharedPreferences: SharedPreferences,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val lightTheme = CustomThemeWrapper.getIndigo(context)
            val darkTheme = CustomThemeWrapper.getIndigoDark(context)
            val amoledTheme = CustomThemeWrapper.getIndigoAmoled(context)

            lightTheme.colorPrimary = context.getColor(android.R.color.system_accent1_100)
            lightTheme.colorPrimaryDark = lightTheme.colorPrimary
            lightTheme.colorAccent = context.getColor(android.R.color.system_accent3_300)
            lightTheme.colorPrimaryLightTheme = lightTheme.colorPrimary
            lightTheme.backgroundColor = context.getColor(android.R.color.system_neutral1_50)
            lightTheme.cardViewBackgroundColor = context.getColor(android.R.color.system_accent3_10)
            lightTheme.filledCardViewBackgroundColor = lightTheme.cardViewBackgroundColor
            lightTheme.commentBackgroundColor = context.getColor(android.R.color.system_neutral2_10)
            lightTheme.bottomAppBarBackgroundColor = lightTheme.colorPrimary
            lightTheme.navBarColor = lightTheme.colorPrimary
            lightTheme.primaryTextColor = context.getColor(android.R.color.system_neutral1_900)
            lightTheme.secondaryTextColor = context.getColor(android.R.color.system_neutral1_700)
            lightTheme.buttonTextColor = lightTheme.primaryTextColor
            lightTheme.bottomAppBarIconColor = lightTheme.buttonTextColor
            lightTheme.primaryIconColor = context.getColor(android.R.color.system_accent1_400)
            lightTheme.fabIconColor = lightTheme.buttonTextColor
            lightTheme.toolbarPrimaryTextAndIconColor = lightTheme.buttonTextColor
            lightTheme.toolbarSecondaryTextColor = lightTheme.buttonTextColor
            lightTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator =
                lightTheme.buttonTextColor
            lightTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor = lightTheme.buttonTextColor
            lightTheme.tabLayoutWithCollapsedCollapsingToolbarTabBackground =
                lightTheme.colorPrimary
            lightTheme.tabLayoutWithExpandedCollapsingToolbarTabBackground =
                lightTheme.backgroundColor
            lightTheme.tabLayoutWithExpandedCollapsingToolbarTabIndicator =
                lightTheme.buttonTextColor
            lightTheme.tabLayoutWithExpandedCollapsingToolbarTextColor = lightTheme.buttonTextColor
            lightTheme.circularProgressBarBackground =
                context.getColor(android.R.color.system_accent1_10)
            lightTheme.dividerColor = context.getColor(android.R.color.system_neutral1_400)
            lightTheme.isLightStatusBar = true
            lightTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = true
            lightTheme.name = "Material You"

            darkTheme.colorPrimary = context.getColor(android.R.color.system_accent2_800)
            darkTheme.colorPrimaryDark = darkTheme.colorPrimary
            darkTheme.colorAccent = context.getColor(android.R.color.system_accent3_100)
            darkTheme.colorPrimaryLightTheme = lightTheme.colorPrimary
            darkTheme.backgroundColor = context.getColor(android.R.color.system_neutral1_900)
            darkTheme.cardViewBackgroundColor =
                context.getColor(android.R.color.system_neutral2_800)
            darkTheme.filledCardViewBackgroundColor = darkTheme.cardViewBackgroundColor
            darkTheme.commentBackgroundColor = darkTheme.cardViewBackgroundColor
            darkTheme.bottomAppBarBackgroundColor = darkTheme.colorPrimary
            darkTheme.navBarColor = darkTheme.colorPrimary
            darkTheme.primaryTextColor = context.getColor(android.R.color.system_neutral1_10)
            darkTheme.secondaryTextColor = context.getColor(android.R.color.system_neutral1_10)
            darkTheme.buttonTextColor = context.getColor(android.R.color.system_neutral1_900)
            darkTheme.bottomAppBarIconColor = context.getColor(android.R.color.system_accent1_100)
            darkTheme.primaryIconColor = context.getColor(android.R.color.system_accent1_100)
            darkTheme.fabIconColor = context.getColor(android.R.color.system_neutral1_900)
            darkTheme.toolbarPrimaryTextAndIconColor =
                context.getColor(android.R.color.system_accent2_100)
            darkTheme.toolbarSecondaryTextColor = darkTheme.toolbarPrimaryTextAndIconColor
            darkTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator =
                darkTheme.toolbarPrimaryTextAndIconColor
            darkTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor =
                darkTheme.toolbarPrimaryTextAndIconColor
            darkTheme.tabLayoutWithCollapsedCollapsingToolbarTabBackground = darkTheme.colorPrimary
            darkTheme.tabLayoutWithExpandedCollapsingToolbarTabBackground =
                darkTheme.backgroundColor
            darkTheme.tabLayoutWithExpandedCollapsingToolbarTabIndicator =
                darkTheme.bottomAppBarIconColor
            darkTheme.tabLayoutWithExpandedCollapsingToolbarTextColor =
                darkTheme.bottomAppBarIconColor
            darkTheme.circularProgressBarBackground =
                context.getColor(android.R.color.system_accent1_900)
            darkTheme.dividerColor = context.getColor(android.R.color.system_neutral1_600)
            darkTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = true
            darkTheme.name = "Material You Dark"

            amoledTheme.colorAccent = context.getColor(android.R.color.system_accent1_100)
            amoledTheme.colorPrimaryLightTheme = lightTheme.colorPrimary
            amoledTheme.fabIconColor = context.getColor(android.R.color.system_neutral1_900)
            amoledTheme.name = "Material You Amoled"

            redditDataRoomDatabase.customThemeDao().unsetLightTheme()
            redditDataRoomDatabase.customThemeDao().unsetDarkTheme()
            redditDataRoomDatabase.customThemeDao().unsetAmoledTheme()

            redditDataRoomDatabase.customThemeDao().insert(lightTheme)
            redditDataRoomDatabase.customThemeDao().insert(darkTheme)
            redditDataRoomDatabase.customThemeDao().insert(amoledTheme)

            CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(
                lightTheme,
                lightThemeSharedPreferences,
            )
            CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(
                darkTheme,
                darkThemeSharedPreferences,
            )
            CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(
                amoledTheme,
                amoledThemeSharedPreferences,
            )

            internalSharedPreferences
                .edit()
                .putInt(
                    SharedPreferencesUtils.MATERIAL_YOU_SENTRY_COLOR,
                    context.getColor(android.R.color.system_accent1_100),
                )
                .apply()

            return true
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wallpaperManager = WallpaperManager.getInstance(context)
            val wallpaperColors = wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)

            if (wallpaperColors != null) {
                val colorPrimaryInt = lightenColor(wallpaperColors.primaryColor.toArgb(), 0.4)
                val colorPrimaryDarkInt = darkenColor(colorPrimaryInt, 0.3)
                var backgroundColor = lightenColor(colorPrimaryInt, 0.2)
                var cardViewBackgroundColor = lightenColor(colorPrimaryInt, 0.6)
                var colorAccent = wallpaperColors.secondaryColor
                val colorAccentInt =
                    lightenColor(
                        (if (colorAccent == null) customThemeWrapper.colorAccent
                        else colorAccent.toArgb()),
                        0.4,
                    )

                val colorPrimaryAppropriateTextColor = getAppropriateTextColor(colorPrimaryInt)
                val backgroundColorAppropriateTextColor = getAppropriateTextColor(backgroundColor)

                val lightTheme = CustomThemeWrapper.getIndigo(context)
                val darkTheme = CustomThemeWrapper.getIndigoDark(context)
                val amoledTheme = CustomThemeWrapper.getIndigoAmoled(context)

                lightTheme.colorPrimary = colorPrimaryInt
                lightTheme.colorPrimaryDark = colorPrimaryDarkInt
                lightTheme.colorAccent = colorAccentInt
                lightTheme.colorPrimaryLightTheme = colorPrimaryInt
                lightTheme.backgroundColor = backgroundColor
                lightTheme.cardViewBackgroundColor = cardViewBackgroundColor
                lightTheme.filledCardViewBackgroundColor = cardViewBackgroundColor
                lightTheme.commentBackgroundColor = cardViewBackgroundColor
                lightTheme.bottomAppBarBackgroundColor = colorPrimaryInt
                lightTheme.navBarColor = colorPrimaryInt
                lightTheme.primaryTextColor = backgroundColorAppropriateTextColor
                lightTheme.secondaryTextColor =
                    (if (backgroundColorAppropriateTextColor == Color.BLACK)
                        Color.parseColor("#8A000000")
                    else Color.parseColor("#B3FFFFFF"))
                lightTheme.bottomAppBarIconColor = colorPrimaryAppropriateTextColor
                lightTheme.primaryIconColor = backgroundColorAppropriateTextColor
                lightTheme.fabIconColor = colorPrimaryAppropriateTextColor
                lightTheme.toolbarPrimaryTextAndIconColor = colorPrimaryAppropriateTextColor
                lightTheme.toolbarSecondaryTextColor = colorPrimaryAppropriateTextColor
                lightTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator =
                    colorPrimaryAppropriateTextColor
                lightTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor =
                    colorPrimaryAppropriateTextColor
                lightTheme.tabLayoutWithCollapsedCollapsingToolbarTabBackground = colorPrimaryInt
                lightTheme.tabLayoutWithExpandedCollapsingToolbarTabBackground = backgroundColor
                lightTheme.tabLayoutWithExpandedCollapsingToolbarTabIndicator =
                    colorPrimaryAppropriateTextColor
                lightTheme.tabLayoutWithExpandedCollapsingToolbarTextColor =
                    colorPrimaryAppropriateTextColor
                lightTheme.circularProgressBarBackground = colorPrimaryInt
                lightTheme.dividerColor =
                    (if (backgroundColorAppropriateTextColor == Color.BLACK)
                        Color.parseColor("#E0E0E0")
                    else Color.parseColor("69666C"))
                lightTheme.isLightStatusBar = colorPrimaryAppropriateTextColor == Color.BLACK
                lightTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface =
                    (lightTheme.isLightStatusBar &&
                        getAppropriateTextColor(cardViewBackgroundColor) == Color.WHITE) ||
                        (!lightTheme.isLightStatusBar &&
                            getAppropriateTextColor(cardViewBackgroundColor) == Color.BLACK)
                lightTheme.name = "Material You"

                darkTheme.colorAccent = colorPrimaryInt
                darkTheme.colorPrimaryLightTheme = colorPrimaryInt
                darkTheme.name = "Material You Dark"

                amoledTheme.colorAccent = colorPrimaryInt
                amoledTheme.colorPrimaryLightTheme = colorPrimaryInt
                amoledTheme.name = "Material You Amoled"

                redditDataRoomDatabase.customThemeDao().unsetLightTheme()
                redditDataRoomDatabase.customThemeDao().unsetDarkTheme()
                redditDataRoomDatabase.customThemeDao().unsetAmoledTheme()

                redditDataRoomDatabase.customThemeDao().insert(lightTheme)
                redditDataRoomDatabase.customThemeDao().insert(darkTheme)
                redditDataRoomDatabase.customThemeDao().insert(amoledTheme)

                CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(
                    lightTheme,
                    lightThemeSharedPreferences,
                )
                CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(
                    darkTheme,
                    darkThemeSharedPreferences,
                )
                CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(
                    amoledTheme,
                    amoledThemeSharedPreferences,
                )

                internalSharedPreferences
                    .edit()
                    .putInt(
                        SharedPreferencesUtils.MATERIAL_YOU_SENTRY_COLOR,
                        wallpaperColors.primaryColor.toArgb(),
                    )
                    .apply()

                return true
            }
        }

        return false
    }

    @JvmStatic
    private fun lightenColor(color: Int, ratio: Double): Int {
        return Color.argb(
            Color.alpha(color),
            ((Color.red(color) + (255 - Color.red(color)) * ratio).toInt()),
            ((Color.green(color) + (255 - Color.green(color)) * ratio).toInt()),
            ((Color.blue(color) + (255 - Color.blue(color)) * ratio).toInt()),
        )
    }

    @JvmStatic
    private fun darkenColor(color: Int, ratio: Double): Int {
        return Color.argb(
            Color.alpha(color),
            ((Color.red(color) * (1 - ratio)).toInt()),
            ((Color.green(color) * (1 - ratio)).toInt()),
            ((Color.blue(color) * (1 - ratio)).toInt()),
        )
    }

    @ColorInt
    @JvmStatic
    fun getAppropriateTextColor(color: Int): Int {
        // Counting the perceptive luminance - human eye favors green color...
        val luminance =
            1 -
                (0.299 * Color.red(color) +
                    0.587 * Color.green(color) +
                    0.114 * Color.blue(color)) / 255
        return (if (luminance < 0.5) Color.BLACK else Color.WHITE)
    }

    fun interface MaterialYouListener {
        fun applied()
    }
}
