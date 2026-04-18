/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * CoroutineWorker that powers the widget's 10-second auto-refresh.
 *
 * WorkManager's minimum PeriodicWorkRequest interval is 15 minutes,
 * so we use a OneTimeWorkRequest that re-enqueues itself after each run.
 * This is the standard Android pattern for sub-15-minute widget updates.
 *
 * Important: we use forceWidgetRefresh (REPLACE policy) here rather than
 * scheduleWidgetRefresh (KEEP policy). While the worker is running,
 * WorkManager still considers the job active — KEEP would see it as
 * "already running" and skip scheduling the next one, breaking the chain.
 * REPLACE always schedules the next run regardless.
 *
 * The chain stops automatically when no widget instances remain on the
 * home screen (BadAdviceWidgetReceiver.onDisabled cancels the work).
 */
class WidgetRefreshWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val manager   = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(BadAdviceWidget::class.java)

        // No widgets on screen — let the chain stop
        if (glanceIds.isEmpty()) return Result.success()

        // Fetch new advice and push to all widget instances
        fetchAndUpdateAllWidgets(context)

        // Schedule next run with REPLACE so the chain never breaks
        forceWidgetRefresh(context, REFRESH_SECONDS)

        return Result.success()
    }
}