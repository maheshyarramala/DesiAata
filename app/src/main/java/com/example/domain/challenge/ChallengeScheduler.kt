package com.example.domain.challenge

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

data class ChallengePeriodWindow(
    val periodKey: String,
    val startsAtEpochMs: Long,
    val expiresAtEpochMs: Long
)

/**
 * Deterministic offline schedule builder derived strictly from local calendar date and TimeZone.
 * Uses java.util.Calendar for full minSdk 24 compatibility (no java.time desugaring required).
 */
@Singleton
class ChallengeScheduler @Inject constructor() {

    fun dailyWindow(
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): ChallengePeriodWindow {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val end = cal.timeInMillis
        val key = String.format(Locale.US, "DAY_%04d-%02d-%02d", year, month, day)
        return ChallengePeriodWindow(key, start, end)
    }

    fun weeklyWindow(
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): ChallengePeriodWindow {
        val cal = Calendar.getInstance(timeZone).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val currentDow = get(Calendar.DAY_OF_WEEK)
            val daysFromMonday = (currentDow - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_MONTH, -daysFromMonday)
        }
        val start = cal.timeInMillis
        val weekYear = cal.get(Calendar.YEAR)
        val weekNum = cal.get(Calendar.WEEK_OF_YEAR)
        cal.add(Calendar.DAY_OF_MONTH, 7)
        val end = cal.timeInMillis
        val key = String.format(Locale.US, "WEEK_%04d-W%02d", weekYear, weekNum)
        return ChallengePeriodWindow(key, start, end)
    }

    fun specialWindow(): ChallengePeriodWindow = ChallengePeriodWindow(
        periodKey = "SPECIAL_ALL_TIME",
        startsAtEpochMs = 0L,
        expiresAtEpochMs = Long.MAX_VALUE / 2
    )

    fun selectDailyChallenges(
        window: ChallengePeriodWindow,
        count: Int = 3
    ): List<ChallengeDefinition> {
        val seed = stableHash("DESIAATA_DAILY_${window.periodKey}")
        val pool = ChallengeCatalog.DAILY_POOL
        val easyPool = pool.filter { it.difficulty == ChallengeDifficulty.EASY }
        val medPool = pool.filter { it.difficulty == ChallengeDifficulty.MEDIUM }
        val hardPool = pool.filter { it.difficulty == ChallengeDifficulty.HARD }
        val rng = Random(seed)

        val picked = mutableListOf<ChallengeDefinition>()
        if (easyPool.isNotEmpty()) picked += easyPool[rng.nextInt(easyPool.size)]
        if (medPool.isNotEmpty() && picked.size < count) picked += medPool[rng.nextInt(medPool.size)]
        if (hardPool.isNotEmpty() && picked.size < count) picked += hardPool[rng.nextInt(hardPool.size)]

        val remaining = pool.filter { it !in picked }.shuffled(rng)
        for (def in remaining) {
            if (picked.size >= count) break
            picked += def
        }
        return picked
    }

    fun selectWeeklyChallenges(
        window: ChallengePeriodWindow,
        count: Int = 3
    ): List<ChallengeDefinition> {
        val seed = stableHash("DESIAATA_WEEKLY_${window.periodKey}")
        val rng = Random(seed)
        return ChallengeCatalog.WEEKLY_POOL.shuffled(rng).take(count)
    }

    fun generateInstancesForPlayer(
        playerId: String,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ChallengeInstance> {
        val dayWindow = dailyWindow(nowEpochMs, timeZone)
        val weekWindow = weeklyWindow(nowEpochMs, timeZone)
        val specialWin = specialWindow()

        val dailyDefs = selectDailyChallenges(dayWindow, count = 3)
        val weeklyDefs = selectWeeklyChallenges(weekWindow, count = 3)
        val specialDefs = ChallengeCatalog.SPECIAL_CHALLENGES

        return buildList {
            dailyDefs.forEach { add(toInstance(it, playerId, dayWindow)) }
            weeklyDefs.forEach { add(toInstance(it, playerId, weekWindow)) }
            specialDefs.forEach { add(toInstance(it, playerId, specialWin)) }
        }
    }

    private fun toInstance(
        def: ChallengeDefinition,
        playerId: String,
        window: ChallengePeriodWindow
    ): ChallengeInstance = ChallengeInstance(
        challengeId = "${playerId}_${window.periodKey}_${def.definitionId}",
        definitionId = def.definitionId,
        playerId = playerId,
        period = def.period,
        periodKey = window.periodKey,
        gameId = def.gameId,
        title = def.title,
        description = def.description,
        objectiveType = def.objectiveType,
        difficulty = def.difficulty,
        aiDifficulty = def.aiDifficulty,
        playedRoleTag = def.playedRoleTag,
        targetCount = def.targetCount,
        currentProgress = 0,
        pointsValue = def.pointsValue,
        status = ChallengeStatus.AVAILABLE,
        rewardType = def.rewardType,
        rewardKey = def.rewardKey,
        rewardLabel = def.rewardLabel,
        rewardClaimed = false,
        startsAtEpochMs = window.startsAtEpochMs,
        expiresAtEpochMs = window.expiresAtEpochMs,
        completedAtEpochMs = null
    )

    private fun stableHash(input: String): Long {
        var h = 1125899906842597L
        for (c in input) {
            h = 31L * h + c.code.toLong()
        }
        return h
    }
}
