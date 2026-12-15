package io.github.turhe123.dailyhabitstreaks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private val t = 20000L

    @Test fun streak_counts_days_ending_today() =
        assertEquals(3, HabitLogic.currentStreak(setOf(t, t - 1, t - 2), t))

    @Test fun streak_survives_when_today_not_ticked() =
        assertEquals(2, HabitLogic.currentStreak(setOf(t - 1, t - 2), t))

    @Test fun streak_is_zero_when_yesterday_missing() =
        assertEquals(0, HabitLogic.currentStreak(setOf(t - 2, t - 3), t))

    @Test fun streak_empty_is_zero() = assertEquals(0, HabitLogic.currentStreak(emptySet(), t))

    @Test fun future_dates_do_not_extend_streak() =
        assertEquals(1, HabitLogic.currentStreak(setOf(t, t + 1, t + 2), t))

    @Test fun huge_and_negative_dates_do_not_crash() {
        val d = setOf(Long.MAX_VALUE, Long.MIN_VALUE, -5L)
        assertEquals(0, HabitLogic.currentStreak(d, t))
        assertEquals(1, HabitLogic.bestStreak(setOf(Long.MAX_VALUE, Long.MIN_VALUE)))
    }

    @Test fun best_streak_uses_all_dates() {
        assertEquals(4, HabitLogic.bestStreak(setOf(1, 2, 3, 4, 10, 11, 20)))
        assertEquals(0, HabitLogic.bestStreak(emptySet()))
    }

    @Test fun untick_today_reduces_streak() {
        val after = HabitLogic.toggle(setOf(t, t - 1), t, t)
        assertEquals(setOf(t - 1), after)
        assertEquals(1, HabitLogic.currentStreak(after, t))
    }

    @Test fun toggle_ignores_future_and_old_days() {
        val d = setOf(t)
        assertEquals(d, HabitLogic.toggle(d, t + 1, t))
        assertEquals(d, HabitLogic.toggle(d, t - 7, t))
        assertEquals(setOf(t, t - 6), HabitLogic.toggle(d, t - 6, t))
    }

    @Test fun last_seven_days_are_oldest_first() =
        assertEquals((t - 6..t).toList(), HabitLogic.lastSevenDays(t))

    @Test fun name_rules() {
        assertNull(HabitLogic.nameError("Read", emptyList()))
        assertEquals(HabitLogic.LENGTH_ERROR, HabitLogic.nameError("", emptyList()))
        assertEquals(HabitLogic.LENGTH_ERROR, HabitLogic.nameError("   ", emptyList()))
        assertEquals(HabitLogic.LENGTH_ERROR, HabitLogic.nameError("a".repeat(41), emptyList()))
        assertNull(HabitLogic.nameError("a".repeat(40), emptyList()))
        assertNull(HabitLogic.nameError("  " + "a".repeat(40) + "  ", emptyList()))
    }

    @Test fun duplicate_names_ignore_case_and_spaces() {
        assertEquals(HabitLogic.DUPLICATE_ERROR, HabitLogic.nameError("read", listOf("Read")))
        assertEquals(HabitLogic.DUPLICATE_ERROR, HabitLogic.nameError(" READ ", listOf("Read")))
        assertNull(HabitLogic.nameError("Run", listOf("Read")))
    }

    @Test fun clean_name_trims_and_collapses_whitespace() =
        assertEquals("Read a book", HabitLogic.cleanName("  Read \t a\nbook "))

    @Test fun labels_are_singular_or_plural() {
        assertEquals("Streak: 0 days", HabitLogic.streakLabel(0))
        assertEquals("Streak: 1 day", HabitLogic.streakLabel(1))
        assertEquals("Streak: 4 days", HabitLogic.streakLabel(4))
    }

    @Test fun storage_round_trips() {
        val h = listOf(Habit(1, "Read", setOf(5, 6)), Habit(2, "Run", emptySet()))
        assertEquals(h, HabitLogic.decode(HabitLogic.encode(h)))
    }

    @Test fun decode_skips_malformed_input() {
        assertTrue(HabitLogic.decode("").isEmpty())
        assertTrue(HabitLogic.decode("garbage\n\n\tx\nabc\t1\tName").isEmpty())
        val r = HabitLogic.decode("3\t1,x,2\tOk\nbad line")
        assertEquals(listOf(Habit(3, "Ok", setOf(1, 2))), r)
        assertFalse(r.isEmpty())
    }
}
