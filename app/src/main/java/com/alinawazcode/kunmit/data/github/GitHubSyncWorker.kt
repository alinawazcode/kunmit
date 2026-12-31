package com.alinawazcode.kunmit.data.github

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit

class GitHubSyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        GitHubManager(applicationContext).sync()
        Result.success()
    } catch (_: SignInRequired) {
        Result.success()
    } catch (error: GitHubApiException) {
        if (error.status == 401) Result.success() else Result.retry()
    } catch (_: IOException) {
        Result.retry()
    }

    companion object {
        private const val UNIQUE_NAME = "github_commit_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<GitHubSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_NAME)
        }
    }
}
