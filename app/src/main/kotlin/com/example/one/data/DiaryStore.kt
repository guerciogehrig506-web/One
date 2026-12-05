package com.example.one.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object DiaryStore {
    private const val FILE_NAME = "diary.json"

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context): MutableList<DiaryEntry> {
        val f = file(context)
        if (!f.exists()) return mutableListOf()
        val text = f.readText()
        if (text.isBlank()) return mutableListOf()
        val arr = JSONArray(text)
        val list = mutableListOf<DiaryEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                DiaryEntry(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    content = o.optString("content"),
                    createdAt = o.optLong("createdAt"),
                    mood = o.optString("mood"),
                    weather = o.optString("weather"),
                    tags = o.optString("tags"),
                    favorite = o.optBoolean("favorite")
                )
            )
        }
        list.sortByDescending { it.createdAt }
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
            arr.put(o)
        }
        file(context).writeText(arr.toString())
    }

    fun add(context: Context, entry: DiaryEntry) {
        val list = loadAll(context)
        list.add(entry)
        saveAll(context, list)
    }

    fun delete(context: Context, id: Long) {
        val list = loadAll(context)
        list.removeAll { it.id == id }
        saveAll(context, list)
    }
}
