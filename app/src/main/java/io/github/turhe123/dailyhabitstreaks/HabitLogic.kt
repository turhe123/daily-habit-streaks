package io.github.turhe123.dailyhabitstreaks

data class Habit(val id: Long, val name: String, val dates: Set<Long>)

/** Pure habit rules. Days are epoch-day numbers (days since 1970-01-01). */
object HabitLogic {
    const val MAX_NAME = 40
    const val DUPLICATE_ERROR = "Enter a different name"
    const val LENGTH_ERROR = "Enter a name of 1 to 40 characters"
    const val WEEK = 7

    fun cleanName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    /** Returns an error message, or null when [raw] is a valid new name next to [others]. */
    fun nameError(raw: String, others: List<String>): String? {
        val name = cleanName(raw)
        if (name.isEmpty() || name.length > MAX_NAME) return LENGTH_ERROR
        if (others.any { it.equals(name, ignoreCase = true) }) return DUPLICATE_ERROR
        return null
    }

    /** Consecutive days ending today, or ending yesterday when today is not ticked. */
    fun currentStreak(dates: Set<Long>, today: Long): Int {
        var day = if (today in dates) today else today - 1
        var count = 0
        while (day in dates) {
            count++
            day--
        }
        return count
    }

    fun bestStreak(dates: Set<Long>): Int {
        var best = 0
        for (d in dates) {
            if (d == Long.MIN_VALUE || (d - 1) !in dates) {
                var run = 1
                var next = d
                while (next != Long.MAX_VALUE && (next + 1) in dates) {
                    run++
                    next++
                }
                if (run > best) best = run
            }
        }
        return best
    }

    fun canToggle(day: Long, today: Long): Boolean = day <= today && day > today - WEEK

    fun toggle(dates: Set<Long>, day: Long, today: Long): Set<Long> = when {
        !canToggle(day, today) -> dates
        day in dates -> dates - day
        else -> dates + day
    }

    fun lastSevenDays(today: Long): List<Long> = (today - WEEK + 1..today).toList()

    fun streakLabel(days: Int): String = "Streak: $days " + if (days == 1) "day" else "days"

    fun encode(habits: List<Habit>): String =
        habits.joinToString("\n") { "${it.id}\t${it.dates.sorted().joinToString(",")}\t${it.name}" }

    fun decode(text: String): List<Habit> = text.lines().mapNotNull { line ->
        val parts = line.split('\t', limit = 3)
        if (parts.size < 3) return@mapNotNull null
        val id = parts[0].toLongOrNull() ?: return@mapNotNull null
        val name = cleanName(parts[2]).take(MAX_NAME)
        if (name.isEmpty()) return@mapNotNull null
        val dates = parts[1].split(',').mapNotNull { it.toLongOrNull() }.toSet()
        Habit(id, name, dates)
    }
}
