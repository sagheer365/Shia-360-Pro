package com.example.notifications

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DailyWisdomItem(
    val number: Int,
    val text: String
)

/**
 * 50 Pure-Urdu Daily Islamic & Ahlul Bayt (AS) Reminders ("آج کی اچھی بات").
 * Delivers exactly ONE reminder per day without repeating until all 50 have been shown.
 */
object DailyWisdomRepository {

    private const val PREFS_NAME = "shia_daily_wisdom_prefs"
    private const val KEY_NEXT_INDEX = "next_wisdom_index"
    private const val KEY_LAST_SENT_DATE = "last_wisdom_sent_date"
    private const val KEY_LAST_SENT_NUMBER = "last_wisdom_sent_number"
    private const val KEY_DELIVERED_INDICES = "delivered_wisdom_indices"

    val allWisdoms: List<DailyWisdomItem> = listOf(
        DailyWisdomItem(1, "میرے بھائی! ہر دن کا آغاز بسم اللہ اور شکرِ خدا سے کرو، اللہ تمہارے دن میں برکت ڈال دے گا۔"),
        DailyWisdomItem(2, "نماز کو وقت پر ادا کرنا اللہ کی رضا کا سب سے آسان اور یقینی راستہ ہے، اسے کبھی مؤخر نہ کرو۔"),
        DailyWisdomItem(3, "جب دل بے چین ہو تو تھوڑی دیر خاموش بیٹھ کر قرآن کی تلاوت کرو، اللہ کے ذکر سے دلوں کو سکون ملتا ہے۔"),
        DailyWisdomItem(4, "والدین کی خدمت اور ان کی دعا دنیا و آخرت کی سب سے بڑی کامیابی ہے، روزانہ ان کی خیریت پوچھا کرو۔"),
        DailyWisdomItem(5, "گناہ ہو جائے تو مایوس نہ ہو، سچے دل سے توبہ کرو کیونکہ اللہ توبہ کرنے والوں کو بہت پسند فرماتا ہے۔"),
        DailyWisdomItem(6, "اپنی زبان کو غیبت، جھوٹ اور دل آزاری سے بچاؤ، ایک میٹھا بول بھی صدقہ ہے۔"),
        DailyWisdomItem(7, "رزقِ حلال میں تھوڑا بھی بہت برکت والا ہوتا ہے، حرام کی کثرت سے ہمیشہ پناہ مانگو۔"),
        DailyWisdomItem(8, "امام علیؑ کا فرمان ہے کہ سب سے بہترین دولت قناعت اور سب سے بڑی طاقت صبر ہے۔"),
        DailyWisdomItem(9, "ہر مصیبت میں صبر کا دامن تھامے رکھو، اللہ صبر کرنے والوں کے ساتھ ہے اور آسانی ضرور آتی ہے۔"),
        DailyWisdomItem(10, "روزانہ کم از کم ایک بار درودِ محمد و آلِ محمدؐ کثرت سے پڑھو، یہ دعاؤں کی قبولیت کی کنجی ہے۔"),
        DailyWisdomItem(11, "کسی کا دل توڑ کر عبادت کا سکون نہیں ملتا، پہلے بندوں کے حقوق کا خیال رکھو۔"),
        DailyWisdomItem(12, "تکبر انسان کو گرا دیتا ہے اور عاجزی اللہ کی بارگاہ میں بلند کر دیتی ہے، ہمیشہ نرم مزاج رہو۔"),
        DailyWisdomItem(13, "صدقہ بلاؤں کو ٹالتا ہے اور عمر میں برکت دیتا ہے، چاہے تھوڑا ہی کیوں نہ ہو روزانہ نکالنے کی عادت ڈالو۔"),
        DailyWisdomItem(14, "امام حسینؑ کا پیغام ہمیں حق پر ڈٹ جانے اور ظلم کے سامنے نہ جھکنے کا حوصلہ دیتا ہے۔"),
        DailyWisdomItem(15, "غصے کے وقت خاموش رہ جانا سب سے بڑی بہادری ہے، غصہ بہت سے رشتے اور نیکیاں جلا دیتا ہے۔"),
        DailyWisdomItem(16, "اپنی تنہائی کو پاک رکھو، کیونکہ جو اللہ کے خوف سے تنہائی میں گناہ چھوڑ دے اللہ اسے عزت دیتا ہے۔"),
        DailyWisdomItem(17, "ہر حال میں الحمد للہ کہنا سیکھو، شکر کرنے سے نعمتیں بڑھتی ہیں اور دل مطمئن رہتا ہے۔"),
        DailyWisdomItem(18, "لوگوں کے عیب تلاش کرنے کے بجائے اپنی اصلاح کی فکر کرو، یہی عقلمندی کی نشانی ہے۔"),
        DailyWisdomItem(19, "میرے بھائی! سونے سے پہلے سب کو معاف کر کے سویا کرو، اللہ بھی تمہاری خطاؤں کو معاف فرما دے گا۔"),
        DailyWisdomItem(20, "دعا کبھی رد نہیں ہوتی، یا تو فوراً قبول ہوتی ہے یا اس کے بدلے کوئی آنے والی مصیبت ٹل جاتی ہے۔"),
        DailyWisdomItem(21, "نمازِ فجر کی حفاظت کرو، جو صبح اللہ کی بارگاہ میں حاضر ہوتا ہے وہ سارا دن اللہ کی امان میں رہتا ہے۔"),
        DailyWisdomItem(22, "محبتِ اہلِ بیتؑ صرف زبان سے نہیں بلکہ اپنے کردار، سچائی اور حسنِ اخلاق سے ثابت کرو۔"),
        DailyWisdomItem(23, "وعدہ پورا کرنا اور امانت میں خیانت نہ کرنا مومن کی پہچان ہے، اپنی بات کا ہمیشہ پاس رکھو۔"),
        DailyWisdomItem(24, "حسد انسان کی نیکیوں کو کھا جاتا ہے، دوسروں کی خوشی میں خوش ہونا سیکھو۔"),
        DailyWisdomItem(25, "بیمار کی عیادت اور غمزدہ کی دلجوئی کرنا بہت بڑا ثواب ہے، کسی کے دکھ میں شریک ضرور ہوا کرو۔"),
        DailyWisdomItem(26, "وقت اللہ کی قیمتی امانت ہے، اسے فضول کاموں میں ضائع نہ کرو بلکہ علم اور عبادت میں لگاؤ۔"),
        DailyWisdomItem(27, "امام جعفر صادقؑ فرماتے ہیں کہ ہمارے شیعہ کی پہچان اس کی سچائی، امانت داری اور حسنِ اخلاق ہے۔"),
        DailyWisdomItem(28, "جب کوئی مشکل راستہ بند کر دے تو اللہ پر توکل کرو، وہ وہاں سے راستہ نکالتا ہے جہاں گمان بھی نہیں ہوتا۔"),
        DailyWisdomItem(29, "روزانہ کچھ آیات قرآنِ مجید کی ترجمے کے ساتھ پڑھو تاکہ رب کا پیغام دل میں اتر جائے۔"),
        DailyWisdomItem(30, "اپنے پڑوسیوں اور رشتہ داروں سے صلہ رحمی کرو، صلہ رحمی سے رزق اور عمر دونوں میں اضافہ ہوتا ہے۔"),
        DailyWisdomItem(31, "نیکی چاہے کتنی ہی چھوٹی کیوں نہ ہو اسے حقیر نہ سمجھو، شاید وہی نیکی بخشش کا ذریعہ بن جائے۔"),
        DailyWisdomItem(32, "گناہ چاہے کتنا ہی چھوٹا لگے اسے ہلکا نہ لو، یہ دیکھو کہ تم کس عظیم رب کی نافرمانی کر رہے ہو۔"),
        DailyWisdomItem(33, "رات کے سکون میں دو رکعت نماز اور تھوڑا سا استغفار انسان کی تقدیر بدل دیتا ہے۔"),
        DailyWisdomItem(34, "اپنے اہلِ خانہ کے ساتھ نرمی اور محبت سے پیش آؤ، بہترین انسان وہ ہے جو اپنے گھر والوں کے لیے بہترین ہو۔"),
        DailyWisdomItem(35, "امام زمانہؑ کی یاد اور ان کے ظہور کی دعا روزانہ کیا کرو، یہ مومن کے دل کو زندہ رکھتی ہے۔"),
        DailyWisdomItem(36, "سچ بولنے میں چاہے وقتی نقصان نظر آئے مگر انجام ہمیشہ عزت اور کامیابی ہوتا ہے۔"),
        DailyWisdomItem(37, "بے شک دنیا ایک مسافر خانہ ہے، یہاں دل لگانے کے بجائے آخرت کے سفر کی تیاری کرو۔"),
        DailyWisdomItem(38, "مظلوم کی مدد کرو اور کسی پر ظلم نہ کرو، کیونکہ مظلوم کی آہ اور اللہ کے درمیان کوئی پردہ نہیں ہوتا۔"),
        DailyWisdomItem(39, "ہر کھانے اور پینے سے پہلے بسم اللہ اور بعد میں الحمد للہ کہنا نعمت کا حق ادا کرنا ہے۔"),
        DailyWisdomItem(40, "اپنی نیت کو ہمیشہ خالص رکھو، کیونکہ اللہ تمہاری صورتیں نہیں بلکہ تمہارے دل اور اعمال دیکھتا ہے۔"),
        DailyWisdomItem(41, "جب کوئی تمہارے ساتھ برائی کرے تو تم اس کا جواب اچھائی سے دو، یہی اہلِ بیتؑ کی سیرت ہے۔"),
        DailyWisdomItem(42, "کم بولنا، سوچ سمجھ کر بولنا اور صرف بھلائی کی بات کہنا انسان کو بہت سے فتنوں سے بچاتا ہے۔"),
        DailyWisdomItem(43, "شہداءِ کربلا کی قربانی ہمیں سکھاتی ہے کہ دین اور عزت پر کبھی سمجھوتہ نہیں کرنا چاہیے۔"),
        DailyWisdomItem(44, "اپنے دل کو کینہ، نفرت اور بدگمانی سے صاف رکھو، صاف دل میں ہی ایمان کا نور اترتا ہے۔"),
        DailyWisdomItem(45, "رزق کے لیے محنت ضرور کرو مگر بھروسہ صرف اللہ پر رکھو، وہی سب کو پالنے والا ہے۔"),
        DailyWisdomItem(46, "ہر روز سونے سے پہلے اپنا محاسبہ کرو کہ آج اللہ کو راضی کرنے والا کون سا کام کیا۔"),
        DailyWisdomItem(47, "ہر صبح نئی زندگی کا تحفہ ہے، اسے گناہوں میں نہیں بلکہ نیکیوں میں گزارنے کی کوشش کرو۔"),
        DailyWisdomItem(48, "جب تم دعا کے لیے ہاتھ اٹھاتے ہو تو یہ مت سوچو کہ تم کتنے گناہگار ہو، یہ سوچو کہ تمہارا رب کتنا مہربان ہے۔"),
        DailyWisdomItem(49, "اپنے آخری سجدے کو خوبصورت بنانے کے لیے آج سے نماز کو خوبصورت بنانا شروع کر دو۔"),
        DailyWisdomItem(50, "میرے بھائی! ایک دن سب کچھ یہیں رہ جائے گا، بس کوشش کرو کہ جب اللہ کے سامنے حاضر ہو تو تمہارے پاس ایمان، نماز، محبتِ اہلِ بیتؑ اور نیک اعمال کا سرمایہ ہو۔")
    )

    fun getWisdomByNumber(number: Int): DailyWisdomItem? =
        allWisdoms.firstOrNull { it.number == number }

    fun todayDateIso(timeZoneId: String? = null): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        if (!timeZoneId.isNullOrBlank()) {
            sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return sdf.format(Date())
    }

    @Synchronized
    fun wasDeliveredForDate(
        context: Context,
        dateIso: String = todayDateIso()
    ): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_SENT_DATE, null) == dateIso
    }

    /**
     * Returns today's unique daily Urdu reminder and advances the 50-day non-repeating rotation.
     * After all 50 reminders have been shown over 50 days, automatically resets and repeats from #1.
     * Returns null if today's reminder was already delivered on [dateIso].
     */
    @Synchronized
    fun claimNextDailyWisdomForDate(
        context: Context,
        dateIso: String = todayDateIso()
    ): DailyWisdomItem? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastDate = prefs.getString(KEY_LAST_SENT_DATE, null)
        if (lastDate == dateIso) {
            return null
        }

        val deliveredRaw = prefs.getString(KEY_DELIVERED_INDICES, "").orEmpty()
        val delivered = deliveredRaw
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in allWisdoms.indices }
            .toMutableSet()

        if (delivered.size >= allWisdoms.size) {
            delivered.clear()
        }

        val savedNext = prefs.getInt(KEY_NEXT_INDEX, 0).coerceIn(0, allWisdoms.lastIndex)
        var chosenIdx = savedNext
        if (delivered.contains(chosenIdx)) {
            chosenIdx = (0 until allWisdoms.size).firstOrNull { !delivered.contains(it) } ?: 0
        }

        delivered.add(chosenIdx)
        val nextIdx = (chosenIdx + 1) % allWisdoms.size
        val item = allWisdoms[chosenIdx]

        prefs.edit()
            .putString(KEY_LAST_SENT_DATE, dateIso)
            .putInt(KEY_LAST_SENT_NUMBER, item.number)
            .putInt(KEY_NEXT_INDEX, nextIdx)
            .putString(KEY_DELIVERED_INDICES, delivered.sorted().joinToString(","))
            .commit()

        return item
    }

    /**
     * Returns the next reminder in sequence for immediate preview/testing without locking out today's scheduled alarm.
     */
    @Synchronized
    fun previewNextWisdom(context: Context): DailyWisdomItem {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val idx = prefs.getInt(KEY_NEXT_INDEX, 0).coerceIn(0, allWisdoms.lastIndex)
        return allWisdoms[idx]
    }
}
