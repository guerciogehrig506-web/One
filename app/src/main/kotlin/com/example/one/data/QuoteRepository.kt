package com.example.one.data

import java.util.Calendar
import kotlin.random.Random

object QuoteRepository {
    private val quotes = listOf(
        "把今天过好，就是对未来最温柔的承诺。",
        "慢一点也没关系，你一直在自己的路上前进。",
        "生活或许平凡，但每一个认真生活的瞬间都在闪光。",
        "愿你眼里有光，心中有爱，所行皆坦途。",
        "不必急着成为谁，先好好拥抱此刻的自己。",
        "所有默默努力的日子，都会成为未来的底气。",
        "风会记得花香，岁月会记得你的坚持。",
        "今天也要记得，给自己一点耐心和温柔。",
        "偶尔的停下不是退缩，而是为了更好地出发。",
        "你写下的每一个字，都在替时光保存温度。",
        "别因一片乌云，忘记整片天空的辽阔。",
        "小小的进步，也值得被认真庆祝。",
        "心里有热爱，寻常的日子也会有回声。",
        "允许一切发生，也相信自己有重新出发的力量。",
        "那些看似不起波澜的日复一日，会让人看到坚持的意义。",
        "与其追赶别人的脚步，不如走稳自己的每一步。",
        "把烦恼留在昨天，把期待种进今天。",
        "你无需完美，真实而认真地生活就已经很好。",
        "每一份真诚的记录，都是与自己的内心相逢。",
        "长路有灯火，日常有欢喜，未来有可期。"
    )

    /** 同一天始终返回同一条语录。 */
    fun daily(): String {
        val today = Calendar.getInstance()
        val dayNumber = today.get(Calendar.YEAR) * 366 + today.get(Calendar.DAY_OF_YEAR)
        return quotes[Math.floorMod(dayNumber, quotes.size)]
    }

    fun random(excluding: String? = null): String {
        return quotes.filter { it != excluding }.ifEmpty { quotes }.random(Random.Default)
    }
}
