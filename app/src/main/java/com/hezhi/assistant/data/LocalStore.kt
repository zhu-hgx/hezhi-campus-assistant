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
        val arr = readArray("courses.json") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(Course.fromJson(it)) }
            }
        }
    }

    @Synchronized
    fun saveCourses(courses: List<Course>) {
        writeArray("courses.json", JSONArray().apply { courses.forEach { put(it.toJson()) } })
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
}
