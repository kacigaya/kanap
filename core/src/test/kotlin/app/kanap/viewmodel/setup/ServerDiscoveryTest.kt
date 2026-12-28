package app.kanap.viewmodel.setup

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.jellyfin.sdk.model.api.ServerDiscoveryInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerDiscoveryTest {
    @Test
    fun everyNewServerGivesALongerList() = runBlocking {
        val found =
            flowOf(
                ServerDiscoveryInfo(address = "http://a", id = "1", name = "A"),
                ServerDiscoveryInfo(address = "http://b", id = "2", name = "B"),
            )

        val lists = found.toServers().toList()

        assertEquals(
            listOf(listOf("A"), listOf("A", "B")),
            lists.map { list -> list.map { it.name } },
        )
    }
}
