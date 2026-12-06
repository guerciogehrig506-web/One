package com.example.one.data

import java.util.Calendar
import kotlin.random.Random

data class Quote(
    val text: String,
    val source: String = ""
)

object QuoteRepository {
    private val quotes = listOf(
        // 温暖短句
        Quote("把今天过好，就是对未来最温柔的承诺。"),
        Quote("慢一点也没关系，你一直在自己的路上前进。"),
        Quote("生活或许平凡，但每一个认真生活的瞬间都在闪光。"),
        Quote("愿你眼里有光，心中有爱，所行皆坦途。"),
        Quote("不必急着成为谁，先好好拥抱此刻的自己。"),
        Quote("所有默默努力的日子，都会成为未来的底气。"),
        Quote("风会记得花香，岁月会记得你的坚持。"),
        Quote("今天也要记得，给自己一点耐心和温柔。"),
        Quote("偶尔的停下不是退缩，而是为了更好地出发。"),
        Quote("你写下的每一个字，都在替时光保存温度。"),
        Quote("别因一片乌云，忘记整片天空的辽阔。"),
        Quote("小小的进步，也值得被认真庆祝。"),
        Quote("心里有热爱，寻常的日子也会有回声。"),
        Quote("允许一切发生，也相信自己有重新出发的力量。"),
        Quote("与其追赶别人的脚步，不如走稳自己的每一步。"),
        Quote("把烦恼留在昨天，把期待种进今天。"),
        Quote("你无需完美，真实而认真地生活就已经很好。"),
        Quote("每一份真诚的记录，都是与自己的内心相逢。"),
        Quote("长路有灯火，日常有欢喜，未来有可期。"),
        Quote("愿你今天的疲惫，都能被一夜好梦轻轻接住。"),

        // 英语与西方名言
        Quote("Where there is a will, there is a way.", "英语谚语"),
        Quote("Actions speak louder than words.", "英语谚语"),
        Quote("Knowledge is power.", "弗朗西斯·培根"),
        Quote("Time is money.", "本杰明·富兰克林"),
        Quote("No cross, no crown.", "威廉·佩恩"),
        Quote("The unexamined life is not worth living.", "苏格拉底"),
        Quote("I think, therefore I am.", "勒内·笛卡尔"),
        Quote("Hope is a waking dream.", "亚里士多德"),
        Quote("Happiness depends upon ourselves.", "亚里士多德"),
        Quote("Knowing yourself is the beginning of all wisdom.", "亚里士多德"),
        Quote("Life is short, art long.", "希波克拉底"),
        Quote("While there is life there is hope.", "西塞罗"),
        Quote("A room without books is like a body without a soul.", "西塞罗"),
        Quote("Doubt is the origin of wisdom.", "勒内·笛卡尔"),
        Quote("The greatest wealth is to live content with little.", "柏拉图"),
        Quote("The journey of a thousand miles begins with one step.", "老子"),
        Quote("The best preparation for tomorrow is doing your best today.", "H. Jackson Brown Jr."),
        Quote("Genius is one percent inspiration and ninety-nine percent perspiration.", "托马斯·爱迪生"),
        Quote("There is no substitute for hard work.", "托马斯·爱迪生"),
        Quote("Grow old along with me! The best is yet to be.", "罗伯特·勃朗宁"),

        // 名人名言
        Quote("世界上只有一种真正的英雄主义，就是认清生活的真相后依然热爱生活。", "罗曼·罗兰"),
        Quote("凡是过往，皆为序章。", "莎士比亚《暴风雨》"),
        Quote("黑夜无论怎样悠长，白昼总会到来。", "莎士比亚《麦克白》"),
        Quote("一个人可以被毁灭，但不能被打败。", "海明威《老人与海》"),
        Quote("如果你因失去了太阳而流泪，那么你也将失去群星。", "泰戈尔《飞鸟集》"),
        Quote("今天所做之事勿候明天，自己所做之事勿候他人。", "歌德"),
        Quote("天行健，君子以自强不息。", "《周易》"),
        Quote("地势坤，君子以厚德载物。", "《周易》"),
        Quote("己所不欲，勿施于人。", "《论语》"),
        Quote("知之者不如好之者，好之者不如乐之者。", "《论语》"),
        Quote("学而不思则罔，思而不学则殆。", "《论语》"),
        Quote("三人行，必有我师焉。", "《论语》"),
        Quote("不积跬步，无以至千里；不积小流，无以成江海。", "《荀子·劝学》"),
        Quote("业精于勤，荒于嬉；行成于思，毁于随。", "韩愈《进学解》"),
        Quote("古之立大事者，不惟有超世之才，亦必有坚忍不拔之志。", "苏轼"),

        // 古诗词
        Quote("路漫漫其修远兮，吾将上下而求索。", "屈原《离骚》"),
        Quote("长风破浪会有时，直挂云帆济沧海。", "李白《行路难》"),
        Quote("天生我材必有用，千金散尽还复来。", "李白《将进酒》"),
        Quote("会当凌绝顶，一览众山小。", "杜甫《望岳》"),
        Quote("读书破万卷，下笔如有神。", "杜甫《奉赠韦左丞丈二十二韵》"),
        Quote("山重水复疑无路，柳暗花明又一村。", "陆游《游山西村》"),
        Quote("纸上得来终觉浅，绝知此事要躬行。", "陆游《冬夜读书示子聿》"),
        Quote("沉舟侧畔千帆过，病树前头万木春。", "刘禹锡《酬乐天扬州初逢席上见赠》"),
        Quote("海内存知己，天涯若比邻。", "王勃《送杜少府之任蜀州》"),
        Quote("不畏浮云遮望眼，自缘身在最高层。", "王安石《登飞来峰》"),
        Quote("千磨万击还坚劲，任尔东西南北风。", "郑燮《竹石》"),
        Quote("腹有诗书气自华。", "苏轼《和董传留别》"),
        Quote("博观而约取，厚积而薄发。", "苏轼《稼说送张琥》"),
        Quote("问渠那得清如许？为有源头活水来。", "朱熹《观书有感》"),
        Quote("少年易老学难成，一寸光阴不可轻。", "朱熹《偶成》"),
        Quote("莫等闲，白了少年头，空悲切。", "岳飞《满江红》"),
        Quote("宝剑锋从磨砺出，梅花香自苦寒来。", "《警世贤文》"),

        // 情话与相思
        Quote("两情若是久长时，又岂在朝朝暮暮。", "秦观《鹊桥仙》"),
        Quote("身无彩凤双飞翼，心有灵犀一点通。", "李商隐《无题》"),
        Quote("曾经沧海难为水，除却巫山不是云。", "元稹《离思五首·其四》"),
        Quote("愿得一心人，白头不相离。", "《白头吟》"),
        Quote("山有木兮木有枝，心悦君兮君不知。", "《越人歌》"),
        Quote("死生契阔，与子成说。执子之手，与子偕老。", "《诗经·邶风·击鼓》"),
        Quote("平生不会相思，才会相思，便害相思。", "徐再思《折桂令·春情》"),
        Quote("晓看天色暮看云，行也思君，坐也思君。", "唐寅《一剪梅》"),
        Quote("Whatever our souls are made of, his and mine are the same.", "艾米莉·勃朗特"),
        Quote("山野万里，你是我藏在星星里的浪漫。"),
        Quote("往后的日子里，愿清晨有粥，夜晚有灯，身边一直有你。"),
        Quote("我不羡慕远方，因为最想去的未来里，恰好有你。"),
        Quote("把普通的日子过成诗，把平凡的我们写成故事。"),
        Quote("见过许多风景之后，最想分享的依然是你。"),
        Quote("今天也很普通，只是想起你时，心里多了一点甜。")
    )

    /** 同一天始终返回同一条语录。 */
    fun daily(): Quote {
        val today = Calendar.getInstance()
        val dayNumber = today.get(Calendar.YEAR) * 366 + today.get(Calendar.DAY_OF_YEAR)
        return quotes[Math.floorMod(dayNumber, quotes.size)]
    }

    /** 优先从近期未出现过的语录中随机选取。 */
    fun random(excluding: Set<String> = emptySet()): Quote {
        return quotes.filter { it.text !in excluding }.ifEmpty { quotes }.random(Random.Default)
    }
}
