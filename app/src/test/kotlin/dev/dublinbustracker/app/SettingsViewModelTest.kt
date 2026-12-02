package dev.dublinbustracker.app

import dev.dublinbustracker.app.settings.ServerRefresh
import dev.dublinbustracker.app.settings.SettingsViewModel
import dev.dublinbustracker.data.ServerSettings
import dev.dublinbustracker.data.ServerSettingsRepository
import dev.dublinbustracker.data.ServerSettingsStorage
import dev.dublinbustracker.data.TransitApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val server = MockWebServer()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(TestCoroutineScheduler()))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        server.shutdown()
    }

    private fun viewModel(baseUrl: String = server.url("/").toString()): SettingsViewModel {
        val settings = ServerSettings(baseUrl)
        val storage = object : ServerSettingsStorage {
            override fun loadRaw(): String? = null
            override fun saveRaw(json: String) = Unit
        }
        return SettingsViewModel(ServerSettingsRepository(storage, settings), TransitApiClient({ settings }))
    }

    private fun waitFor(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) Thread.sleep(10)
        assertTrue(condition(), "timed out waiting")
    }

    @Test
    fun `refreshing starts idle, asks the server once, and ends as started`() {
        server.enqueue(MockResponse().setResponseCode(202).setBody("""{"status":"refresh started"}"""))
        val vm = viewModel()
        assertEquals(ServerRefresh.Idle, vm.uiState.value.serverRefresh)

        vm.refreshServerData()
        waitFor { vm.uiState.value.serverRefresh == ServerRefresh.Started }

        val request = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("POST", request.method)
        assertEquals("/v1/static/refresh", request.path)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `a refused refresh shows the server's reason`() {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"error":"a refresh is already running"}"""))
        val vm = viewModel()

        vm.refreshServerData()
        waitFor { vm.uiState.value.serverRefresh is ServerRefresh.Failed }

        val failure = vm.uiState.value.serverRefresh as ServerRefresh.Failed
        assertTrue(failure.message.contains("already running"))
    }

    @Test
    fun `an unreachable server shows a failure instead of crashing`() {
        val vm = viewModel(baseUrl = "http://127.0.0.1:1/") // nothing listens on port 1

        vm.refreshServerData()
        waitFor { vm.uiState.value.serverRefresh is ServerRefresh.Failed }
    }
}
