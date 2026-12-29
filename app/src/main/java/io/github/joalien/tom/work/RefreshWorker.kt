package io.github.joalien.tom.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import io.github.joalien.tom.data.Images
import io.github.joalien.tom.data.SnapshotStore
import io.github.joalien.tom.data.YoutubeSource
import io.github.joalien.tom.widget.TomWidget
import org.json.JSONException
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Gets the channel anew, its new pictures, and redraws the widgets. */
class RefreshWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result = try {
        val store = SnapshotStore(applicationContext)
        val snapshot = YoutubeSource().fetch(store.load()?.shorts.orEmpty())
        Images(applicationContext).fetchMissing(snapshot)
        store.save(snapshot)
        TomWidget.refreshAll(applicationContext)
        Result.success()
    } catch (e: IOException) {
        Result.retry()
    } catch (e: JSONException) {
        Result.retry()
    }

    companion object {
        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Each hour, like the GitHub Action that writes youtube.json; and once now if no refresh is waiting. */
        fun schedule(context: Context) {
            val work = WorkManager.getInstance(context)
            work.enqueueUniquePeriodicWork(
                "refresh", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.HOURS).setConstraints(online).build(),
            )
            // KEEP: a widget's update must not start a new run each time (WorkManager would loop on it).
            work.enqueueUniqueWork("refresh-now", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(online).build())
        }

        fun now(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "refresh-now", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(online).build(),
            )
        }
    }
}
