package com.example.aplikasipengingatrutinitasharian.data.repository

import com.example.aplikasipengingatrutinitasharian.data.local.HabitDao
import com.example.aplikasipengingatrutinitasharian.data.local.HabitEntity
import com.example.aplikasipengingatrutinitasharian.data.local.HabitLogEntity
import com.example.aplikasipengingatrutinitasharian.data.local.QuoteEntity
import com.example.aplikasipengingatrutinitasharian.data.local.SettingsPreferences
import com.example.aplikasipengingatrutinitasharian.data.remote.QuoteApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class HabitRepository(
    private val habitDao: HabitDao,
    private val quoteApiService: QuoteApiService,
    private val settingsPreferences: SettingsPreferences? = null
) {

    // --- Preferensi Tema (DataStore) ---
    val isDarkModeFlow: Flow<Boolean>?
        get() = settingsPreferences?.isDarkModeFlow

    suspend fun setDarkMode(isDarkMode: Boolean) {
        settingsPreferences?.setDarkMode(isDarkMode)
    }

    // --- Daftar Kebiasaan Hari Ini + Status Centang + Current Streak ---
    fun getHabitsWithTodayStatus(today: LocalDate = LocalDate.now()): Flow<List<HabitWithStatus>> {
        val todayStr = today.toString()
        return combine(
            habitDao.getAllHabits(),
            habitDao.getLogsByDate(todayStr)
        ) { habits, todayLogs ->
            val completedIds = todayLogs.map { it.habitId }.toSet()
            habits.map { habit ->
                val logs = habitDao.getLogsForHabitOnce(habit.id)
                val streak = calculateCurrentStreak(logs.map { it.completedDate }, today)
                HabitWithStatus(
                    habit = habit,
                    isCompletedToday = habit.id in completedIds,
                    currentStreak = streak
                )
            }
        }
    }

    // --- Detail Kebiasaan & Indikator 7 Hari (Senin - Minggu) ---
    fun getHabitDetail(habitId: Int, today: LocalDate = LocalDate.now()): Flow<HabitDetailModel?> {
        return combine(
            habitDao.getHabitById(habitId),
            habitDao.getLogsForHabit(habitId)
        ) { habit, logs ->
            habit?.let {
                val dateStrings = logs.map { log -> log.completedDate }
                val currentStreak = calculateCurrentStreak(dateStrings, today)
                val bestStreak = maxOf(it.bestStreak, calculateBestStreak(dateStrings))
                val weeklyList = buildWeeklyConsistency(dateStrings.toSet(), today)

                HabitDetailModel(
                    habit = it,
                    isCompletedToday = today.toString() in dateStrings,
                    currentStreak = currentStreak,
                    bestStreak = bestStreak,
                    totalCompletions = dateStrings.distinct().size,
                    weeklyConsistency = weeklyList
                )
            }
        }
    }

    // --- Centang / Batal Centang Kebiasaan Hari Ini ---
    suspend fun toggleHabitCompletion(habitId: Int, date: LocalDate = LocalDate.now()) {
        val dateStr = date.toString()
        val existingLogs = habitDao.getLogsForHabitOnce(habitId)
        val isAlreadyDone = existingLogs.any { it.completedDate == dateStr }

        if (isAlreadyDone) {
            habitDao.deleteLog(habitId, dateStr)
        } else {
            habitDao.insertLog(HabitLogEntity(habitId = habitId, completedDate = dateStr))
        }

        // Perbarui rekor bestStreak jika streak saat ini melampaui rekor sebelumnya
        val updatedLogs = habitDao.getLogsForHabitOnce(habitId).map { it.completedDate }
        val newCurrentStreak = calculateCurrentStreak(updatedLogs, date)
        val habit = habitDao.getHabitByIdOnce(habitId)
        if (habit != null && newCurrentStreak > habit.bestStreak) {
            habitDao.updateBestStreak(habitId, newCurrentStreak)
        }
    }

    // --- CRUD Kebiasaan ---
    suspend fun getHabitByIdOnce(habitId: Int): HabitEntity? = habitDao.getHabitByIdOnce(habitId)

    suspend fun insertHabit(habit: HabitEntity): Int {
        return habitDao.insertHabit(habit).toInt()
    }

    suspend fun updateHabit(habit: HabitEntity) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.deleteHabit(habit)
    }

    private val indonesianQuotes = listOf(
        Pair("Disiplin kecil yang dilakukan setiap hari adalah kunci hasil besar di masa depan.", "Pengingat Rutinitas"),
        Pair("Sukses tidak datang dari apa yang Anda lakukan sesekali, tetapi dari apa yang Anda lakukan secara konsisten.", "Marie Forleo"),
        Pair("Perjalanan seribu mil dimulai dengan satu langkah kecil.", "Lao Tzu"),
        Pair("Masa depan tergantung pada apa yang Anda lakukan hari ini.", "Mahatma Gandhi"),
        Pair("Kunci keberhasilan adalah fokus pada tujuan, bukan pada hambatan.", "Anonim"),
        Pair("Kebiasaan baik hari ini adalah investasi terbaik untuk masa depanmu.", "Pengingat Rutinitas"),
        Pair("Jangan menunda apa yang bisa kamu kerjakan hari ini untuk besok.", "Benjamin Franklin"),
        Pair("Kemenangan terbesar adalah mampu mengalahkan rasa malas dalam diri sendiri.", "Plato"),
        Pair("Hasil luar biasa datang dari konsistensi melakukan hal-hal sederhana.", "Atomic Habits"),
        Pair("Setiap hari baru adalah kesempatan baru untuk menjadi versi terbaik dari dirimu.", "Anonim"),
        Pair("Kelemahan terbesar kita adalah menyerah. Cara paling pasti untuk sukses adalah selalu mencoba satu kali lagi.", "Thomas Edison"),
        Pair("Impian tidak akan bekerja kecuali Anda yang bekerja mengusahakannya.", "John C. Maxwell"),
        Pair("Jadikan kebiasaan positif sebagai bagian dari identitas dirimu.", "Pengingat Rutinitas"),
        Pair("Satu jam yang kamu habiskan untuk membangun kebiasaan hari ini akan mempermudah hidupmu esok hari.", "Anonim"),
        Pair("Keberhasilan adalah hasil dari usaha kecil yang diulangi hari demi hari.", "Robert Collier")
    )

    // --- Kutipan Motivasi Harian Bahasa Indonesia (API + Cache Room Offline) ---
    suspend fun getDailyQuote(
        today: LocalDate = LocalDate.now(),
        forceRefresh: Boolean = false
    ): QuoteEntity {
        val todayStr = today.toString()
        val cached = habitDao.getCachedQuote()

        if (!forceRefresh && cached != null && cached.fetchedDate == todayStr) {
            // Jika cache bahasa Inggris, paksa ganti ke bahasa Indonesia
            if (!isEnglishText(cached.content)) {
                return cached
            }
        }

        return try {
            val response = quoteApiService.getTodayQuote()
            val firstQuote = response.firstOrNull()
            if (firstQuote != null && firstQuote.quoteText.isNotBlank()) {
                val rawText = firstQuote.quoteText
                val (finalContent, finalAuthor) = if (isEnglishText(rawText)) {
                    getRandomIndonesianQuote(todayStr, forceRefresh)
                } else {
                    Pair(rawText, firstQuote.author)
                }

                val freshEntity = QuoteEntity(
                    id = 1,
                    content = finalContent,
                    author = finalAuthor,
                    fetchedDate = todayStr
                )
                habitDao.insertQuote(freshEntity)
                freshEntity
            } else {
                cached?.takeIf { !isEnglishText(it.content) } ?: getIndonesianQuoteEntity(todayStr, forceRefresh)
            }
        } catch (e: Exception) {
            cached?.takeIf { !isEnglishText(it.content) } ?: getIndonesianQuoteEntity(todayStr, forceRefresh)
        }
    }

    private suspend fun getIndonesianQuoteEntity(todayStr: String, forceRefresh: Boolean): QuoteEntity {
        val (content, author) = getRandomIndonesianQuote(todayStr, forceRefresh)
        val entity = QuoteEntity(
            id = 1,
            content = content,
            author = author,
            fetchedDate = todayStr
        )
        habitDao.insertQuote(entity)
        return entity
    }

    private fun getRandomIndonesianQuote(todayStr: String, forceRefresh: Boolean): Pair<String, String> {
        val index = if (forceRefresh) {
            (0 until indonesianQuotes.size).random()
        } else {
            Math.abs(todayStr.hashCode()) % indonesianQuotes.size
        }
        return indonesianQuotes[index]
    }

    private fun isEnglishText(text: String): Boolean {
        val englishWords = setOf("the", "is", "are", "you", "dream", "and", "that", "this", "to", "in", "of", "it", "with", "for", "not", "on", "be", "have", "do", "will", "your", "can", "only", "alone", "together", "reality", "a", "i")
        val words = text.lowercase().split(Regex("\\W+"))
        val count = words.count { it in englishWords }
        return count >= 2
    }

    private fun fallbackQuote(todayStr: String): QuoteEntity {
        return QuoteEntity(
            id = 1,
            content = "Disiplin kecil yang dilakukan setiap hari adalah kunci hasil besar di masa depan.",
            author = "Habit Tracker",
            fetchedDate = todayStr
        )
    }

    // --- Logika Perhitungan Current Streak (Dapat Diuji Unit Test) ---
    fun calculateCurrentStreak(
        completedDates: List<String>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (completedDates.isEmpty()) return 0
        val dateSet = completedDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()

        // Mulai hitung dari hari ini jika sudah dicentang, atau dari kemarin jika hari ini belum dicentang
        var checkDate = when {
            today in dateSet -> today
            today.minusDays(1) in dateSet -> today.minusDays(1)
            else -> return 0
        }

        var streak = 0
        while (checkDate in dateSet) {
            streak++
            checkDate = checkDate.minusDays(1)
        }
        return streak
    }

    // --- Logika Perhitungan Best Streak ---
    fun calculateBestStreak(completedDates: List<String>): Int {
        val sortedDates = completedDates
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .distinct()
            .sorted()

        if (sortedDates.isEmpty()) return 0

        var maxStreak = 1
        var currentRun = 1

        for (i in 1 until sortedDates.size) {
            if (sortedDates[i] == sortedDates[i - 1].plusDays(1)) {
                currentRun++
                if (currentRun > maxStreak) maxStreak = currentRun
            } else {
                currentRun = 1
            }
        }
        return maxStreak
    }

    // --- Pemetaan Indikator 7 Hari (Senin - Minggu) ---
    private fun buildWeeklyConsistency(
        completedDateSet: Set<String>,
        today: LocalDate
    ): List<DayConsistency> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

        return (0..6).map { offset ->
            val date = monday.plusDays(offset.toLong())
            val dateIso = date.toString()
            val status = when {
                dateIso in completedDateSet -> DayStatus.COMPLETED
                date.isBefore(today) -> DayStatus.MISSED
                else -> DayStatus.UPCOMING
            }
            DayConsistency(
                dayLabel = dayLabels[offset],
                dateIso = dateIso,
                status = status
            )
        }
    }
}