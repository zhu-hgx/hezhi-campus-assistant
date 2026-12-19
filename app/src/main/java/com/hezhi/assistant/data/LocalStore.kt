package com.hezhi.assistant.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 极简本地持久化：每类数据一个 JSON 文件，写入采用「临时文件 + rename」，
 * 不依赖数据库。文件位于应用私有目录（或回归自检使用的隔离目录）。
 */
class LocalStore(private val dir: File) {
    init {
        if (!dir.exists()) dir.mkdirs()
    }

    private fun file(name: String) = File(dir, name)

    private fun readArray(name: String): JSONArray? {
        val f = file(name)
        if (!f.isFile) return null
        return runCatching { JSONArray(f.readText(Charsets.UTF_8)) }.getOrNull()
    }

    private fun writeArray(name: String, array: JSONArray) {
        synchronized(this) {
            val target = file(name)
            val tmp = File(dir, "$name.tmp")
            tmp.writeText(array.toString(), Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeText(array.toString(), Charsets.UTF_8)
                tmp.delete()
            }
            // 仅当前用户可读
            runCatching { target.setReadable(false, false); target.setReadable(true, true) }
        }
    }

    @Synchronized
    fun loadCourses(): List<Course> {
        // 多课表数据一旦写入，旧课程文件只作为迁移来源保留。
        readArray(TIMETABLES_FILE)?.let { arr ->
            return parseTimetables(arr).firstOrNull { it.isCurrent }?.courses.orEmpty()
        }
        return loadLegacyCourses()
    }

    private fun loadLegacyCourses(): List<Course> {
        val arr = readArray("courses.json") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(Course.fromJson(it)) }
            }
        }
    }

    @Synchronized
    fun saveCourses(courses: List<Course>) {
        val arr = readArray(TIMETABLES_FILE)
        if (arr != null) {
            val timetables = parseTimetables(arr).toMutableList()
            val index = timetables.indexOfFirst { it.isCurrent }.let { if (it >= 0) it else 0 }
            if (timetables.isNotEmpty()) {
                val table = timetables[index]
                timetables[index] = table.copy(
                    courses = courses.map { it.copy(timetableId = table.id) },
                    totalWeeks = TimetableRules.totalWeeks(courses),
                    updatedAt = System.currentTimeMillis(),
                )
                writeTimetables(timetables)
                return
            }
        }
        writeArray("courses.json", JSONArray().apply { courses.forEach { put(it.toJson()) } })
    }

    @Synchronized
    fun loadTimetables(): List<Timetable> {
        val arr = readArray(TIMETABLES_FILE)
        if (arr != null) return parseTimetables(arr)

        val legacy = loadLegacyCourses()
        if (legacy.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val id = newId("timetable")
        val courses = legacy.map { it.copy(timetableId = id) }
        val migrated = Timetable(
            id = id,
            name = "课程表",
            semesterStart = loadSetting("semester_start"),
            totalWeeks = TimetableRules.totalWeeks(courses),
            isCurrent = true,
            source = CourseSources.LEGACY,
            createdAt = now,
            updatedAt = now,
            courses = courses,
        )
        writeTimetables(listOf(migrated))
        return listOf(migrated)
    }

    @Synchronized
    fun saveTimetables(timetables: List<Timetable>) {
        writeTimetables(timetables)
    }

    @Synchronized
    fun loadCurrentCourses(): List<Course> =
        loadTimetables().firstOrNull { it.isCurrent }?.courses.orEmpty()

    /** 兼容旧的小组件、提醒和教务中心读取方式。 */
    @Synchronized
    fun loadCurrentSemesterStart(): String? =
        loadTimetables().firstOrNull { it.isCurrent }?.semesterStart
            ?: loadSetting("semester_start")

    private fun writeTimetables(timetables: List<Timetable>) {
        val normalized = normalizeTimetables(timetables)
        writeArray(
            TIMETABLES_FILE,
            JSONArray().apply { normalized.forEach { put(it.toJson()) } },
        )
    }

    private fun parseTimetables(arr: JSONArray): List<Timetable> {
        val tables = buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(Timetable.fromJson(it)) }
            }
        }
        return normalizeTimetables(tables)
    }

    private fun normalizeTimetables(timetables: List<Timetable>): List<Timetable> {
        if (timetables.isEmpty()) return emptyList()
        var currentFound = false
        val normalized = timetables.map { table ->
            val tab = if (table.id.isBlank()) table.copy(id = newId("timetable")) else table
            val courses = tab.courses.map { it.copy(timetableId = tab.id) }
            val current = if (!currentFound && tab.isCurrent) {
                currentFound = true
                true
            } else {
                false
            }
            tab.copy(
                courses = courses,
                totalWeeks = TimetableRules.totalWeeks(courses),
                isCurrent = current,
            )
        }
        if (currentFound) return normalized
        return normalized.mapIndexed { index, table ->
            if (index == 0) table.copy(isCurrent = true) else table
        }
    }

    @Synchronized
    fun loadDemoTodos(): List<TodoTask> {
        val arr = readArray("demo_todos.json") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(TodoTask.fromJson(it)) }
            }
        }
    }

    @Synchronized
    fun saveDemoTodos(items: List<TodoTask>) {
        writeArray("demo_todos.json", JSONArray().apply { items.forEach { put(it.toJson()) } })
    }

    fun clearDemoTodos() {
        file("demo_todos.json").delete()
    }

    // ------------------------------------------------------------------ 设置

    @Synchronized
    fun loadSetting(key: String): String? {
        val f = file("settings.json")
        if (!f.isFile) return null
        return runCatching {
            JSONObject(f.readText(Charsets.UTF_8)).optString(key).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    @Synchronized
    fun saveSetting(key: String, value: String?) {
        val f = file("settings.json")
        val obj = runCatching {
            if (f.isFile) JSONObject(f.readText(Charsets.UTF_8)) else JSONObject()
        }.getOrElse { JSONObject() }
        if (value.isNullOrBlank()) {
            obj.remove(key)
        } else {
            obj.put(key, value)
        }
        val text = obj.toString()
        val tmp = File(dir, "settings.json.tmp")
        synchronized(this) {
            tmp.writeText(text, Charsets.UTF_8)
            if (f.exists()) f.delete()
            if (!tmp.renameTo(f)) {
                f.writeText(text, Charsets.UTF_8)
                tmp.delete()
            }
            runCatching { f.setReadable(false, false); f.setReadable(true, true) }
        }
    }

    private companion object {
        const val TIMETABLES_FILE = "timetables.json"
    }
}
