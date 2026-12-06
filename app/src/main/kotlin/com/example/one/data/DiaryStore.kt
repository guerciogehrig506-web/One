package com.example.one.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object DiaryStore {
    private const val FILE_NAME = "diary.json"

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context, includeDeleted: Boolean = false): MutableList<DiaryEntry> {
        val f = file(context)
        if (!f.exists()) return mutableListOf()
        val text = f.readText()
        if (text.isBlank()) return mutableListOf()
        val arr = JSONArray(text)
        val list = mutableListOf<DiaryEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val deleted = o.optBoolean("deleted")
            if (deleted && !includeDeleted) continue
            val createdAt = o.optLong("createdAt")
            val images = mutableListOf<String>()
            o.optJSONArray("images")?.let { array ->
                for (index in 0 until array.length()) {
                    images.add(array.getString(index))
                }
            }
            list.add(
                DiaryEntry(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    content = o.optString("content"),
                    createdAt = createdAt,
                    mood = o.optString("mood"),
                    weather = o.optString("weather"),
                    tags = o.optString("tags"),
                    favorite = o.optBoolean("favorite"),
                    pinned = o.optBoolean("pinned"),
                    updatedAt = o.optLong("updatedAt", createdAt),
                    images = images,
                    deleted = deleted
                )
            )
        }
        list.sortWith(
            compareByDescending<DiaryEntry> { it.pinned }.thenByDescending { it.updatedAt }
        )
        return list
    }

    fun saveAll(context: Context, list: List<DiaryEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            val o = JSONObject()
            o.put("id", e.id)
            o.put("title", e.title)
            o.put("content", e.content)
            o.put("createdAt", e.createdAt)
            o.put("mood", e.mood)
            o.put("weather", e.weather)
            o.put("tags", e.tags)
            o.put("favorite", e.favorite)
            o.put("pinned", e.pinned)
            o.put("updatedAt", e.updatedAt)
            o.put("images", JSONArray().apply { e.images.forEach { put(it) } })
            o.put("deleted", e.deleted)
            arr.put(o)
        }
        file(context).writeText(arr.toString())
    }

    /** 将外部图片复制到应用私有目录，避免系统回收 URI 权限后图片丢失。 */
    fun importImage(context: Context, uri: Uri): String? {
        val directory = File(context.filesDir, "diary_images")
        if (!directory.exists() && !directory.mkdirs()) return null
        val target = File(directory, "${UUID.randomUUID()}.image")
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                target.outputStream().use { output -> source.copyTo(output) }
            }
            target.absolutePath
        } catch (_: Exception) {
            target.delete()
            null
        }
    }

    fun add(context: Context, entry: DiaryEntry) {
        val list = loadAll(context, includeDeleted = true)
        list.add(entry)
        saveAll(context, list)
    }

    /** 软删除：移入回收站 */
    fun delete(context: Context, id: Long) {
        val list = loadAll(context, includeDeleted = true)
        list.firstOrNull { it.id == id }?.deleted = true
        saveAll(context, list)
    }

    /** 从回收站恢复 */
    fun restore(context: Context, id: Long) {
        val list = loadAll(context, includeDeleted = true)
        list.firstOrNull { it.id == id }?.deleted = false
        saveAll(context, list)
    }

    /** 彻底删除单条 */
    fun purge(context: Context, id: Long) {
        val list = loadAll(context, includeDeleted = true)
        list.removeAll { it.id == id }
        saveAll(context, list)
    }
}
