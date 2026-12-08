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
 * 125 Pure-Urdu Daily Islamic & Ahlul Bayt (AS) Reminders ("آج کی اچھی بات")
 * loaded exclusively from the two provided JSON collections (50 + 75 = 125).
 * Delivers exactly ONE reminder per day without repeating until all 125 have been shown.
 */
object DailyWisdomRepository {

    private const val PREFS_NAME = "shia_daily_wisdom_v2_125_prefs"
    private const val KEY_NEXT_INDEX = "next_wisdom_index"
    private const val KEY_LAST_SENT_DATE = "last_wisdom_sent_date"
    private const val KEY_LAST_SENT_NUMBER = "last_wisdom_sent_number"
    private const val KEY_DELIVERED_INDICES = "delivered_wisdom_indices"

    val allWisdoms: List<DailyWisdomItem> = listOf(
        // First JSON file: shia_first_50_notifications (1..50)
        DailyWisdomItem(1, "کچی عمر میں نماز کو تھام لو، پکی عمر میں اللہ تمہیں تھام لے گا۔"),
        DailyWisdomItem(2, "بھائی! زندگی بہت مختصر ہے، نماز پڑھ لو، کہیں ایسا نہ ہو کہ وقت ختم ہو جائے اور تمہاری نمازیں باقی رہ جائیں۔"),
        DailyWisdomItem(3, "جس رب نے تمہیں کبھی تنہا نہیں چھوڑا، کیا تم نے کبھی اس کے لیے سجدہ کرنے کا وقت نکالا؟"),
        DailyWisdomItem(4, "دنیا کے لیے تو روز وقت نکالتے ہو، کبھی اپنے رب کے لیے بھی چند لمحے نکال لیا کرو۔"),
        DailyWisdomItem(5, "ایک دن ایسا بھی آئے گا جب اذان کی آواز سنو گے، مگر جواب دینے کے لیے دنیا میں موجود نہیں ہوگے۔"),
        DailyWisdomItem(6, "نماز بوجھ نہیں، یہ اس تھکے ہوئے دل کا سکون ہے جسے دنیا کبھی سکون نہیں دے سکتی۔"),
        DailyWisdomItem(7, "تمہاری جیب خالی ہو سکتی ہے، مگر تمہارے رب کا خزانہ کبھی خالی نہیں ہوتا۔"),
        DailyWisdomItem(8, "جب کوئی تمہاری بات نہ سنے تو وضو کرو، مصلے پر بیٹھو اور اپنے رب سے بات کرو۔"),
        DailyWisdomItem(9, "گناہ کتنے ہی بڑے کیوں نہ ہوں، اللہ کی رحمت ان سب سے بڑی ہے۔ بس پلٹ کر تو دیکھو۔"),
        DailyWisdomItem(10, "بھائی! موت عمر نہیں دیکھتی، اس لیے توبہ کو بڑھاپے کے لیے مت چھوڑو۔"),
        DailyWisdomItem(11, "جس دن تمہارا جنازہ اٹھے گا، اس دن تمہارا موبائل بھی خاموش ہوگا اور تمہاری دنیا بھی۔"),
        DailyWisdomItem(12, "سجدے میں بہنے والے آنسو کبھی ضائع نہیں ہوتے، اللہ ہر آنسو سے واقف ہے۔"),
        DailyWisdomItem(13, "اگر آج تم اللہ کو یاد کر رہے ہو تو یہ مت سمجھو کہ تم نے اللہ کو یاد کیا ہے، شاید یہ اس کی توفیق ہے کہ اس نے تمہیں یاد کرنے کے قابل بنایا۔"),
        DailyWisdomItem(14, "اپنے والدین کے چہروں پر مسکراہٹ بنو، ایک دن ان کی دعائیں ہی تمہارا سب سے بڑا سرمایہ ہوں گی۔"),
        DailyWisdomItem(15, "رات کو سونے سے پہلے سب کو معاف کر دیا کرو، کیا معلوم صبح تمہاری آنکھ کھلے یا نہ کھلے۔"),
        DailyWisdomItem(16, "تم لوگوں سے اپنا درد چھپاتے ہو، مگر اللہ سے کیوں چھپاتے ہو؟ وہ تو دلوں کے راز بھی جانتا ہے۔"),
        DailyWisdomItem(17, "نماز چھوڑ کر سکون تلاش مت کرو، سکون تو اسی کے در پر ملتا ہے۔"),
        DailyWisdomItem(18, "آج ایک سجدہ تمہیں اس کل کے پچھتاوے سے بچا سکتا ہے جس میں تم صرف ایک سجدے کی خواہش کرو گے۔"),
        DailyWisdomItem(19, "اے انسان! جس دنیا کے پیچھے بھاگ رہے ہو، وہ ایک دن تمہیں چھوڑ دے گی۔"),
        DailyWisdomItem(20, "جب رزق کی فکر ستائے تو رزق دینے والے کو مت بھولو۔"),
        DailyWisdomItem(21, "تمہاری تنہائی میں بھی اللہ تمہیں دیکھ رہا ہے، اس لیے گناہ سے پہلے اس کی موجودگی کو یاد کر لیا کرو۔"),
        DailyWisdomItem(22, "کبھی قرآن کھول کر دیکھو، شاید جس جواب کو تم برسوں سے تلاش کر رہے ہو وہیں مل جائے۔"),
        DailyWisdomItem(23, "اللہ سے مانگتے ہوئے شرماؤ مت، تمہاری اوقات نہیں، اس کی رحمت دیکھی جاتی ہے۔"),
        DailyWisdomItem(24, "بھائی! کسی کا دل مت دکھانا، ٹوٹے ہوئے دل کی آہ بہت گہری ہوتی ہے۔"),
        DailyWisdomItem(25, "زندگی کا سب سے خوبصورت لمحہ وہ ہے جب تم سجدے میں ہو اور تمہیں محسوس ہو کہ میرا رب مجھے سن رہا ہے۔"),
        DailyWisdomItem(26, "جو شخص تمہیں اللہ سے دور کرے، اس محبت پر دوبارہ غور کرنا۔"),
        DailyWisdomItem(27, "آج تمہارے پاس وقت ہے، صحت ہے، سانسیں ہیں؛ ان نعمتوں کی قدر کرو، کل شاید صرف یادیں رہ جائیں۔"),
        DailyWisdomItem(28, "ہر رات سونے سے پہلے اپنے اعمال کا حساب کر لیا کرو، اس سے پہلے کہ تمہارا حساب لیا جائے۔"),
        DailyWisdomItem(29, "دنیا تمہیں تمہاری کامیابی سے پہچانے گی، مگر اللہ تمہیں تمہارے دل اور اعمال سے جانتا ہے۔"),
        DailyWisdomItem(30, "جب دل بہت اداس ہو تو امام حسینؑ کی قربانی کو یاد کرنا، حق کے راستے پر ثابت قدم رہنے کا حوصلہ ملے گا۔"),
        DailyWisdomItem(31, "حسینؑ سے محبت صرف آنسوؤں کا نام نہیں، حسینؑ کے راستے پر چلنے کا نام بھی ہے۔"),
        DailyWisdomItem(32, "اگر تم امام حسینؑ کے غم میں روتے ہو تو کوشش کرو کہ تمہارا کردار بھی حسینؑ کے پیغام کی گواہی دے۔"),
        DailyWisdomItem(33, "نماز کو اپنی زندگی کا حصہ بنا لو، صرف پریشانی کے دنوں کا سہارا نہیں۔"),
        DailyWisdomItem(34, "تمہارے گناہ تمہیں اللہ کی رحمت سے مایوس کرنے کے لیے کافی نہیں، بس توبہ کا دروازہ کھلا ہے۔"),
        DailyWisdomItem(35, "جس دل میں اللہ کی یاد زندہ ہو، وہ دل دنیا کی تنہائی میں بھی اکیلا نہیں ہوتا۔"),
        DailyWisdomItem(36, "آج کسی ضرورت مند کی مدد کر دو، شاید تمہاری چھوٹی سی نیکی کسی کی زندگی کا بڑا سہارا بن جائے۔"),
        DailyWisdomItem(37, "ماں کی دعا اور باپ کی محنت کو کبھی معمولی مت سمجھنا، یہ دونوں تمہاری زندگی کے انمول خزانے ہیں۔"),
        DailyWisdomItem(38, "جب تمہیں لگے کہ سب راستے بند ہو گئے ہیں، تو دعا کا راستہ کھٹکھٹانا مت چھوڑنا۔"),
        DailyWisdomItem(39, "قرآن صرف پڑھنے کے لیے نہیں، اپنی زندگی بدلنے کے لیے بھی ہے۔"),
        DailyWisdomItem(40, "اپنے دل کو حسد، تکبر اور نفرت سے پاک رکھو، کیونکہ خوبصورت چہرے سے زیادہ خوبصورت دل قیمتی ہوتا ہے۔"),
        DailyWisdomItem(41, "ایک دن تمہاری تمام خواہشیں، دولت اور شہرت پیچھے رہ جائیں گی؛ تمہارے ساتھ صرف تمہارے اعمال جائیں گے۔"),
        DailyWisdomItem(42, "اے میرے دوست! نماز قضا کرنے سے پہلے یہ سوچ لیا کرو کہ شاید یہ تمہاری زندگی کی آخری اذان ہو۔"),
        DailyWisdomItem(43, "اللہ سے دوری دل کو ویران کر دیتی ہے، واپس آ جاؤ، اس کا در کبھی بند نہیں ہوتا۔"),
        DailyWisdomItem(44, "اگر آج تم کسی کے لیے آسانی پیدا کر سکتے ہو تو ضرور کرو، اللہ تمہارے لیے آسانیاں پیدا کرے گا۔"),
        DailyWisdomItem(45, "دنیا کی محفلوں میں بہت وقت گزار لیا، کبھی تنہائی میں اپنے رب کے سامنے بھی بیٹھ کر دیکھو۔"),
        DailyWisdomItem(46, "امام علیؑ کی تعلیمات کو اپنی زندگی میں جگہ دو، کیونکہ علم، عدل اور تقویٰ انسان کو حقیقی عظمت دیتے ہیں۔"),
        DailyWisdomItem(47, "ہر صبح نئی زندگی کا تحفہ ہے، اسے گناہوں میں نہیں بلکہ نیکیوں میں گزارنے کی کوشش کرو۔"),
        DailyWisdomItem(48, "جب تم دعا کے لیے ہاتھ اٹھاتے ہو تو یہ مت سوچو کہ تم کتنے گناہگار ہو، یہ سوچو کہ تمہارا رب کتنا مہربان ہے۔"),
        DailyWisdomItem(49, "اپنے آخری سجدے کو خوبصورت بنانے کے لیے آج سے نماز کو خوبصورت بنانا شروع کر دو۔"),
        DailyWisdomItem(50, "میرے بھائی! ایک دن سب کچھ یہیں رہ جائے گا، بس کوشش کرو کہ جب اللہ کے سامنے حاضر ہو تو تمہارے پاس ایمان، نماز، محبتِ اہلِ بیتؑ اور نیک اعمال کا سرمایہ ہو۔"),

        // Second JSON file: Shia_App_Urdu_Notifications_75 — Category 1: عام اسلامی یاد دہانیاں (51..80)
        DailyWisdomItem(51, "بھائی! تم نے اپنی جان پر کتنے ہی ظلم کیوں نہ کیے ہوں، اللہ کی رحمت سے کبھی ناامید مت ہونا۔ اس کی رحمت تمہارے گناہوں سے کہیں بڑی ہے۔"),
        DailyWisdomItem(52, "بھائی! پریشان کیوں ہوتے ہو؟ جس رب نے تمہیں آج تک سنبھالا ہے، وہ تمہیں آگے بھی تنہا نہیں چھوڑے گا۔ بس اس پر بھروسہ رکھو۔"),
        DailyWisdomItem(53, "بھائی! اللہ تمہیں یاد دلا رہا ہے کہ دنیا کی محبت میں مجھے مت بھول جانا، میں وہ ہوں جو تمہیں تمہاری ہر سانس میں زندگی دے رہا ہوں۔"),
        DailyWisdomItem(54, "بھائی! کبھی میرے لیے بھی وقت نکال لیا کرو، تم ساری دنیا کی باتیں سنتے ہو، کبھی قرآن کھول کر میری بات بھی سن لیا کرو۔"),
        DailyWisdomItem(55, "بھائی! تمہاری آنکھوں سے بہنے والا کوئی آنسو اللہ سے پوشیدہ نہیں۔ صبر کرو، تمہارا رب تمہاری خاموش دعاؤں کو بھی جانتا ہے۔"),
        DailyWisdomItem(56, "بھائی! اگر آج تمہارے پاس کوئی نہیں تو مایوس مت ہونا، تمہارا رب تمہارے حال سے بے خبر نہیں۔ اس کے دروازے ہمیشہ کھلے ہیں۔"),
        DailyWisdomItem(57, "بھائی! تم سمجھتے ہو کہ تمہاری دعائیں قبول نہیں ہو رہیں، مگر یاد رکھو، اللہ کا ہر فیصلہ تمہاری بھلائی کے علم کے ساتھ ہوتا ہے۔"),
        DailyWisdomItem(58, "بھائی! جب دنیا تمہیں ٹھکرا دے تو سجدے میں چلے آنا، وہاں تمہیں وہ رب ملے گا جو کبھی تمہیں اپنے در سے نہیں دھتکارتا۔"),
        DailyWisdomItem(59, "بھائی! تمہاری زندگی میں کتنی ہی تاریک راتیں کیوں نہ ہوں، اللہ کی رحمت سے امید رکھو، ہر مشکل کے ساتھ آسانی ہے۔"),
        DailyWisdomItem(60, "بھائی! تم دوسروں کو خوش کرنے میں اپنی زندگی گزار رہے ہو، کبھی اپنے رب کو راضی کرنے کی بھی کوشش کر لیا کرو۔"),
        DailyWisdomItem(61, "بھائی! گناہ ہو گیا ہے تو توبہ کر لو، شیطان چاہتا ہے کہ تم ناامید ہو جاؤ، مگر اللہ تمہیں اپنی رحمت کی طرف بلاتا ہے۔"),
        DailyWisdomItem(62, "بھائی! تمہارا ماضی چاہے کتنا ہی برا کیوں نہ ہو، تمہارا رب تمہارے مستقبل کو بہتر بنا سکتا ہے۔ توبہ کا دروازہ کھلا ہے۔"),
        DailyWisdomItem(63, "بھائی! جب دل بہت اداس ہو تو قرآن پڑھ لیا کرو، کبھی کبھی وہ سکون ایک آیت میں مل جاتا ہے جو پوری دنیا نہیں دے سکتی۔"),
        DailyWisdomItem(64, "بھائی! تم رزق کی فکر میں پریشان ہو، مگر جس رب نے تمہیں پیدا کیا ہے، وہ تمہارے رزق سے بھی غافل نہیں۔"),
        DailyWisdomItem(65, "بھائی! لوگوں کے سامنے مضبوط بننے کی ضرورت نہیں، اللہ کے سامنے ٹوٹ کر رو لیا کرو۔ وہ دلوں کے حال جانتا ہے۔"),
        DailyWisdomItem(66, "بھائی! تمہاری آزمائش تمہارے رب کی نظر سے اوجھل نہیں۔ ہمت مت ہارو، صبر کرنے والوں کے لیے اللہ کے ہاں بڑا اجر ہے۔"),
        DailyWisdomItem(67, "بھائی! ایک دن یہ دنیا، یہ پریشانیاں اور یہ بھاگ دوڑ سب ختم ہو جائے گی۔ کوشش کرو کہ جب اپنے رب کے پاس لوٹو تو ایمان کے ساتھ لوٹو۔"),
        DailyWisdomItem(68, "بھائی! تم دوسروں کی غلطیاں معاف کر دیتے ہو، کبھی اپنے رب سے بھی اپنی غلطیوں کی معافی مانگ لیا کرو۔"),
        DailyWisdomItem(69, "بھائی! تمہاری قسمت کا فیصلہ لوگوں کی رائے سے نہیں ہوتا۔ اپنا معاملہ اللہ کے سپرد کرو اور نیکی کے راستے پر چلتے رہو۔"),
        DailyWisdomItem(70, "بھائی! جب تمہیں لگے کہ سب راستے بند ہو گئے ہیں، تو دعا کا راستہ مت چھوڑنا۔ اللہ وہاں سے راستہ بنا سکتا ہے جہاں تمہارا گمان بھی نہ پہنچے۔"),
        DailyWisdomItem(71, "بھائی! تم دنیا کے لیے صبح سے شام تک محنت کرتے ہو، آخرت کے لیے بھی چند لمحے نکال لیا کرو۔ نماز تمہارے دن کا سب سے خوبصورت حصہ بن سکتی ہے۔"),
        DailyWisdomItem(72, "بھائی! تمہارا رب تمہیں تمہاری شہ رگ سے بھی زیادہ قریب ہے۔ پھر اپنی پریشانیاں لے کر لوگوں کے دروازوں پر ہی کیوں جاتے ہو؟ دعا بھی کیا کرو۔"),
        DailyWisdomItem(73, "بھائی! زندگی میں سب کچھ کھو دینے کے بعد بھی امید مت کھونا، جب تک اللہ پر ایمان باقی ہے، تمہارے لیے امید باقی ہے۔"),
        DailyWisdomItem(74, "بھائی! آج ایک سجدہ ایسا کرو جس میں دنیا کی کوئی خواہش نہ ہو، صرف اپنے رب سے کہو: یا اللہ! مجھے اپنا بنا لے۔"),
        DailyWisdomItem(75, "بھائی! تم اپنے کل سے ڈرتے ہو، مگر کل بھی اسی اللہ کے اختیار میں ہے جس نے تمہیں آج تک سنبھال رکھا ہے۔"),
        DailyWisdomItem(76, "بھائی! نیکی کرنے کے لیے فرشتہ بننا ضروری نہیں، بس گناہ کے بعد توبہ کرنے والا اور ہر روز بہتر بننے کی کوشش کرنے والا انسان بن جاؤ۔"),
        DailyWisdomItem(77, "بھائی! کسی کا دل مت توڑنا، تمہیں نہیں معلوم کہ اللہ کے نزدیک ٹوٹے ہوئے دل کی آہ کتنی اہمیت رکھتی ہے۔"),
        DailyWisdomItem(78, "بھائی! جب تمہیں لگے کہ تم اللہ سے بہت دور ہو گئے ہو، تو ایک قدم اس کی طرف بڑھاؤ۔ اس کی رحمت سے کبھی مایوس نہ ہونا۔"),
        DailyWisdomItem(79, "بھائی! نماز کو اپنی زندگی کا بوجھ مت سمجھو، یہ تمہارے رب سے ملاقات کا وقت ہے۔ دنیا کی مصروفیات میں اس ملاقات کو مت بھولنا۔"),
        DailyWisdomItem(80, "بھائی! ایک دن تمہاری آنکھیں ہمیشہ کے لیے بند ہو جائیں گی۔ کوشش کرو کہ اس دن سے پہلے اپنے رب سے اپنا تعلق اتنا مضبوط کر لو کہ تمہاری آخری سانس ایمان پر ہو۔"),

        // Second JSON file: Shia_App_Urdu_Notifications_75 — Category 2: اللہ کی رحمت (81..95)
        DailyWisdomItem(81, "بھائی! تم نے اپنی جان پر کتنا ہی ظلم کیوں نہ کیا ہو، اللہ کی رحمت سے ناامید مت ہونا۔ اس کی رحمت تمہارے ہر گناہ سے وسیع ہے۔"),
        DailyWisdomItem(82, "بھائی! اللہ کی طرف واپس آنے کے لیے کسی خاص دن کا انتظار مت کرو، شاید تمہاری آج کی توبہ تمہاری زندگی بدل دے۔"),
        DailyWisdomItem(83, "بھائی! تمہارا رب تمہارے گناہوں سے واقف ہے، پھر بھی تمہیں توبہ اور رحمت کی امید دلاتا ہے۔ اس کے در سے کبھی مایوس مت ہونا۔"),
        DailyWisdomItem(84, "بھائی! جب پوری دنیا تمہیں تمہارے ماضی سے پہچانے، یاد رکھنا اللہ تمہاری سچی توبہ سے تمہارا مستقبل بدل سکتا ہے۔"),
        DailyWisdomItem(85, "بھائی! تمہارے دل میں ابھی نیکی کی خواہش باقی ہے، اسے مرنے مت دینا۔ اللہ کی طرف پلٹنے کا راستہ ہمیشہ تلاش کرتے رہو۔"),
        DailyWisdomItem(86, "بھائی! تمہاری دعاؤں میں دیر ہو سکتی ہے، مگر اپنے رب کی حکمت پر شک مت کرنا۔ وہ جانتا ہے تمہارے لیے کیا بہتر ہے۔"),
        DailyWisdomItem(87, "بھائی! اللہ کی رحمت سے اتنی امید رکھو کہ تمہاری مایوسی بھی امید میں بدل جائے۔"),
        DailyWisdomItem(88, "بھائی! تمہیں لگتا ہے کہ تم بہت گناہگار ہو، مگر کیا تم نے کبھی اللہ کی بے شمار رحمتوں کو یاد کیا ہے؟"),
        DailyWisdomItem(89, "بھائی! آج ایک مرتبہ دل سے استغفار کر لو، شاید تمہاری زندگی کا نیا سفر اسی لمحے سے شروع ہو جائے۔"),
        DailyWisdomItem(90, "بھائی! اللہ سے مانگتے ہوئے اپنی خواہشات چھوٹی مت رکھو، اس کا خزانہ کبھی ختم نہیں ہوتا۔"),
        DailyWisdomItem(91, "بھائی! اگر تم بار بار گناہ میں گر جاتے ہو تو بار بار توبہ بھی کرو۔ اللہ کی رحمت سے مایوس ہو کر ہمت مت ہارنا۔"),
        DailyWisdomItem(92, "بھائی! تمہاری خاموش فریاد، تمہاری چھپی ہوئی تکلیف اور تمہاری بے آواز دعا، سب اللہ کے علم میں ہیں۔"),
        DailyWisdomItem(93, "بھائی! جس رب نے تمہیں بے شمار نعمتیں بغیر مانگے دیں، اس سے اپنی مغفرت مانگنے میں دیر کیوں کرتے ہو؟"),
        DailyWisdomItem(94, "بھائی! آج اپنے رب سے کہو: یا اللہ! میں کمزور ہوں، مجھے اپنی رحمت سے کبھی محروم نہ کرنا۔"),
        DailyWisdomItem(95, "بھائی! تمہاری کہانی ابھی ختم نہیں ہوئی، جب تک سانس باقی ہے، توبہ، نیکی اور اللہ کی طرف واپسی کا موقع باقی ہے۔"),

        // Second JSON file: Shia_App_Urdu_Notifications_75 — Category 3: دل کی بات (96..110)
        DailyWisdomItem(96, "بھائی! ہر مسکراہٹ کے پیچھے خوشی نہیں ہوتی، اگر آج تمہارا دل اداس ہے تو اللہ سے بات کر لیا کرو۔"),
        DailyWisdomItem(97, "بھائی! تم سب کے لیے وقت نکالتے ہو، کبھی اپنے رب کے لیے بھی چند لمحے نکال لیا کرو۔"),
        DailyWisdomItem(98, "بھائی! رات کو سونے سے پہلے اپنی پریشانیاں اللہ کے حوالے کر دیا کرو، ہر بوجھ اکیلے اٹھانا ضروری نہیں۔"),
        DailyWisdomItem(99, "بھائی! کسی کے سامنے رو نہیں سکتے تو کوئی بات نہیں، اپنے رب کے سامنے دل کھول کر رو لیا کرو۔"),
        DailyWisdomItem(100, "بھائی! لوگوں کی باتوں سے اپنا سکون مت چھینو، تمہاری قدر لوگوں کی رائے سے کم نہیں ہوتی۔"),
        DailyWisdomItem(101, "بھائی! کبھی قرآن کی چند آیات پڑھ کر دیکھنا، شاید تمہیں وہ سکون مل جائے جسے تم مدت سے تلاش کر رہے ہو۔"),
        DailyWisdomItem(102, "بھائی! تمہاری زندگی دوسروں سے مختلف ہے، اس لیے اپنے سفر کا موازنہ کسی اور کی منزل سے مت کرو۔"),
        DailyWisdomItem(103, "بھائی! آج کسی کا دل خوش کر دو، ہو سکتا ہے تمہاری چھوٹی سی محبت کسی کی پوری دنیا بدل دے۔"),
        DailyWisdomItem(104, "بھائی! اگر کوئی تمہیں نہیں سمجھتا تو اداس مت ہونا، اللہ تمہارے دل کی وہ بات بھی جانتا ہے جو تم کسی کو بتا نہیں سکتے۔"),
        DailyWisdomItem(105, "بھائی! اپنے دل کو حسد، نفرت اور کینہ سے آزاد کرو، سکون ہمیشہ صاف دل میں اترتا ہے۔"),
        DailyWisdomItem(106, "بھائی! تمہیں ہر مسئلے کا جواب آج ہی نہیں ملے گا، کبھی صبر بھی زندگی کا سب سے خوبصورت جواب ہوتا ہے۔"),
        DailyWisdomItem(107, "بھائی! دوسروں کو معاف کرنا سیکھو، ہر وقت دل میں نفرت رکھنا خود اپنے سکون کو کھو دینا ہے۔"),
        DailyWisdomItem(108, "بھائی! تمہاری زندگی میں بھی خوبصورت دن آئیں گے، بس مشکل وقت کو اپنی پوری زندگی مت سمجھ لینا۔"),
        DailyWisdomItem(109, "بھائی! آج کسی سے نرمی سے بات کرنا، تمہیں نہیں معلوم کہ وہ کس اندرونی جنگ سے گزر رہا ہے۔"),
        DailyWisdomItem(110, "بھائی! دنیا کی دوڑ میں خود کو اتنا مت تھکاؤ کہ اپنے دل کی آواز اور اپنے رب کا ذکر ہی بھول جاؤ۔"),

        // Second JSON file: Shia_App_Urdu_Notifications_75 — Category 4: آخرت کی یاد (111..125)
        DailyWisdomItem(111, "بھائی! ایک دن یہ موبائل خاموش ہو جائے گا، یہ دنیا پیچھے رہ جائے گی اور تمہیں اپنے اعمال کے ساتھ اپنے رب کے حضور حاضر ہونا ہوگا۔"),
        DailyWisdomItem(112, "بھائی! نماز کے لیے وقت نکال لو، کہیں ایسا نہ ہو کہ ایک دن وقت تمہارے لیے ختم ہو جائے۔"),
        DailyWisdomItem(113, "بھائی! قبر میں تمہارے ساتھ تمہاری دولت نہیں جائے گی، تمہارے اعمال تمہارے کام آئیں گے۔ آج سے نیکی جمع کرنا شروع کرو۔"),
        DailyWisdomItem(114, "بھائی! تم دنیا کے مستقبل کی بہت فکر کرتے ہو، کبھی اپنی آخرت کے مستقبل کی بھی فکر کر لیا کرو۔"),
        DailyWisdomItem(115, "بھائی! موت عمر دیکھ کر نہیں آتی، اس لیے توبہ اور نیکی کو بڑھاپے تک مت چھوڑو۔"),
        DailyWisdomItem(116, "بھائی! آج قرآن کھول کر چند آیات پڑھ لو، کل شاید تمہیں یہ موقع دوبارہ نہ ملے۔"),
        DailyWisdomItem(117, "بھائی! کسی کا حق مت مارنا، دنیا میں شاید تم بچ جاؤ مگر اللہ کے ہاں ہر حق کا حساب ہوگا۔"),
        DailyWisdomItem(118, "بھائی! اپنی زبان کو ذکر، درود اور اچھی باتوں سے آباد رکھو، یہ چھوٹی نیکیاں بھی قیمتی ہیں۔"),
        DailyWisdomItem(119, "بھائی! جب قبر کی تنہائی یاد آئے تو آج ہی اپنے اعمال کو بہتر بنانے کی کوشش کرو۔"),
        DailyWisdomItem(120, "بھائی! نماز صرف ایک فرض نہیں، یہ تمہارے اور تمہارے خالق کے درمیان تعلق کا خوبصورت ذریعہ ہے۔"),
        DailyWisdomItem(121, "بھائی! کسی کو تکلیف دے کر سکون سے مت سویا کرو، اگر کسی کا دل دکھایا ہے تو معافی مانگنے میں دیر مت کرو۔"),
        DailyWisdomItem(122, "بھائی! دنیا کی خوبصورتی چند دن کی ہے، اصل کامیابی وہ ہے جب تم آخرت میں سرخرو ہو جاؤ۔"),
        DailyWisdomItem(123, "بھائی! آج اپنے والدین کے ساتھ محبت سے پیش آؤ، ان کی خدمت کے مواقع کو معمولی مت سمجھو۔"),
        DailyWisdomItem(124, "بھائی! اپنی زندگی میں اہلِ بیتؑ کی سیرت کو جگہ دو، ان کی تعلیمات سے محبت، صبر، عدل اور نیکی سیکھو۔"),
        DailyWisdomItem(125, "بھائی! جب آخری سانس آئے تو تمہاری سب سے بڑی خواہش یہی ہو کہ یا اللہ! مجھے ایمان، محبتِ محمدؐ و آلِ محمدؑ اور اپنی رحمت کے ساتھ اپنے پاس بلانا۔")
    )

    enum class DailyWisdomSlot(val key: String) {
        MORNING("MORNING"),
        EVENING("EVENING");

        companion object {
            fun fromKey(key: String?): DailyWisdomSlot? =
                entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
        }
    }

    private const val KEY_LAST_SENT_MORNING_DATE = "last_wisdom_sent_morning_date"
    private const val KEY_LAST_SENT_EVENING_DATE = "last_wisdom_sent_evening_date"
    private const val PREFIX_RANDOM_SLOT_MINUTE = "random_slot_minute_"

    fun getWisdomByNumber(number: Int): DailyWisdomItem? =
        allWisdoms.firstOrNull { it.number == number }

    fun todayDateIso(timeZoneId: String? = null, epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        if (!timeZoneId.isNullOrBlank()) {
            sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return sdf.format(Date(epochMillis))
    }

    /**
     * Generates and persists a random minute-of-day (0..1439) for [dateIso] and [slot] so that:
     * - Morning slot fires at a random non-fixed time after Subah / Sunrise (default 06:40 AM .. 11:25 AM).
     * - Evening slot fires at a random non-fixed time after Sham / Isha (default 06:45 PM .. 10:40 PM).
     * Every calendar day gets a fresh random time for both Morning and Evening slots.
     */
    @Synchronized
    fun getOrAssignRandomSlotMinuteOfDay(
        context: Context,
        dateIso: String,
        slot: DailyWisdomSlot,
        earliestMinuteOfDay: Int? = null,
        latestMinuteOfDay: Int? = null
    ): Int {
        val (defaultMin, defaultMax) = when (slot) {
            DailyWisdomSlot.MORNING -> (6 * 60 + 40) to (11 * 60 + 25) // 06:40 AM .. 11:25 AM
            DailyWisdomSlot.EVENING -> (18 * 60 + 45) to (22 * 60 + 40) // 06:45 PM .. 10:40 PM
        }
        val minBound = (earliestMinuteOfDay ?: defaultMin).coerceIn(defaultMin, defaultMax - 15)
        val maxBound = (latestMinuteOfDay ?: defaultMax).coerceIn(minBound + 10, 23 * 60 + 30)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefKey = "${PREFIX_RANDOM_SLOT_MINUTE}${dateIso}_${slot.key}"
        val existing = prefs.getInt(prefKey, -1)
        if (existing in minBound..maxBound) {
            return existing
        }

        val chosenMinute = kotlin.random.Random.nextInt(minBound, maxBound + 1)
        val editor = prefs.edit().putInt(prefKey, chosenMinute)
        // Clean up older random minute keys from previous days
        for (k in prefs.all.keys) {
            if (k.startsWith(PREFIX_RANDOM_SLOT_MINUTE) && !k.startsWith("${PREFIX_RANDOM_SLOT_MINUTE}${dateIso}_")) {
                editor.remove(k)
            }
        }
        editor.apply()
        return chosenMinute
    }

    @Synchronized
    fun wasSlotDeliveredForDate(
        context: Context,
        dateIso: String = todayDateIso(),
        slot: DailyWisdomSlot
    ): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val slotKey = when (slot) {
            DailyWisdomSlot.MORNING -> KEY_LAST_SENT_MORNING_DATE
            DailyWisdomSlot.EVENING -> KEY_LAST_SENT_EVENING_DATE
        }
        return prefs.getString(slotKey, null) == dateIso
    }

    @Synchronized
    fun wasDeliveredForDate(
        context: Context,
        dateIso: String = todayDateIso()
    ): Boolean {
        return wasSlotDeliveredForDate(context, dateIso, DailyWisdomSlot.MORNING) &&
            wasSlotDeliveredForDate(context, dateIso, DailyWisdomSlot.EVENING)
    }

    /**
     * Claims the next non-repeating Urdu reminder (1..125) for [dateIso] and [slot]
     * (MORNING or EVENING). Each slot fires at most once per day (total 2 notifications per day).
     */
    @Synchronized
    fun claimNextDailyWisdomForSlot(
        context: Context,
        dateIso: String = todayDateIso(),
        slot: DailyWisdomSlot
    ): DailyWisdomItem? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val slotDateKey = when (slot) {
            DailyWisdomSlot.MORNING -> KEY_LAST_SENT_MORNING_DATE
            DailyWisdomSlot.EVENING -> KEY_LAST_SENT_EVENING_DATE
        }
        if (prefs.getString(slotDateKey, null) == dateIso) {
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
            .putString(slotDateKey, dateIso)
            .putString(KEY_LAST_SENT_DATE, dateIso)
            .putInt(KEY_LAST_SENT_NUMBER, item.number)
            .putInt(KEY_NEXT_INDEX, nextIdx)
            .putString(KEY_DELIVERED_INDICES, delivered.sorted().joinToString(","))
            .commit()

        return item
    }

    @Synchronized
    fun claimNextDailyWisdomForDate(
        context: Context,
        dateIso: String = todayDateIso()
    ): DailyWisdomItem? {
        if (!wasSlotDeliveredForDate(context, dateIso, DailyWisdomSlot.MORNING)) {
            return claimNextDailyWisdomForSlot(context, dateIso, DailyWisdomSlot.MORNING)
        }
        return claimNextDailyWisdomForSlot(context, dateIso, DailyWisdomSlot.EVENING)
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
