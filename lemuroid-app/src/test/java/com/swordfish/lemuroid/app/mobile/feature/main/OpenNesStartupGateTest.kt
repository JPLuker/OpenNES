package com.swordfish.lemuroid.app.mobile.feature.main

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenNesStartupGateTest {
    @Test
    fun returningLibraryWaitsForFreshRemoteStateAndCovers() {
        runBlocking {
            val gate = OpenNesStartupGate
            gate.markLibraryReady()
            gate.markRemoteReady()
            gate.markCoversReady()
            assertTrue(gate.handoffReady.first())

            gate.beginHandoff()
            gate.markCoversReady()
            assertFalse(gate.handoffReady.first())
            gate.markRemoteReady()
            assertTrue(gate.handoffReady.first())

            gate.beginHandoff()
            gate.markRemoteReady()
            assertFalse(gate.handoffReady.first())
            gate.beginHandoff()
        }
    }
}
