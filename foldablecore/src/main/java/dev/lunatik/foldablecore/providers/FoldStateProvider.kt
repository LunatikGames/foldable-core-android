package dev.lunatik.foldablecore.providers

import android.app.Activity
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Internal provider that observes folding layout features using Jetpack WindowManager.
 */
internal class FoldStateProvider(private val activity: Activity) {

    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitoringJob: Job? = null

    fun start(callback: (FoldingFeature?) -> Unit) {
        monitoringJob?.cancel()

        monitoringJob = scope.launch {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .distinctUntilChanged()
                .collect { layoutInfo: WindowLayoutInfo ->
                    val foldingFeature: FoldingFeature? = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()

                    callback(foldingFeature)
                }
        }
    }

    fun stop() {
        monitoringJob?.cancel()
        monitoringJob = null
    }
}