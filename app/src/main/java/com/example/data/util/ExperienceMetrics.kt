package com.example.data.util

import android.os.SystemClock
import android.util.Log
import com.example.BuildConfig

/** Only elapsed times, kept in memory. No titles, search strings or source URLs. */
internal object ExperienceMetrics {
    enum class Action { HOME_READY, LOCAL_SEARCH, FIRST_FRAME, CHANNEL_CHANGE }
    private val samples = mutableMapOf<Action, ArrayDeque<Long>>()
    private var started: Long? = null

    val benchmarking = BuildConfig.BUILD_TYPE == "benchmark"
    fun start() { started = android.os.Process.getStartElapsedRealtime() }

    fun milestone(stage: String) {
        val since = started ?: return
        if (benchmarking) Log.d("VortixTiming", "$stage ${SystemClock.elapsedRealtime() - since}ms")
    }

    fun homeReady() {
        val time = started ?: return
        started = null
        finish(Action.HOME_READY, time)
    }

    @Synchronized fun finish(action: Action, since: Long) {
        val ms = SystemClock.elapsedRealtime() - since
        val times = samples.getOrPut(action) { ArrayDeque() }
        if (times.size == 64) times.removeFirst()
        times.addLast(ms)
        if (BuildConfig.DEBUG || benchmarking) Log.d("VortixTiming", "$action ${ms}ms")
    }

    @Synchronized fun report() = samples.entries.joinToString("\n") { (action, samples) ->
        val times = samples.sorted()
        "$action n=${times.size} median=${times[(times.size - 1) / 2]}ms p95=${times[(times.size * 95 - 1) / 100]}ms"
    }
}
