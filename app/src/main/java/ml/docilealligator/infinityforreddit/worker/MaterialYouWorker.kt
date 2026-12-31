package ml.docilealligator.infinityforreddit.worker

import android.content.Context
import android.content.SharedPreferences
import androidx.work.Worker
import androidx.work.WorkerParameters
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.MaterialYouUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import javax.inject.Inject
import javax.inject.Named

class MaterialYouWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {
    @Inject
    @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @Inject
    @field:Named("light_theme")
    lateinit var lightThemeSharedPreferences: SharedPreferences

    @Inject
    @field:Named("dark_theme")
    lateinit var darkThemeSharedPreferences: SharedPreferences

    @Inject
    @field:Named("amoled_theme")
    lateinit var amoledThemeSharedPreferences: SharedPreferences

    @Inject
    @field:Named("internal")
    lateinit var mInternalSharedPreferences: SharedPreferences

    @Inject
    lateinit var redditDataRoomDatabase: RedditDataRoomDatabase

    @Inject
    lateinit var customThemeWrapper: CustomThemeWrapper

    init {
        (context.applicationContext as Infinity).appComponent.inject(this)
    }

    override fun doWork(): Result {
        if (mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_MATERIAL_YOU, false)) {
            MaterialYouUtils.changeThemeSync(
                applicationContext,
                redditDataRoomDatabase,
                customThemeWrapper,
                lightThemeSharedPreferences,
                darkThemeSharedPreferences,
                amoledThemeSharedPreferences,
                mInternalSharedPreferences,
            )
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORKER_NAME = "MYWT"
    }
}
