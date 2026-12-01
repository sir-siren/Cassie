package com.cashcounter.ledger.domain

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashDrawerProfile
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.testing.FakePreferencesRepository
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.feature.counter.CashCounterViewModel
import com.cashcounter.ledger.feature.history.HistoryViewModel
import com.cashcounter.ledger.feature.history.SummaryWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger
import java.security.MessageDigest
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndFeaturesTest {

    @Test
    fun backupCodec_roundTripPreservesSlipsAndCalculations() {
        val slip = CashCountRecord(
            id = 7L,
            counts = mapOf("N500" to BigInteger.valueOf(4), "C10" to BigInteger.valueOf(3)),
            cashTotal = BigInteger.valueOf(2030),
            grandTotal = BigInteger.valueOf(2030),
            totalPieces = BigInteger.valueOf(7),
            flowType = CashFlowType.CASH_IN,
            shiftTag = "Morning Shift",
            partyName = "Kochi Jewelers",
            remark = "Counter 1",
            timestamp = 1_750_000_000_000L,
        )
        val calc = CalculationRecord(
            id = 2L,
            expression = "1000+18%",
            result = "1180",
            timestamp = 1_750_000_050_000L,
        )

        val encoded = BackupCodec.encode(listOf(slip), listOf(calc), exportedAtMillis = 1_750_000_100_000L)
        val decoded = BackupCodec.decode(encoded.toByteArray(Charsets.UTF_8))

        assertTrue(decoded is BackupImportResult.Success)
        val bundle = (decoded as BackupImportResult.Success).bundle
        assertEquals(1, bundle.cashCounts.size)
        assertEquals(BigInteger.valueOf(2030), bundle.cashCounts[0].grandTotal)
        assertEquals(BigInteger.valueOf(7), bundle.cashCounts[0].totalPieces)
        assertEquals("Kochi Jewelers", bundle.cashCounts[0].partyName)
        assertEquals(1, bundle.calculations.size)
        assertEquals("1000+18%", bundle.calculations[0].expression)
        assertEquals("1180", bundle.calculations[0].result)
    }

    @Test
    fun backupCodec_rejectsTamperedPayloadDigest() {
        val slip = CashCountRecord(
            counts = mapOf("N500" to BigInteger.TEN),
            cashTotal = BigInteger.valueOf(5000),
            grandTotal = BigInteger.valueOf(5000),
            totalPieces = BigInteger.TEN,
            timestamp = 1_750_000_000_000L,
        )
        val encoded = BackupCodec.encode(listOf(slip), emptyList())
        val tampered = encoded.replace("500", "200")

        val decoded = BackupCodec.decode(tampered.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Error)
    }

    @Test
    fun backupCodec_rejectsOversizedPayload() {
        val huge = ByteArray(BackupCodec.MAX_BACKUP_BYTES + 1) { 'a'.code.toByte() }
        val decoded = BackupCodec.decode(huge)
        assertTrue(decoded is BackupImportResult.Error)
    }

    @Test
    fun backupCodec_recomputesTotalsAndSanitizesCraftedFields() {
        val payload = JSONObject()
            .put(
                "cashCounts",
                JSONArray().put(
                    JSONObject()
                        .put("currencyCode", "INR")
                        .put(
                            "counts",
                            JSONObject()
                                .put("N500", "2")
                                .put("N200", "-99")
                                .put("N100", "notanumber"),
                        )
                        .put("flowType", "CASH_IN")
                        .put("partyName", "Line1\nLine2\r\u0000" + "X".repeat(100))
                        .put("remark", "Note\nInjected")
                        .put("timestamp", 1_750_000_000_000L),
                ),
            )
            .put("calculations", JSONArray())
            .toString()

        val digestHex = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(Locale.US, it) }

        val envelope = JSONObject()
            .put("format", BackupCodec.FORMAT_ID)
            .put("schemaVersion", BackupCodec.SCHEMA_VERSION)
            .put("exportedAt", 1_750_000_000_000L)
            .put("sha256", digestHex)
            .put("payload", payload)
            .toString()

        val decoded = BackupCodec.decode(envelope.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Success)
        val rec = (decoded as BackupImportResult.Success).bundle.cashCounts.single()
        assertEquals(BigInteger.valueOf(1000), rec.grandTotal)
        assertEquals(BigInteger.valueOf(2), rec.totalPieces)
        assertFalse(rec.partyName.contains('\n'))
        assertFalse(rec.partyName.contains('\r'))
        assertFalse(rec.partyName.contains('\u0000'))
        assertEquals(60, rec.partyName.length)
        assertEquals("Note Injected", rec.remark)
    }

    @Test
    fun counterViewModel_multiDrawerSwitchingPreservesIndependentCounts() = runBlocking {
        val prefs = FakePreferencesRepository()
        val vm = CashCounterViewModel(
            cashCountRepository = InMemoryCashCountRepository(),
            preferencesRepository = prefs,
            defaultDispatcher = Dispatchers.Unconfined,
        )

        vm.setCount("N500", "4")
        val mainState = vm.uiState.first { it.grandTotal == BigInteger.valueOf(2000) }
        assertEquals(CashDrawerProfile.MAIN, mainState.activeDrawer)

        vm.selectDrawer(CashDrawerProfile.COUNTER_2)
        val counter2Empty = vm.uiState.first { it.activeDrawer == CashDrawerProfile.COUNTER_2 }
        assertEquals(BigInteger.ZERO, counter2Empty.grandTotal)
        assertEquals(true, counter2Empty.drawerHasData[CashDrawerProfile.MAIN.id])

        vm.setCount("N200", "3")
        val counter2Filled = vm.uiState.first { it.grandTotal == BigInteger.valueOf(600) }
        assertEquals(BigInteger.valueOf(600), counter2Filled.grandTotal)

        vm.selectDrawer(CashDrawerProfile.MAIN)
        val restoredMain = vm.uiState.first { it.activeDrawer == CashDrawerProfile.MAIN }
        assertEquals(BigInteger.valueOf(2000), restoredMain.grandTotal)
        assertEquals(true, restoredMain.drawerHasData[CashDrawerProfile.COUNTER_2.id])
    }

    @Test
    fun counterViewModel_openingFloatDeductsFromPhysicalTotalForNetSales() = runBlocking {
        val prefs = FakePreferencesRepository()
        val vm = CashCounterViewModel(
            cashCountRepository = InMemoryCashCountRepository(),
            preferencesRepository = prefs,
            defaultDispatcher = Dispatchers.Unconfined,
        )

        vm.setCount("N500", "14") // ₹7,000
        vm.setOpeningFloat("5000")
        vm.setDeductOpeningFloat(true)

        val stateWithNet = vm.uiState.first { it.netSalesTotal == BigInteger.valueOf(2000) }
        assertEquals("₹5,000", stateWithNet.formattedOpeningFloat)
        assertEquals("₹2,000", stateWithNet.formattedNetSalesTotal)

        vm.setDeductOpeningFloat(false)
        val stateWithoutNet = vm.uiState.first { it.netSalesTotal == null }
        assertNull(stateWithoutNet.netSalesTotal)
    }

    @Test
    fun historyViewModel_buildsExpectedFlowBucketsFor7And30Days() {
        val now = 1_750_000_000_000L
        val records = listOf(
            CashCountRecord(
                id = 1L,
                cashTotal = BigInteger.valueOf(3000),
                grandTotal = BigInteger.valueOf(3000),
                flowType = CashFlowType.CASH_IN,
                timestamp = now - 3_600_000L,
            ),
            CashCountRecord(
                id = 2L,
                cashTotal = BigInteger.valueOf(1200),
                grandTotal = BigInteger.valueOf(1200),
                flowType = CashFlowType.CASH_OUT,
                timestamp = now - 86_400_000L,
            ),
        )

        assertTrue(HistoryViewModel.buildDailyFlowPoints(SummaryWindow.TODAY, records, now).isEmpty())

        val sevenDay = HistoryViewModel.buildDailyFlowPoints(SummaryWindow.SEVEN_DAYS, records, now)
        assertEquals(7, sevenDay.size)
        assertEquals(BigInteger.valueOf(3000), sevenDay.fold(BigInteger.ZERO) { acc, pt -> acc.add(pt.cashIn) })
        assertEquals(BigInteger.valueOf(1200), sevenDay.fold(BigInteger.ZERO) { acc, pt -> acc.add(pt.cashOut) })

        val thirtyDay = HistoryViewModel.buildDailyFlowPoints(SummaryWindow.THIRTY_DAYS, records, now)
        assertEquals(6, thirtyDay.size)
        assertEquals(BigInteger.valueOf(3000), thirtyDay.fold(BigInteger.ZERO) { acc, pt -> acc.add(pt.cashIn) })
    }

    private class InMemoryCashCountRepository : CashCountRepository {
        private val listFlow = MutableStateFlow<List<CashCountRecord>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<CashCountRecord>> = listFlow
        override fun observeRecent(limit: Int): Flow<List<CashCountRecord>> = listFlow.map { it.take(limit) }
        override fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>> =
            listFlow.map { list -> list.filter { it.timestamp >= sinceMillis } }
        override fun observeCount(): Flow<Int> = listFlow.map { it.size }
        override suspend fun getAllSnapshot(): List<CashCountRecord> = listFlow.value
        override suspend fun save(record: CashCountRecord): Long {
            val id = if (record.id > 0L) record.id else nextId++
            val saved = record.copy(id = id)
            listFlow.value = listFlow.value.filterNot { it.id == id } + saved
            return id
        }
        override suspend fun delete(id: Long) {
            listFlow.value = listFlow.value.filterNot { it.id == id }
        }
        override suspend fun clearAll() {
            listFlow.value = emptyList()
        }
    }
}
