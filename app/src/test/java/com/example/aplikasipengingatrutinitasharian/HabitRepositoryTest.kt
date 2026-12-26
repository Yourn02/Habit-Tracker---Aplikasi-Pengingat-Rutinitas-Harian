package com.example.aplikasipengingatrutinitasharian

import com.example.aplikasipengingatrutinitasharian.data.local.HabitDao
import com.example.aplikasipengingatrutinitasharian.data.local.HabitEntity
import com.example.aplikasipengingatrutinitasharian.data.local.HabitLogEntity
import com.example.aplikasipengingatrutinitasharian.data.local.QuoteEntity
import com.example.aplikasipengingatrutinitasharian.data.remote.QuoteApiService
import com.example.aplikasipengingatrutinitasharian.data.remote.QuoteResponse
import com.example.aplikasipengingatrutinitasharian.data.repository.DayStatus
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class HabitRepositoryTest {

    private lateinit var fakeDao: FakeHabitDao
    private lateinit var fakeApi: FakeQuoteApiService
    private lateinit var repository: HabitRepository

    @Before
    fun setup() {
        fakeDao = FakeHabitDao()
        fakeApi = FakeQuoteApiService()
        repository = HabitRepository(
            habitDao = fakeDao,
            quoteApiService = fakeApi,
            settingsPreferences = null
        )
    }

    @Test
    fun `hitung current streak beruntun hingga hari ini mengembalikan jumlah hari akurat`() {
        val today = LocalDate.of(2026, 12, 15)
        val completedDates = listOf(
            "2026-12-15", // Hari ini
            "2026-12-14", // Kemarin
            "2026-12-13", // 2 hari lalu
            "2026-12-10"  // Terputus pada tgl 11 & 12
        )

        val streak = repository.calculateCurrentStreak(completedDates, today)
        assertEquals(3, streak)
    }

    @Test
    fun `hitung current streak tetap bertahan jika kemarin selesai namun hari ini belum dicentang`() {
        val today = LocalDate.of(2026, 12, 15)
        val completedDates = listOf(
            "2026-12-14",
            "2026-12-13"
        )

        val streak = repository.calculateCurrentStreak(completedDates, today)
        assertEquals(2, streak)
    }

    @Test
    fun `hitung current streak menjadi 0 jika terlewat lebih dari 1 hari`() {
        val today = LocalDate.of(2026, 12, 15)
        val completedDates = listOf(
            "2026-12-13",
            "2026-12-12"
        )

        val streak = repository.calculateCurrentStreak(completedDates, today)
        assertEquals(0, streak)
    }

    @Test
    fun `hitung best streak menemukan rekor terpanjang sepanjang riwayat`() {
        val completedDates = listOf(
            "2026-11-01", "2026-11-02", "2026-11-03", "2026-11-04", // 4 hari beruntun
            "2026-11-10", "2026-11-11" // 2 hari beruntun
        )

        val best = repository.calculateBestStreak(completedDates)
        assertEquals(4, best)
    }

    @Test
    fun `toggleHabitCompletion menambah dan menghapus log serta memperbarui bestStreak`() = runTest {
        val habitId = repository.insertHabit(
            HabitEntity(
                title = "Belajar Kotlin",
                category = "Belajar",
                targetDescription = "1 jam per hari",
                reminderHour = 19,
                reminderMinute = 0
            )
        )

        val day1 = LocalDate.of(2026, 12, 14)
        val day2 = LocalDate.of(2026, 12, 15)

        // Centang 2 hari berturut-turut
        repository.toggleHabitCompletion(habitId, day1)
        repository.toggleHabitCompletion(habitId, day2)

        val detailAfterDone = repository.getHabitDetail(habitId, day2).first()
        assertNotNull(detailAfterDone)
        assertTrue(detailAfterDone!!.isCompletedToday)
        assertEquals(2, detailAfterDone.currentStreak)
        assertEquals(2, detailAfterDone.bestStreak)

        // Batal centang hari ke-2
        repository.toggleHabitCompletion(habitId, day2)
        val detailAfterUndo = repository.getHabitDetail(habitId, day2).first()
        assertFalse(detailAfterUndo!!.isCompletedToday)
        assertEquals(1, detailAfterUndo.currentStreak)
    }

    @Test
    fun `pemetaan konsistensi mingguan menghasilkan 7 hari Senin sampai Minggu dengan status tepat`() = runTest {
        val habitId = repository.insertHabit(
            HabitEntity(
                title = "Olahraga Pagi",
                category = "Kesehatan",
                targetDescription = "Jogging 20 menit",
                reminderHour = 6,
                reminderMinute = 30
            )
        )

        // Selasa, 15 Desember 2026 (Senin adalah 14 Desember 2026)
        val tuesday = LocalDate.of(2026, 12, 15)
        repository.toggleHabitCompletion(habitId, tuesday) // Selasa selesai, Senin terlewat

        val detail = repository.getHabitDetail(habitId, tuesday).first()!!
        assertEquals(7, detail.weeklyConsistency.size)
        assertEquals("Sen", detail.weeklyConsistency[0].dayLabel)
        assertEquals(DayStatus.MISSED, detail.weeklyConsistency[0].status)
        assertEquals("Sel", detail.weeklyConsistency[1].dayLabel)
        assertEquals(DayStatus.COMPLETED, detail.weeklyConsistency[1].status)
        assertEquals("Rab", detail.weeklyConsistency[2].dayLabel)
        assertEquals(DayStatus.UPCOMING, detail.weeklyConsistency[2].status)
    }

    @Test
    fun `getDailyQuote menyimpan cache ke Room dan tetap tampil saat mode offline`() = runTest {
        val today = LocalDate.of(2026, 12, 15)
        val tomorrow = LocalDate.of(2026, 12, 16)

        // 1. Saat online: ambil dari API dan simpan ke cache Room
        fakeApi.shouldThrowError = false
        val onlineQuote = repository.getDailyQuote(today)
        assertEquals("Konsistensi mengalahkan intensitas.", onlineQuote.content)

        // 2. Saat offline di hari berikutnya: API gagal, tetap mengembalikan cache dari Room
        fakeApi.shouldThrowError = true
        val offlineQuote = repository.getDailyQuote(tomorrow)
        assertEquals("Konsistensi mengalahkan intensitas.", offlineQuote.content)
        assertEquals("Anonim", offlineQuote.author)
    }

    // --- Fake Implementasi DAO & API untuk Pengujian Terisolasi ---
    private class FakeHabitDao : HabitDao {
        private val habitsFlow = MutableStateFlow<List<HabitEntity>>(emptyList())
        private val logsFlow = MutableStateFlow<List<HabitLogEntity>>(emptyList())
        private var cachedQuote: QuoteEntity? = null
        private var autoId = 1

        override fun getAllHabits(): Flow<List<HabitEntity>> = habitsFlow

        override suspend fun getAllHabitsOnce(): List<HabitEntity> = habitsFlow.value

        override fun getHabitById(habitId: Int): Flow<HabitEntity?> =
            habitsFlow.map { list -> list.find { it.id == habitId } }

        override suspend fun getHabitByIdOnce(habitId: Int): HabitEntity? =
            habitsFlow.value.find { it.id == habitId }

        override suspend fun insertHabit(habit: HabitEntity): Long {
            val assignedId = if (habit.id == 0) autoId++ else habit.id
            val newHabit = habit.copy(id = assignedId)
            habitsFlow.value = habitsFlow.value.filterNot { it.id == assignedId } + newHabit
            return assignedId.toLong()
        }

        override suspend fun updateHabit(habit: HabitEntity) {
            habitsFlow.value = habitsFlow.value.map { if (it.id == habit.id) habit else it }
        }

        override suspend fun deleteHabit(habit: HabitEntity) {
            habitsFlow.value = habitsFlow.value.filterNot { it.id == habit.id }
            logsFlow.value = logsFlow.value.filterNot { it.habitId == habit.id }
        }

        override suspend fun updateBestStreak(habitId: Int, bestStreak: Int) {
            habitsFlow.value = habitsFlow.value.map {
                if (it.id == habitId) it.copy(bestStreak = bestStreak) else it
            }
        }

        override fun getLogsByDate(date: String): Flow<List<HabitLogEntity>> =
            logsFlow.map { list -> list.filter { it.completedDate == date } }

        override fun getLogsForHabit(habitId: Int): Flow<List<HabitLogEntity>> =
            logsFlow.map { list ->
                list.filter { it.habitId == habitId }.sortedByDescending { it.completedDate }
            }

        override suspend fun getLogsForHabitOnce(habitId: Int): List<HabitLogEntity> =
            logsFlow.value.filter { it.habitId == habitId }.sortedByDescending { it.completedDate }

        override suspend fun insertLog(log: HabitLogEntity) {
            val exists = logsFlow.value.any {
                it.habitId == log.habitId && it.completedDate == log.completedDate
            }
            if (!exists) {
                logsFlow.value = logsFlow.value + log
            }
        }

        override suspend fun deleteLog(habitId: Int, date: String) {
            logsFlow.value = logsFlow.value.filterNot {
                it.habitId == habitId && it.completedDate == date
            }
        }

        override suspend fun getCachedQuote(): QuoteEntity? = cachedQuote

        override suspend fun insertQuote(quote: QuoteEntity) {
            cachedQuote = quote
        }
    }

    private class FakeQuoteApiService : QuoteApiService {
        var shouldThrowError = false

        override suspend fun getTodayQuote(): List<QuoteResponse> {
            if (shouldThrowError) throw IOException("Tidak ada koneksi internet")
            return listOf(
                QuoteResponse(
                    quoteText = "Konsistensi mengalahkan intensitas.",
                    author = "Anonim"
                )
            )
        }
    }
}