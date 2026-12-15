package com.swordfish.lemuroid.app.shared.romm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class RommServerRoutesTest {
    private val home = "http://192.168.86.163:8081/"
    private val away = "https://romm.example.net/"

    @Test
    fun theAddressThatAnsweredLastIsTriedFirst() {
        assertEquals(listOf(home, away), RommServerRoutes.order(home, listOf(away), null))
        assertEquals(listOf(away, home), RommServerRoutes.order(home, listOf(away), away))
    }

    @Test
    fun aRequestKeepsItsPathAndQueryOnTheOtherAddress() {
        assertEquals(
            "https://romm.example.net/api/saves?rom_id=4",
            RommServerRoutes.rewrite(home + "api/saves?rom_id=4", home, away),
        )
        assertNull(RommServerRoutes.rewrite("https://other.example/api", home, away))
    }

    @Test
    fun extraAddressesDropTheFirstAddressAndRepeats() {
        assertEquals(
            listOf(away),
            RommServerRoutes.cleanExtras(home, listOf(home, away, away)),
        )
        val many = (1..6).map { "https://romm$it.example.net/" }
        assertEquals(RommServerRoutes.MAX_EXTRA_ADDRESSES, RommServerRoutes.cleanExtras(home, many).size)
    }

    @Test
    fun onlyAFailureToConnectMovesToAnotherAddress() {
        assertTrue(RommServerRoutes.isConnectFailure(ConnectException("Failed to connect")))
        assertTrue(RommServerRoutes.isConnectFailure(NoRouteToHostException()))
        assertTrue(RommServerRoutes.isConnectFailure(UnknownHostException("romm.example.net")))
        assertTrue(RommServerRoutes.isConnectFailure(SocketTimeoutException("connect timed out")))
        // A read timeout may come after an upload reached the server: never resend it.
        assertFalse(RommServerRoutes.isConnectFailure(SocketTimeoutException("timeout")))
        assertFalse(RommServerRoutes.isConnectFailure(IOException("Canceled")))
    }

    @Test
    fun forgettingTheServerClearsTheRememberedAddress() {
        RommServerRoutes.configure(home, listOf(away))
        assertEquals(home, RommServerRoutes.activeAddress())
        RommServerRoutes.configure(null, emptyList())
        assertNull(RommServerRoutes.activeAddress())
    }
}

class RommAddressInputTest {
    @Test
    fun aTailscaleAddressWorksOverHttpWithOrWithoutAScheme() {
        assertEquals("http://100.115.152.28:8081/", RommApiClient.validatedServerUrl("100.115.152.28:8081"))
        assertEquals("http://100.115.152.28:8081/", RommApiClient.validatedServerUrl("http://100.115.152.28:8081/"))
        assertTrue(RommApiClient.isPrivateLanHttp("100.115.152.28:8081"))
    }

    @Test
    fun aHomeAddressWithoutASchemeGetsHttp() {
        assertEquals("http://192.168.86.163:8081/", RommApiClient.validatedServerUrl(" 192.168.86.163:8081 "))
    }

    @Test
    fun aNameWithoutASchemeGetsHttps() {
        assertEquals("https://romm.example.net/", RommApiClient.validatedServerUrl("romm.example.net"))
    }

    @Test
    fun plainHttpStaysRefusedForNamesAndPublicAddresses() {
        listOf(
            "http://romm.example.net",
            "http://8.8.8.8:8081",
            "http://100.128.0.1:8081",
            "http://100.63.255.1",
        ).forEach {
            assertTrue(it, runCatching { RommApiClient.validatedServerUrl(it) }.isFailure)
        }
    }
}
