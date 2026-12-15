package io.github.turhe123.dailyhabitstreaks

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.io.File

class HabitViewModel(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "habits.txt")
    var habits by mutableStateOf(load())
        private set

    private fun load(): List<Habit> = try {
        if (file.exists()) HabitLogic.decode(file.readText()) else emptyList()
    } catch (e: java.io.IOException) {
        emptyList()
    }

    private fun update(list: List<Habit>) {
        habits = list
        try {
            file.writeText(HabitLogic.encode(list))
        } catch (e: java.io.IOException) {
            // Keep working in memory if the disk is full.
        }
    }

    /** Returns an error message, or null when the habit was added. */
    fun add(raw: String): String? {
        val error = HabitLogic.nameError(raw, habits.map { it.name })
        if (error == null) {
            val id = (habits.maxOfOrNull { it.id } ?: 0L) + 1
            update(habits + Habit(id, HabitLogic.cleanName(raw), emptySet()))
        }
        return error
    }

    fun rename(id: Long, raw: String): String? {
        val error = HabitLogic.nameError(raw, habits.filter { it.id != id }.map { it.name })
        if (error == null) update(habits.map { if (it.id == id) it.copy(name = HabitLogic.cleanName(raw)) else it })
        return error
    }

    fun delete(id: Long) = update(habits.filter { it.id != id })

    fun toggle(id: Long, day: Long, today: Long) =
        update(habits.map { if (it.id == id) it.copy(dates = HabitLogic.toggle(it.dates, day, today)) else it })
}
