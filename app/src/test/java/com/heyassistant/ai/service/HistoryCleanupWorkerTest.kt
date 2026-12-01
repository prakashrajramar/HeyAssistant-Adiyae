package com.heyassistant.ai.service

import android.app.Application
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryCleanupWorkerTest {

    @Test
    fun `history cleanup worker succeeds when retention is configured`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val worker = TestListenableWorkerBuilder<HistoryCleanupWorker>(context).build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
    }
}
