package app.orchard.tv.settings

import java.text.Normalizer
import kotlin.random.Random

/** One question: which of [options] is read [pinyin]. Exactly one of them is. */
data class PinyinChallenge(val pinyin: String, val options: List<Char>, val answer: Char) {
    companion object {
        const val OPTIONS = 6

        /** A question whose answer is not [previous]'s, with look-alikes of it to choose from. */
        fun next(previous: PinyinChallenge? = null, random: Random = Random.Default): PinyinChallenge {
            while (true) {
                val family = PinyinBank.families.random(random)
                val target = family.random(random)
                if (target.char == previous?.answer) continue
                // No two options sound alike even without the tone, so an adult never has to weigh
                // tones, and a second right answer is impossible.
                val picked = mutableListOf(target)
                for (other in family.shuffled(random)) {
                    if (picked.size == OPTIONS) break
                    if (picked.none { it.toneless == other.toneless }) picked += other
                }
                if (picked.size < OPTIONS) continue
                return PinyinChallenge(target.pinyin, picked.map { it.char }.shuffled(random), target.char)
            }
        }
    }
}

/**
 * The parental check: [ROUNDS] questions right in a row. Six choices alone would let a child who
 * presses anything through one time in six; three in a row is one in 216, and a wrong answer goes
 * back to the first question and pauses the check, longer each time.
 *
 * The TV and the phone page each keep one instance for as long as Aerial runs, so closing the
 * panel does not end a pause. [now] is a clock that never goes back, in milliseconds.
 */
class PinyinCheck(private val now: () -> Long, private val random: Random = Random.Default) {
    enum class Result { Resting, Wrong, Next, Passed }

    var challenge = PinyinChallenge.next(random = random); private set
    /** Questions answered so far in this run, 0 until [ROUNDS]. */
    var solved = 0; private set
    private var misses = 0
    private var restUntil = Long.MIN_VALUE
    private var lastRight = 0L

    /** What is left of the pause after a wrong answer; 0 when questions can be answered. */
    val restMs: Long get() = if (restUntil == Long.MIN_VALUE) 0L else (restUntil - now()).coerceAtLeast(0L)

    /** Back to the first question, for a panel just opened. A pause goes on. */
    fun restart() {
        solved = 0
        challenge = PinyinChallenge.next(challenge, random)
    }

    /**
     * Drops a run left half way, so the next person does not start at the last question. For the
     * phone page, which has no moment of opening.
     */
    fun expire() {
        if (solved > 0 && now() - lastRight > ABANDON_MS) restart()
    }

    fun answer(char: Char): Result {
        if (restMs > 0) return Result.Resting
        val right = char == challenge.answer
        challenge = PinyinChallenge.next(challenge, random)
        if (!right) {
            // A slip long ago does not make today's pause longer.
            if (restUntil != Long.MIN_VALUE && now() - restUntil > FORGET_MS) misses = 0
            restUntil = now() + RESTS_MS[misses.coerceAtMost(RESTS_MS.lastIndex)]
            misses++
            solved = 0
            return Result.Wrong
        }
        lastRight = now()
        if (++solved < ROUNDS) return Result.Next
        solved = 0
        misses = 0
        restUntil = Long.MIN_VALUE
        return Result.Passed
    }

    companion object {
        const val ROUNDS = 3
        val RESTS_MS = longArrayOf(10_000L, 20_000L, 30_000L, 60_000L)
        const val FORGET_MS = 10 * 60_000L
        const val ABANDON_MS = 60_000L
    }
}

/**
 * Characters every adult reads, in families that share a part (愧 槐 魁), so knowing the look of one
 * part does not give the answer away. Each has a single common reading: none that changes with the
 * word (长, 行) belongs here.
 */
object PinyinBank {
    class Entry(val char: Char, val pinyin: String) {
        val toneless: String = Normalizer.normalize(pinyin, Normalizer.Form.NFD).filter { it in 'a'..'z' }
    }

    val families: List<List<Entry>> by lazy {
        TABLE.trim().lines().map { line ->
            line.trim().split(' ').map { Entry(it.first(), it.drop(1)) }
        }
    }

    private const val TABLE = """
愧kuì 槐huái 魁kuí 瑰guī 魂hún 魅mèi 魔mó 魏wèi 魄pò
清qīng 晴qíng 睛jīng 精jīng 静jìng 猜cāi 请qǐng 情qíng 靠kào 靴xuē 鞭biān
浇jiāo 绕rào 烧shāo 晓xiǎo 挠náo 饶ráo 跷qiāo 侥jiǎo
抱bào 饱bǎo 袍páo 苞bāo 雹báo 狗gǒu 够gòu 驹jū 敬jìng 警jǐng 陶táo 葡pú
坡pō 波bō 披pī 被bèi 疲pí 彼bǐ 婆pó 跛bǒ 颇pō 皱zhòu
海hǎi 梅méi 悔huǐ 敏mǐn 侮wǔ 晦huì 霉méi 毒dú
猪zhū 煮zhǔ 绪xù 赌dǔ 暑shǔ 奢shē 储chǔ 屠tú 堵dǔ 睹dǔ
盼pàn 份fèn 纷fēn 粉fěn 贫pín 盆pén 扮bàn 颁bān 岔chà
站zhàn 沾zhān 贴tiē 店diàn 砧zhēn 掂diān 战zhàn 桌zhuō 虎hǔ 虚xū
格gé 客kè 路lù 洛luò 略lüè 赂lù 骆luò 阁gé 额é
桂guì 挂guà 娃wá 蛙wā 佳jiā 街jiē 鞋xié 硅guī 畦qí 崖yá 涯yá 闺guī
领lǐng 冷lěng 怜lián 邻lín 零líng 拎līn 岭lǐng 琴qín 念niàn 贪tān 含hán
银yín 根gēn 很hěn 恨hèn 狠hěn 限xiàn 眼yǎn 痕hén 垦kěn 退tuì 腿tuǐ
抬tái 治zhì 始shǐ 胎tāi 怡yí 冶yě 怠dài
诗shī 持chí 特tè 等děng 侍shì 痔zhì 村cūn 讨tǎo
姐jiě 祖zǔ 租zū 助zhù 粗cū 宜yí 锄chú 阻zǔ 组zǔ
脱tuō 锐ruì 税shuì 悦yuè 蜕tuì 兑duì 阅yuè
跳tiào 桃táo 姚yáo 兆zhào 窕tiǎo 逃táo 眺tiào 兔tù 挽wǎn
推tuī 堆duī 准zhǔn 维wéi 锥zhuī 雄xióng 稚zhì 雌cí 淮huái 崔cuī 雅yǎ
俏qiào 哨shào 屑xiè 赵zhào 消xiāo 销xiāo 掌zhǎng 赏shǎng 党dǎng
疼téng 痛tòng 病bìng 疯fēng 疫yì 疤bā 痒yǎng 痰tán 瘦shòu 瘤liú 疲pí
遇yù 遥yáo 遍biàn 逼bī 逛guàng 遭zāo 遮zhē 避bì 迈mài 追zhuī
笔bǐ 笨bèn 筷kuài 篮lán 筛shāi 签qiān 篇piān 箭jiàn 箱xiāng 筒tǒng
蚊wén 蚁yǐ 蝴hú 蝶dié 蜂fēng 蜓tíng 蝉chán 蜘zhī 蛛zhū 蝇yíng 蜗wō
狐hú 狸lí 狼láng 猴hóu 狮shī 猩xīng 猎liè 猛měng 狡jiǎo 猾huá
鲸jīng 鲤lǐ 鳄è 鲨shā 鲫jì 鳞lín 鳍qí 鲍bào
鸡jī 鸭yā 鹅é 鸽gē 鹰yīng 鹤hè 鸥ōu 鹏péng 鸵tuó 鹊què 鹃juān
锅guō 铃líng 锁suǒ 锯jù 锤chuí 链liàn 镜jìng 铲chǎn 锣luó
馒mán 饺jiǎo 饼bǐng 馅xiàn 饿è 饱bǎo 馋chán 馆guǎn 饶ráo
裤kù 裙qún 衬chèn 衫shān 袜wà 袖xiù 袍páo 裸luǒ 褐hè 褂guà
惊jīng 怕pà 慌huāng 愤fèn 恼nǎo 惭cán 愧kuì 懒lǎn 惰duò 慎shèn 憎zēng 悟wù
捧pěng 摔shuāi 挖wā 撕sī 搓cuō 揉róu 捏niē 掐qiā 扯chě 拔bá 拨bō
渴kě 滑huá 滴dī 漏lòu 溶róng 滚gǔn 浸jìn 渗shèn 溪xī 湿shī
嘴zuǐ 啃kěn 喂wèi 吞tūn 吹chuī 吼hǒu 喘chuǎn 嗓sǎng 咬yǎo 啄zhuó
睡shuì 瞪dèng 瞧qiáo 眨zhǎ 睁zhēng 瞎xiā 眠mián 瞒mán 瞄miáo 瞥piē 睬cǎi
踢tī 踩cǎi 蹲dūn 蹦bèng 跪guì 跃yuè 跨kuà 蹄tí 躁zào 趴pā 踪zōng
碗wǎn 碎suì 碰pèng 硬yìng 砍kǎn 碑bēi 磁cí 砖zhuān 砸zá 碳tàn
婶shěn 嫂sǎo 姨yí 姑gū 娇jiāo 媳xí 嫩nèn 姻yīn 嫁jià 妙miào 妖yāo 娱yú
炒chǎo 烤kǎo 炖dùn 焰yàn 烫tàng 煤méi 熄xī 炉lú 爆bào 煎jiān 灿càn
窗chuāng 穿chuān 窄zhǎi 窝wō 窜cuàn 窑yáo 窟kū 窃qiè 窘jiǒng 窥kuī
蒜suàn 葱cōng 萝luó 菇gū 蔗zhè 芹qín 莲lián 薯shǔ 葵kuí 菊jú
桥qiáo 椅yǐ 梳shū 梯tī 杯bēi 橙chéng 桩zhuāng 棉mián 枕zhěn 柳liǔ
肝gān 肺fèi 肾shèn 胃wèi 脖bó 腰yāo 腿tuǐ 膝xī 脸liǎn 肩jiān 肠cháng 胸xiōng
雷léi 雾wù 霜shuāng 雹báo 霞xiá 震zhèn 霸bà 零líng 霉méi 需xū
颜yán 额é 顽wán 颗kē 颠diān 顶dǐng 顾gù 颂sòng 预yù
贵guì 赔péi 购gòu 贪tān 贫pín 贺hè 赢yíng 贴tiē 赌dǔ 贸mào 赞zàn 贱jiàn
轿jiào 轰hōng 辆liàng 辉huī 轮lún 轨guǐ 软ruǎn 输shū 辑jí 辐fú
闯chuǎng 闪shǎn 阅yuè 阔kuò 闹nào 闸zhá 闭bì 阁gé 闲xián 阀fá 闻wén
勤qín 励lì 劝quàn 勃bó 勉miǎn 勋xūn 劣liè 势shì
剃tì 剑jiàn 剩shèng 割gē 剖pōu 刮guā 剂jì 删shān 剧jù
"""
}
