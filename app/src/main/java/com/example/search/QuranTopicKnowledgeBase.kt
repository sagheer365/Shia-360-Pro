package com.example.search

enum class TopicSectionKind {
    HISTORICAL_EVENT,
    PROPHET_PERSONALITY,
    NATION_PLACE,
    AHLUL_BAYT_THEMATIC
}

data class QuranTopicVerseRef(
    val surahNumber: Int,
    val ayahNumber: Int,
    val isDirectMention: Boolean,
    val eventContextEn: String,
    val eventContextUr: String
)

data class QuranTopicProfile(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val titleAr: String,
    val kind: TopicSectionKind,
    val isExplicitlyNamedInQuran: Boolean,
    val mentionClarityEn: String,
    val mentionClarityUr: String,
    val summaryEn: String,
    val summaryUr: String,
    val tafseerSummaryEn: String,
    val tafseerSummaryUr: String,
    val triggers: Set<String>,
    val primaryVerses: List<QuranTopicVerseRef>,
    val relatedTopics: List<String>,
    val sourceLabel: String = "Offline Authentic Mushaf • Tafseer Al-Mizan & Namoona"
) {
    val normalizedTriggers: Set<String> = triggers
        .map { SearchTextNormalizer.normalizeForSearch(it) }
        .filter { it.isNotEmpty() }
        .toSet()
}

/**
 * Verified 100% offline Quranic Historical, Prophetic, Nation, Waqia & Thematic Knowledge Base.
 *
 * Strictly distinguishes direct explicit Quranic mentions (e.g., Firaun, Musa, Ibrahim, Saba,
 * Qaroon, Haman, Ashab-e-Kahf, Zulqarnain, Badr, Hunayn) from indirect / contextual / Tafseeri
 * references (e.g., Namrood in 2:258, Karbala & Imam Hussain AS in classical Shia Tafseer) —
 * NEVER claiming a name appears literally in the Quran when it does not.
 */
object QuranTopicKnowledgeBase {

    val topics: List<QuranTopicProfile> = listOf(
        QuranTopicProfile(
            id = "NAMROOD_NIMROD",
            titleEn = "Namrood (Nimrod) & Prophet Ibrahim (AS)",
            titleUr = "نمرود اور حضرت ابراہیمؑ کا مناظرہ و آتشِ نمرود",
            titleAr = "النمرود وإبراهيم عليه السلام",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = false,
            mentionClarityEn = "Indirect Contextual Reference — The name 'Namrood' is NOT literally written in the Quran; classical Tafseer identifies him as the arrogant king of Babylon who disputed with Prophet Ibrahim (AS) in Surah Al-Baqarah 2:258.",
            mentionClarityUr = "بالواسطہ تفسیری حوالہ — قرآنِ مجید میں لفظ «نمرود» صراحت کے ساتھ نہیں آیا؛ مفسرینِ کرام (تفسیر المیزان، نمونہ) کے مطابق سورہ بقرہ آیت ۲۵۸ میں حضرت ابراہیمؑ سے ربوبیت پر بحث کرنے والا مغرور بادشاہ نمرود تھا۔",
            summaryEn = "The tyrant king of Babylon argued with Prophet Ibrahim (AS) claiming power over life and death. When Ibrahim (AS) challenged him to make the sun rise from the west, the disbeliever was utterly confounded. Later, he ordered Ibrahim (AS) cast into a blazing fire, which Allah commanded to become cool and peaceful.",
            summaryUr = "بابل کے مغرور بادشاہ نمرود نے حضرت ابراہیمؑ کے سامنے خدائی کا دعویٰ کیا اور موت و حیات پر بحث کی۔ جب حضرت ابراہیمؑ نے فرمایا کہ اللہ سورج کو مشرق سے نکالتا ہے تُو مغرب سے نکال کر دکھا تو وہ لاجواب ہو گیا۔ بعد ازاں اس نے آپؑ کو آگ میں ڈلوایا جو حکمِ الٰہی سے گلزار بن گئی۔",
            tafseerSummaryEn = "In Tafseer Al-Mizan & Tafseer-e-Namoona, 2:258 demonstrates the decisive rational proof (Burhan) of Tawheed against tyranny, while 21:68–70 narrates the miracle of the fire turning cool and safe for Ibrahim (AS).",
            tafseerSummaryUr = "تفسیر المیزان اور تفسیر نمونہ کے مطابق آیت ۲:۲۵۸ توحید کی روشن عقلی دلیل ہے جبکہ آیات ۲۱:۶۸ تا ۷۰ میں آتشِ نمرود کے ٹھنڈا اور سلامتی بن جانے کا معجزہ بیان ہوا ہے۔",
            triggers = setOf(
                "namrood", "namrud", "nimrod", "nimrood", "namrod", "numrod", "aatish e namrood",
                "نمرود", "النمرود", "اتش نمرود", "آتش نمرود", "king who argued with ibrahim"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 258, false, "Arrogant king disputing with Prophet Ibrahim (AS) over life, death & the rising of the sun", "حضرت ابراہیمؑ اور مغرور بادشاہ (نمرود) کا حیات و موت اور سورج کے طلوع پر مناظرہ"),
                QuranTopicVerseRef(21, 68, false, "Tyrant's council orders Prophet Ibrahim (AS) to be burned after he broke the idols", "بت شکنی کے بعد نمرود اور اس کی قوم کا حضرت ابراہیمؑ کو آگ میں جلانے کا حکم"),
                QuranTopicVerseRef(21, 69, false, "Allah commands the fire: 'O fire! Be coolness and peace for Ibrahim'", "حکمِ الٰہی: اے آگ! ابراہیمؑ پر ٹھنڈی اور سلامتی والی ہو جا"),
                QuranTopicVerseRef(21, 70, false, "Allah frustrates the plot of the tyrant and makes them the greatest losers", "اللہ نے ظالموں کی سازش ناکام بنا دی اور انہیں سب سے زیادہ خسارہ اٹھانے والا کر دیا"),
                QuranTopicVerseRef(29, 24, false, "People of Ibrahim (AS) respond only by calling to kill or burn him; Allah rescues him from the fire", "قوم کا جواب: انہیں قتل کر دو یا جلا دو، پس اللہ نے انہیں آگ سے نجات عطا فرمائی"),
                QuranTopicVerseRef(37, 97, false, "Building a huge furnace to cast Prophet Ibrahim (AS) into the blazing flames", "حضرت ابراہیمؑ کے لیے عظیم الاؤ تیار کر کے آگ میں ڈالنے کا حکم"),
                QuranTopicVerseRef(37, 98, false, "Allah humiliates the tyrant's scheme and delivers Ibrahim (AS)", "ظالموں نے فریب کا ارادہ کیا تو اللہ نے انہیں ہی پست و ذلیل کر دیا")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Firaun", "Tawheed")
        ),
        QuranTopicProfile(
            id = "FIRAUN_PHARAOH",
            titleEn = "Firaun (Pharaoh) in the Holy Quran",
            titleUr = "فرعون — قرآنِ مجید میں ذکر اور عبرت ناک انجام",
            titleAr = "فرعون في القرآن الكريم",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Firaun (فرعون) is explicitly named 74 times across 27 Surahs of the Holy Quran.",
            mentionClarityUr = "صریح قرآنی ذکر — لفظ «فرعون» قرآنِ مجید کی ۲۷ سورتوں میں ۷۴ مرتبہ صراحت کے ساتھ آیا ہے۔",
            summaryEn = "Firaun (Pharaoh) of Egypt enslaved Bani Israel, slaughtered their newborn sons, claimed supreme divinity ('I am your highest lord'), rejected Prophet Musa (AS) and Prophet Harun (AS) despite nine clear miracles, and was drowned in the parted sea while his body was preserved as a sign for future generations (10:92).",
            summaryUr = "مصر کے جابر بادشاہ فرعون نے بنی اسرائیل پر ظلم ڈھایا، ان کے بیٹوں کو قتل کرایا، خدائی کا دعویٰ کیا اور حضرت موسیٰؑ و ہارونؑ کے واضح معجزات کا انکار کیا۔ بالآخر وہ اپنے لشکر سمیت دریا میں غرق ہوا اور اللہ نے اس کے جسم کو آنے والی نسلوں کے لیے نشانِ عبرت بنا کر محفوظ رکھا۔",
            tafseerSummaryEn = "Across Surahs Al-Baqarah, Al-A'raf, Yunus, Taha, Ash-Shu'ara, Al-Qasas, Ghafir, and An-Nazi'at, the Quran portrays Firaun as the archetype of arrogant political tyranny defeated by divine justice.",
            tafseerSummaryUr = "سورہ بقرہ، اعراف، یونس، طٰہٰ، شعراء، قصص، غافر اور نازعات میں فرعون کو تکبر و ظلم کی علامت قرار دے کر بتایا گیا کہ حق کے سامنے طاغوت کا انجام ہمیشہ ہلاکت ہے۔",
            triggers = setOf(
                "firaun", "firaon", "firoun", "feroun", "firawn", "pharaoh", "pharoah", "pharao",
                "فرعون", "آل فرعون", "ال فرعون", "فراعنہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 49, true, "Deliverance of Bani Israel from Firaun's people who slew their sons", "بنی اسرائیل کو آلِ فرعون کے شدید عذاب سے نجات"),
                QuranTopicVerseRef(2, 50, true, "Parting of the sea and drowning of Firaun's army before their eyes", "دریا کا شق ہونا اور آلِ فرعون کا غرق ہونا"),
                QuranTopicVerseRef(7, 103, true, "Prophet Musa (AS) sent with clear signs to Firaun and his chiefs", "حضرت موسیٰؑ کی فرعون اور اس کے سرداروں کی طرف بعثت"),
                QuranTopicVerseRef(10, 90, true, "Drowning of Firaun and his late, rejected declaration of belief", "غرق ہوتے وقت فرعون کا بے سود اقرارِ ایمان"),
                QuranTopicVerseRef(10, 92, true, "Allah preserves Firaun's body as a lasting sign for humanity", "آنے والی نسلوں کے لیے فرعون کے بدن کو محفوظ رکھنے کا اعلان"),
                QuranTopicVerseRef(20, 24, true, "Allah commands Musa (AS): 'Go to Firaun; indeed he has transgressed'", "حضرت موسیٰؑ کو حکم: فرعون کے پاس جاؤ کہ وہ سرکش ہو گیا ہے"),
                QuranTopicVerseRef(20, 43, true, "Musa (AS) and Harun (AS) sent to speak gently yet firmly to Firaun", "حضرت موسیٰؑ اور ہارونؑ کو فرعون کے پاس بھیجنا"),
                QuranTopicVerseRef(26, 16, true, "Message to Firaun to let Bani Israel go free", "فرعون سے بنی اسرائیل کو آزاد کرنے کا مطالبہ"),
                QuranTopicVerseRef(28, 4, true, "Firaun's tyranny, dividing people into factions and oppressing the weak", "فرعون کی سرکشی، زمین میں تفرقہ اور کمزوروں پر ظلم"),
                QuranTopicVerseRef(28, 38, true, "Firaun denies Allah and orders Haman to build a tower of baked clay", "فرعون کا تکبر اور ہامان کو بلند عمارت بنانے کا حکم"),
                QuranTopicVerseRef(40, 28, true, "The Believer from the family of Firaun (Momin Aal-e-Firaun) defends Musa (AS)", "مومنِ آلِ فرعون کا حضرت موسیٰؑ کے حق میں جرات مندانہ خطاب"),
                QuranTopicVerseRef(66, 11, true, "Bibi Asiya (SA), wife of Firaun, prays to Allah for a house in Paradise", "بی بی آسیہؑ (زوجہ فرعون) کی عظیم دعا اور استقامت"),
                QuranTopicVerseRef(79, 24, true, "Firaun's arrogant claim: 'I am your supreme lord'", "فرعون کا مغرور دعویٰ: میں تمہارا سب سے بڑا رب ہوں"),
                QuranTopicVerseRef(89, 10, true, "Firaun, lord of the stakes (ذی الاوتاد), punished for corruption", "میخوں والے فرعون کی سرکشی اور عذابِ الٰہی")
            ),
            relatedTopics = listOf("Hazrat Musa (AS)", "Haman", "Qaroon", "Namrood")
        ),
        QuranTopicProfile(
            id = "SABA_SHEBA",
            titleEn = "Saba (Sheba) & Queen Bilqis",
            titleUr = "قومِ سبا، ملکہ بلقیس اور حضرت سلیمانؑ",
            titleAr = "سبأ وملكة سبأ بلقيس",
            kind = TopicSectionKind.NATION_PLACE,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Saba (سبأ) is explicitly named in Surah An-Naml (27:22) and has an entire Surah named after it: Surah Saba (34:15).",
            mentionClarityUr = "صریح قرآنی ذکر — «سبا» کا صریح ذکر سورہ نمل (۲۷:۲۲) اور سورہ سبا (۳۴:۱۵) میں موجود ہے۔",
            summaryEn = "Saba was a prosperous kingdom in ancient Yemen blessed with two lush gardens. During Prophet Sulaiman's (AS) era, the Hoopoe (Hudhud) brought news of Queen Bilqis and her sun-worshipping people, who ultimately embraced Tawheed (27:22–44). Later generations of Saba turned ungrateful, leading to the historic flood of the Ma'rib Dam (Sail al-Arim, 34:15–19).",
            summaryUr = "سبا یمن کی ایک خوشحال مملکت تھی جسے دو سرسبز باغات کی نعمت حاصل تھی۔ حضرت سلیمانؑ کے دور میں ہدہد نے ملکہ سبا (بلقیس) کی خبر دی جو بالآخر توحید پر ایمان لے آئیں (سورہ نمل)۔ بعد کی نسلوں نے نعمتوں کی ناشکری کی تو سیلِ عرم (بندِ مآرب کے ٹوٹنے) سے ان کے باغات اجڑ گئے (سورہ سبا)۔",
            tafseerSummaryEn = "Surah An-Naml (27:22–44) highlights wise diplomacy and submission to Allah by the Queen of Sheba, while Surah Saba (34:15–21) warns nations against ingratitude (Kufran-e-Nemat).",
            tafseerSummaryUr = "سورہ نمل میں ملکہ سبا کی دانائی اور قبولِ حق بیان ہوا ہے جبکہ سورہ سبا (۳۴:۱۵ تا ۲۱) میں قوموں کو ناشکری کے عبرت ناک انجام سے آگاہ کیا گیا ہے۔",
            triggers = setOf(
                "saba", "sabaa", "sheba", "queen of sheba", "bilqis", "bilkees", "balqis", "hudhud", "takht e bilqis",
                "سبا", "سبأ", "قوم سبا", "ملکہ سبا", "بلقیس", "تخت بلقیس", "سیل عرم", "ہدہد"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(27, 22, true, "The Hoopoe (Hudhud) arrives before Prophet Sulaiman (AS) with sure news from Saba", "ہدہد کی حضرت سلیمانؑ کے دربار میں سبا کی یقینی خبر لے کر آمد"),
                QuranTopicVerseRef(27, 23, true, "Discovery of the Queen ruling over Saba with a mighty throne", "سبا پر حکومت کرنے والی ملکہ اور اس کے عظیم تخت کا ذکر"),
                QuranTopicVerseRef(27, 30, true, "Prophet Sulaiman's (AS) letter beginning with Bismillah sent to the Queen of Saba", "حضرت سلیمانؑ کا «بسم اللہ» سے شروع ہونے والا خط"),
                QuranTopicVerseRef(27, 40, true, "Asif ibn Barkhiya brings the Queen's throne in the blink of an eye through knowledge of the Book", "علمِ کتاب رکھنے والے (آصف بن برخیا) کا پلک جھپکنے میں تختِ بلقیس لے آنا"),
                QuranTopicVerseRef(27, 44, true, "Queen of Saba submits completely to Allah, Lord of the Worlds, alongside Sulaiman (AS)", "ملکہ سبا کا حضرت سلیمانؑ کے ساتھ رب العالمین پر ایمان لانا"),
                QuranTopicVerseRef(34, 15, true, "The land of Saba blessed with two fertile gardens — 'A good land and a Forgiving Lord'", "قومِ سبا کے دو سرسبز باغات اور پاکیزہ شہر کی نعمت"),
                QuranTopicVerseRef(34, 16, true, "After turning away in ingratitude, Allah sends the flood of the dam (Sail al-Arim)", "ناشکری کے سبب بند ٹوٹنے کا سیلاب (سیلِ عرم) اور باغات کی تبدیلی"),
                QuranTopicVerseRef(34, 18, true, "Blessed towns and safe travel routes once granted to Saba", "سبا اور بابرکت شہروں کے درمیان محفوظ سفری بستیاں"),
                QuranTopicVerseRef(34, 19, true, "Saba's ingratitude causes them to be scattered into lessons for history", "ناشکری کی وجہ سے قومِ سبا کا منتشر ہو کر عبرت کی کہانیاں بن جانا")
            ),
            relatedTopics = listOf("Hazrat Sulaiman (AS)", "Firaun", "Ashab-e-Kahf")
        ),
        QuranTopicProfile(
            id = "QAROON_KORAH",
            titleEn = "Qaroon (Korah) & His Treasures",
            titleUr = "قارون — غرورِ دولت اور زمین میں دھنسنے کا عبرت ناک واقعہ",
            titleAr = "قارون وكنوزه",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Qaroon (قارون) is explicitly named 4 times in the Holy Quran (28:76, 28:79, 29:39, 40:24).",
            mentionClarityUr = "صریح قرآنی ذکر — «قارون» کا نام قرآنِ مجید میں ۴ مرتبہ صراحت کے ساتھ آیا ہے (۲۸:۷۶، ۲۸:۷۹، ۲۹:۳۹، ۴۰:۲۴)۔",
            summaryEn = "Qaroon belonged to the people of Prophet Musa (AS) and was granted immense wealth whose keys alone weighed down a band of strong men. Rather than showing gratitude and helping the poor, he boasted 'I was given this only because of knowledge I possess.' Allah caused the earth to swallow him and his palace.",
            summaryUr = "قارون حضرت موسیٰؑ کی قوم سے تھا اور اسے اتنے خزانے دیے گئے تھے کہ ان کی کنجیاں طاقتور جماعت پر بھاری تھیں۔ جب اسے شکر اور احسان کی نصیحت کی گئی تو وہ غرور سے بولا کہ یہ مجھے میرے علم کی وجہ سے ملا ہے۔ بالآخر اللہ نے اسے اس کے محل سمیت زمین میں دھنسا دیا۔",
            tafseerSummaryEn = "Surah Al-Qasas (28:76–82) delivers a timeless warning against arrogance of wealth (Takabbur) and reminds believers that worldly splendor is fleeting compared to Allah's reward.",
            tafseerSummaryUr = "سورہ قصص (۲۸:۷۶ تا ۸۲) میں دولت کے غرور کی مذمت اور اس حقیقت کا بیان ہے کہ حقیقی کامیابی اللہ کی رضا اور آخرت کی بھلائی میں ہے۔",
            triggers = setOf(
                "qaroon", "qarun", "karoon", "korah", "qaron",
                "قارون", "خزانہ قارون", "خزانه قارون"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(28, 76, true, "Qaroon's immense wealth and arrogance toward the people of Musa (AS)", "قارون کے بے پناہ خزانے اور اس کی سرکشی کا بیان"),
                QuranTopicVerseRef(28, 77, true, "Seek the Home of the Hereafter through Allah's bounty and do good as Allah did good to you", "آخرت کی تلاش، احسان اور زمین میں فساد نہ پھیلانے کی نصیحت"),
                QuranTopicVerseRef(28, 78, true, "Qaroon's boast: 'I was given this only because of knowledge I have'", "قارون کا غرور: یہ دولت مجھے میرے علم کے سبب ملی ہے"),
                QuranTopicVerseRef(28, 79, true, "Qaroon parades in worldly pomp; those enamored with dunya envy him", "قارون کی شان و شوکت اور دنیا پرستوں کی حسرت"),
                QuranTopicVerseRef(28, 81, true, "Allah causes the earth to swallow Qaroon and his mansion with no helper to save him", "قارون اور اس کے گھر کا زمین میں دھنس جانا"),
                QuranTopicVerseRef(29, 39, true, "Qaroon, Firaun, and Haman rejected Musa's (AS) clear proofs in arrogance", "قارون، فرعون اور ہامان کا تکبر اور ہلاکت"),
                QuranTopicVerseRef(40, 24, true, "Prophet Musa (AS) sent with clear signs to Firaun, Haman, and Qaroon", "حضرت موسیٰؑ کی فرعون، ہامان اور قارون کی طرف بعثت")
            ),
            relatedTopics = listOf("Firaun", "Haman", "Hazrat Musa (AS)")
        ),
        QuranTopicProfile(
            id = "HAMAN",
            titleEn = "Haman — Minister of Firaun",
            titleUr = "ہامان — فرعون کا وزیر اور بلند عمارت کا واقعہ",
            titleAr = "هامان وزير فرعون",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Haman (هامان) is explicitly named 6 times across Surahs Al-Qasas, Al-Ankabut, and Ghafir.",
            mentionClarityUr = "صریح قرآنی ذکر — «ہامان» کا نام قرآنِ مجید میں ۶ مرتبہ صراحت کے ساتھ آیا ہے (سورہ قصص، عنکبوت اور غافر)۔",
            summaryEn = "Haman served as Firaun's chief minister and architect of oppression. Firaun commanded him to bake bricks of clay and construct a lofty tower (Sarh) in mockery of Prophet Musa's (AS) Lord. Both Firaun and Haman perished together in divine retribution.",
            summaryUr = "ہامان فرعون کا قریبی وزیر اور ظلم و استبداد میں اس کا شریک کار تھا۔ فرعون نے اسے مٹی پکا کر بلند عمارت بنانے کا حکم دیا تاکہ وہ حضرت موسیٰؑ کے رب تک پہنچنے کا دعویٰ کر سکے۔ بالآخر وہ بھی فرعون اور اس کے لشکر کے ساتھ غرق ہوا۔",
            tafseerSummaryEn = "Haman represents corrupt aides who enable tyranny; the Quran holds both rulers and their complicit ministers accountable (28:6, 28:8, 28:38, 40:36).",
            tafseerSummaryUr = "قرآنِ مجید میں ہامان کا ذکر اس اصول کو واضح کرتا ہے کہ ظالم حکمران کے ساتھ اس کے معاونین و وزراء بھی ظلم اور عذاب میں برابر کے شریک ہوتے ہیں۔",
            triggers = setOf("haman", "haaman", "ہامان", "هامان"),
            primaryVerses = listOf(
                QuranTopicVerseRef(28, 6, true, "Allah shows Firaun, Haman, and their soldiers the very thing they feared", "فرعون، ہامان اور ان کے لشکر کو وہی دکھانا جس سے وہ ڈرتے تھے"),
                QuranTopicVerseRef(28, 8, true, "Firaun and Haman were indeed wrongdoers (Khati'een)", "بے شک فرعون، ہامان اور ان کا لشکر خطاکار تھے"),
                QuranTopicVerseRef(28, 38, true, "Firaun orders Haman to bake clay and build a tall tower", "فرعون کا ہامان کو آگ جلا کر اینٹیں پکانے اور بلند محل بنانے کا حکم"),
                QuranTopicVerseRef(29, 39, true, "Qaroon, Firaun, and Haman could not outrun Allah's justice", "قارون، فرعون اور ہامان اللہ کی گرفت سے نہ بچ سکے"),
                QuranTopicVerseRef(40, 24, true, "Musa (AS) sent with clear proofs to Firaun, Haman, and Qaroon", "حضرت موسیٰؑ کو واضح نشانیوں کے ساتھ فرعون، ہامان اور قارون کے پاس بھیجا گیا"),
                QuranTopicVerseRef(40, 36, true, "Firaun says: 'O Haman, build me a tower that I may reach the pathways of the heavens'", "فرعون کا قول: اے ہامان! میرے لیے ایک بلند عمارت بنا")
            ),
            relatedTopics = listOf("Firaun", "Qaroon", "Hazrat Musa (AS)")
        ),
        QuranTopicProfile(
            id = "HAZRAT_MUSA_AS",
            titleEn = "Prophet Musa (AS) — Kaleemullah",
            titleUr = "حضرت موسیٰؑ (کلیم اللہ) — قرآنِ مجید میں تفصیلی ذکر",
            titleAr = "النبي موسى كليم الله عليه السلام",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Musa (AS) (موسى) is the most frequently mentioned Prophet in the Holy Quran (136 times across 34 Surahs).",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت موسیٰؑ کا اسمِ گرامی قرآنِ مجید میں سب سے زیادہ ۱۳۶ مرتبہ ۳۴ سورتوں میں آیا ہے۔",
            summaryEn = "Prophet Musa (AS), Kaleemullah (the one to whom Allah spoke directly), was saved as an infant from Firaun's decree, raised in Firaun's palace, spoke with Allah at Mount Tur (Sinai), received the miracles of the Staff (Asa) and Shining Hand (Yad-e-Baida), liberated Bani Israel, received the Torah, and journeyed with Khidr (AS) in Surah Al-Kahf.",
            summaryUr = "حضرت موسیٰ کلیم اللہؑ کو بچپن میں اللہ نے فرعون کے ظلم سے محفوظ رکھا، کوہِ طور پر شرفِ ہم کلامی عطا فرمایا، عصا اور یدِ بیضا کے معجزات دیے، بنی اسرائیل کو نجات دلائی، تورات عطا فرمائی اور سورہ کہف میں حضرت خضرؑ کے ساتھ علمی سفر کا ذکر فرمایا۔",
            tafseerSummaryEn = "Classical Shia Tafseer also notes the famous Hadith al-Manzilah comparing Imam Ali (AS) to Prophet Muhammad (SAW) just as Prophet Harun (AS) stood in relation to Prophet Musa (AS) (20:29–32).",
            tafseerSummaryUr = "تفسیرِ قرآن اور حدیثِ منزلت میں حضرت موسیٰؑ کی دعا (۲۰:۲۹ تا ۳۲) میں حضرت ہارونؑ کی وزارت اور حضرت علیؑ کی نسبتِ نبوی کا حسین تذکرہ ملتا ہے۔",
            triggers = setOf(
                "musa", "moosa", "moses", "hazrat musa", "prophet musa", "kaleemullah", "kalimullah", "asa e musa", "koh e toor",
                "موسی", "موسى", "موسیٰ", "حضرت موسی", "کلیم اللہ", "عصائے موسی", "کوہ طور"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 51, true, "Allah's appointment of forty nights with Prophet Musa (AS) at Mount Tur", "کوہِ طور پر حضرت موسیٰؑ سے چالیس راتوں کا وعدہ"),
                QuranTopicVerseRef(4, 164, true, "And Allah spoke directly to Musa (AS) — Kaleemullah", "اور اللہ نے حضرت موسیٰؑ سے براہِ راست کلام فرمایا"),
                QuranTopicVerseRef(7, 143, true, "Prophet Musa (AS) at Mount Sinai and the manifestation upon the mountain", "کوہِ طور پر تجلیِ الٰہی اور حضرت موسیٰؑ کا بے ہوش ہونا"),
                QuranTopicVerseRef(18, 60, true, "Prophet Musa (AS) journeys to the junction of the two seas to meet Khidr (AS)", "مجمع البحرین کی طرف حضرت موسیٰؑ کا حضرت خضرؑ سے ملاقات کا سفر"),
                QuranTopicVerseRef(20, 9, true, "Opening of the story of Musa (AS) and the sacred fire in the valley of Tuwa", "وادیِ طویٰ میں حضرت موسیٰؑ کی مناجات اور رسالت کا آغاز"),
                QuranTopicVerseRef(20, 25, true, "Famous Dua of Musa (AS): 'Rabbi ishrah li sadri' & asking for Harun (AS) as minister", "حضرت موسیٰؑ کی مشہور دعا: ربّ اشرح لی صدری اور ہارونؑ کی وزارت کی درخواست"),
                QuranTopicVerseRef(26, 63, true, "Musa (AS) strikes the sea with his staff and it parts like towering mountains", "عصائے موسیٰؑ سے دریا کا شق ہو کر عظیم پہاڑوں جیسا ہو جانا"),
                QuranTopicVerseRef(28, 7, true, "Inspiration to the mother of Musa (AS) to place him in the river with Allah's promise", "والدہِ موسیٰؑ کو وحی اور دریا میں ڈالنے پر حفاظت کا وعدہ")
            ),
            relatedTopics = listOf("Firaun", "Haman", "Qaroon", "Hazrat Khidr (AS)")
        ),
        QuranTopicProfile(
            id = "HAZRAT_IBRAHIM_AS",
            titleEn = "Prophet Ibrahim (AS) — Khalilullah & Zibh-e-Ismail",
            titleUr = "حضرت ابراہیمؑ (خلیل اللہ) — امامت، تعمیرِ کعبہ اور قربانیِ اسماعیلؑ",
            titleAr = "النبي إبراهيم خليل الله وإسماعيل عليهما السلام",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Ibrahim (AS) (إبراهيم) is explicitly named 69 times across 25 Surahs, including Surah Ibrahim (Surah 14).",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت ابراہیمؑ کا نام قرآنِ مجید کی ۲۵ سورتوں میں ۶۹ مرتبہ آیا ہے اور پوری سورہ ۱۴ (سورہ ابراہیم) آپؑ کے نام پر ہے۔",
            summaryEn = "Prophet Ibrahim (AS), Friend of Allah (Khalilullah), stood firm for pure Tawheed, smashed idols, debated Namrood (2:258), survived the blazing fire (21:69), built the Sacred Kaaba with Prophet Ismail (AS) (2:127), passed the supreme test of sacrifice (37:102–107), and was elevated to the station of Imamah for humanity (2:124).",
            summaryUr = "حضرت ابراہیم خلیل اللہؑ توحید کے عظیم علمبردار تھے۔ آپؑ نے بت شکنی کی، نمرود سے مناظرہ کیا، آتشِ نمرود سے محفوظ رہے، حضرت اسماعیلؑ کے ساتھ خانہ کعبہ تعمیر کیا، عظیم قربانی کے امتحان میں کامیاب ہوئے اور اللہ نے آپؑ کو تمام انسانوں کا امام (۲:۱۲۴) قرار دیا۔",
            tafseerSummaryEn = "In Shia Tafseer (Al-Mizan), Surah Al-Baqarah 2:124 establishes the divine covenant of Imamah ('My covenant does not reach the wrongdoers'), proving the infallibility (Ismah) of the Imams from Ibrahim's (AS) noble lineage.",
            tafseerSummaryUr = "تفسیر المیزان کے مطابق آیتِ امامت (۲:۱۲۴: «لَا یَنَالُ عَہْدِی الظَّالِمِینَ») امام کے معصوم ہونے کی محکم ترین قرآنی دلیل ہے۔",
            triggers = setOf(
                "ibrahim", "ibraheem", "ebrahim", "abraham", "hazrat ibrahim", "prophet ibrahim", "khalilullah",
                "ismail", "ishmael", "zibah ismail", "qurbani ismail", "sacrifice of ismail", "tameer e kaaba",
                "ابراہیم", "ابراهيم", "حضرت ابراہیم", "خلیل اللہ", "اسماعیل", "حضرت اسماعیل", "قربانی اسماعیل", "ذبح اسماعیل"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 124, true, "Allah tests Ibrahim (AS) and appoints him Imam for mankind; 'My covenant does not include wrongdoers'", "آیتِ امامت: امتحان کے بعد حضرت ابراہیمؑ کو انسانوں کا امام مقرر کرنا"),
                QuranTopicVerseRef(2, 127, true, "Prophet Ibrahim (AS) and Prophet Ismail (AS) raising the foundations of the Kaaba", "حضرت ابراہیمؑ اور اسماعیلؑ کا خانہ کعبہ کی بنیادیں بلند کرنا"),
                QuranTopicVerseRef(2, 258, true, "Prophet Ibrahim's (AS) rational debate with the arrogant king (Namrood)", "مغرور بادشاہ (نمرود) کے ساتھ حضرت ابراہیمؑ کا مناظرہ"),
                QuranTopicVerseRef(4, 125, true, "And Allah took Ibrahim (AS) as an intimate friend (Khalil)", "اور اللہ نے ابراہیمؑ کو اپنا خلیل (دوست) بنایا"),
                QuranTopicVerseRef(6, 76, true, "Ibrahim's (AS) argument against worshipping setting stars, moon, and sun", "ستارے، چاند اور سورج کے غروب سے توحید پر استدلال"),
                QuranTopicVerseRef(14, 37, true, "Ibrahim's (AS) heartfelt prayer for Makkah and his righteous descendants", "مکہ مکرمہ اور اپنی ذریت کے لیے حضرت ابراہیمؑ کی دعا"),
                QuranTopicVerseRef(21, 69, true, "Miracle of the fire becoming cool and peaceful for Ibrahim (AS)", "حضرت ابراہیمؑ پر آگ کا ٹھنڈا اور سلامتی والا ہو جانا"),
                QuranTopicVerseRef(37, 102, true, "The supreme test of sacrifice with Prophet Ismail (AS): 'O my father, do as you are commanded'", "حضرت اسماعیلؑ کی قربانی کا خواب اور بیٹے کا تسلیم و رضا سے جواب"),
                QuranTopicVerseRef(37, 107, true, "And We ransomed him with a Great Sacrifice (Zibh-e-Azeem)", "اور ہم نے ایک ذبحِ عظیم کے ذریعے ان کا فدیہ دیا")
            ),
            relatedTopics = listOf("Namrood", "Karbala", "Hazrat Musa (AS)")
        ),
        QuranTopicProfile(
            id = "ASHAB_E_KAHF",
            titleEn = "Ashab-e-Kahf (Companions of the Cave)",
            titleUr = "اصحابِ کہف — ایمان، توحید اور غار کا معجزہ",
            titleAr = "أصحاب الكهف والرقيم",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Ashab al-Kahf (أصحاب الكهف) are explicitly mentioned and narrated in Surah Al-Kahf (18:9–26).",
            mentionClarityUr = "صریح قرآنی ذکر — «اصحابِ کہف» کا تفصیلی واقعہ سورہ کہف کی آیات ۹ تا ۲۶ میں صراحت کے ساتھ بیان ہوا ہے۔",
            summaryEn = "A group of faithful young men refused to bow to idols under a tyrannical ruler (Decius / Daqyanus) and sought refuge in a mountain cave with their loyal dog. Allah cast a miraculous sleep over them for 309 lunar years, turning their bodies and shielding them from the sun, then awakened them as a living sign of the Resurrection (Qiyamah).",
            summaryUr = "ایماندار نوجوانوں کی ایک جماعت نے ظالم بادشاہ (دقیانوس) کے شرک سے انکار کر کے اپنے ایمان کی حفاظت کے لیے غار میں پناہ لی، ان کا وفادار کتا بھی ساتھ تھا۔ اللہ نے انہیں ۳۰۹ سال تک معجزاتی نیند سلائے رکھا اور پھر بیدار کیا تاکہ قیامت اور وعدہِ الٰہی کی سچائی واضح ہو جائے۔",
            tafseerSummaryEn = "Tafseer highlights Surah Al-Kahf (18:10) as a powerful supplication for mercy and guidance in times of trial, and emphasizes standing firm for faith despite societal pressure.",
            tafseerSummaryUr = "سورہ کہف کی آیت ۱۰ («رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً...») آزمائش کے وقت رحمت اور ہدایت کی بہترین قرآنی دعا ہے۔",
            triggers = setOf(
                "ashab e kahf", "ashab-e-kahf", "ashab kahf", "ashaab e kahf", "kahf",
                "companions of the cave", "people of the cave", "sleepers of the cave", "seven sleepers",
                "اصحاب کہف", "اصحاب الكهف", "اصحاب كهف", "کہف", "غار والے"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(18, 9, true, "Opening mention of the Companions of the Cave and the Inscription (Al-Raqim)", "اصحابِ کہف اور رقیم کے عجیب و غریب نشانی ہونے کا بیان"),
                QuranTopicVerseRef(18, 10, true, "The youths flee to the cave praying: 'Our Lord, grant us mercy from Yourself and guide our affair'", "نوجوانوں کا غار میں پناہ لینا اور رحمت و ہدایت کی دعا"),
                QuranTopicVerseRef(18, 13, true, "They were youths who believed in their Lord and Allah increased them in guidance", "وہ ایماندار نوجوان تھے جنہیں اللہ نے ہدایت میں بڑھا دیا"),
                QuranTopicVerseRef(18, 18, true, "Allah turns them right and left while their dog stretches its forelegs at the entrance", "غار میں ان کے پہلو بدلنے اور کتے کے دہلیز پر بیٹھنے کا منظر"),
                QuranTopicVerseRef(18, 19, true, "Their awakening after centuries, thinking they slept only a day or part of a day", "صدیوں بعد بیدار ہونا اور شہر سے پاکیزہ کھانا منگوانا"),
                QuranTopicVerseRef(18, 25, true, "They remained in their cave three hundred years and added nine (309 lunar years)", "غار میں تین سو نو (۳۰۹) سال قیام کرنے کا ذکر")
            ),
            relatedTopics = listOf("Zulqarnain", "Hazrat Musa (AS)", "Saba")
        ),
        QuranTopicProfile(
            id = "ZULQARNAIN",
            titleEn = "Zulqarnain (Dhul-Qarnayn) & Yajooj Majooj Barrier",
            titleUr = "ذوالقرنین اور یاجوج ماجوج کی آہنی دیوار",
            titleAr = "ذو القرنين وسد يأجوج ومأجوج",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Dhul-Qarnayn (ذو القرنين) is explicitly named 3 times in Surah Al-Kahf (18:83, 18:86, 18:94).",
            mentionClarityUr = "صریح قرآنی ذکر — «ذوالقرنین» کا نام سورہ کہف (آیات ۸۳ تا ۹۸) میں ۳ مرتبہ صراحت کے ساتھ آیا ہے۔",
            summaryEn = "Zulqarnain was a righteous, divinely empowered ruler granted mastery over means and resources. He journeyed to the setting place of the sun (West), the rising place of the sun (East), and a mountain pass where oppressed people pleaded for protection against Yajooj & Majooj (Gog & Magog). Without demanding tribute, he built a massive barrier of iron sheets and molten copper.",
            summaryUr = "ذوالقرنین ایک عادل اور صالح حکمران تھے جنہیں اللہ نے زمین میں عظیم اسباب عطا فرمائے۔ انہوں نے مغرب، مشرق اور دو پہاڑوں کے درمیانی درے کا سفر کیا جہاں مظلوم قوم کی درخواست پر بغیر کسی معاوضے کے لوہے اور پگھلے ہوئے تانبے سے یاجوج و ماجوج کے خلاف مضبوط دیوار تعمیر کی۔",
            tafseerSummaryEn = "In Tafseer Al-Mizan and Tafseer-e-Namoona, Zulqarnain is presented as the model of ethical power—using authority to establish justice, protect the oppressed, and attribute all success humbly to Allah's mercy (18:98).",
            tafseerSummaryUr = "تفسیر المیزان اور نمونہ کے مطابق ذوالقرنین عادلانہ حکمرانی، مظلوموں کی مدد اور تمام کامیابیوں کو اللہ کی رحمت قرار دینے کی روشن مثال ہیں۔",
            triggers = setOf(
                "zulqarnain", "zulqarnayn", "dhulqarnain", "dhulqarnayn", "dhul qarnayn", "zul qarnain",
                "zulkarnain", "yajooj", "majooj", "yajuj", "majuj", "gog", "magog",
                "ذوالقرنین", "ذو القرنين", "ذوالقرنين", "یاجوج ماجوج", "يأجوج ومأجوج"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(18, 83, true, "They ask you about Dhul-Qarnayn; say: 'I will recite to you an account of him'", "ذوالقرنین کے بارے میں سوال اور اللہ کا ان کا تذکرہ فرمانا"),
                QuranTopicVerseRef(18, 84, true, "Allah established him firmly on earth and gave him the means to everything", "اللہ نے انہیں زمین میں اقتدار اور ہر چیز کے اسباب عطا فرمائے"),
                QuranTopicVerseRef(18, 86, true, "His journey to the farthest West and his principle of justice", "مغرب کی انتہا تک سفر اور عدل و انصاف کا اصول"),
                QuranTopicVerseRef(18, 90, true, "His journey to the rising place of the sun in the East", "مشرق (طلوعِ آفتاب) کی جانب سفر"),
                QuranTopicVerseRef(18, 94, true, "People ask Dhul-Qarnayn for protection from Yajooj and Majooj", "مظلوم قوم کی یاجوج و ماجوج کے فساد سے حفاظت کی درخواست"),
                QuranTopicVerseRef(18, 96, true, "Constructing the fortified wall of iron blocks and molten copper", "لوہے کے ٹکڑوں اور پگھلے ہوئے تانبے سے مضبوط آہنی دیوار کی تعمیر"),
                QuranTopicVerseRef(18, 98, true, "Zulqarnain's humility: 'This is a mercy from my Lord'", "ذوالقرنین کا عاجزانہ قول: یہ میرے رب کی رحمت ہے"),
                QuranTopicVerseRef(21, 96, true, "Until when Yajooj and Majooj are let loose and they swiftly swarm from every mound", "یہاں تک کہ جب یاجوج اور ماجوج کھول دیے جائیں گے اور وہ ہر بلندی سے دوڑتے ہوئے آئیں گے")
            ),
            relatedTopics = listOf("Ashab-e-Kahf", "Saba", "Hazrat Sulaiman (AS)")
        ),
        QuranTopicProfile(
            id = "KARBALA_QURANIC_REFERENCES",
            titleEn = "Karbala & Imam Hussain (AS) — Quranic References",
            titleUr = "کربلا اور امام حسینؑ — قرآنی آیات و تفسیری حوالہ جات",
            titleAr = "كربلاء والإمام الحسين عليه السلام في التفسير القرآني",
            kind = TopicSectionKind.AHLUL_BAYT_THEMATIC,
            isExplicitlyNamedInQuran = false,
            mentionClarityEn = "Thematic & Tafseeri Reference — The place name 'Karbala' is NOT literally written in the Quran; authentic Shia Hadith & Tafseer (Al-Mizan, Tafseer-e-Qummi, Tafseer-e-Burhan) connect these verses to Imam Hussain (AS), Ahlul Bayt (AS), and the Martyrs of Karbala.",
            mentionClarityUr = "تفسیری و موضوعاتی حوالہ — لفظ «کربلا» قرآن میں صراحتاً نہیں آیا؛ مستند شیعہ تفاسیر و روایاتِ معصومینؑ (المیزان، برہان، قمی) میں ان آیات کا مصداق امام حسینؑ، اہلِ بیتؑ اور شہداءِ کربلا بیان کیا گیا ہے۔",
            summaryEn = "Classical Shia exegetes highlight several foundational Quranic verses linked to Imam Hussain (AS) and Karbala: Surah Al-Fajr (89:27–30, known as Surah of Imam Hussain AS — 'O tranquil soul!'), Zibh-e-Azeem (37:107 — the Great Sacrifice), the Martyrs alive with their Lord (3:169), Ayat-e-Tat'heer (33:33), Ayat-e-Mawaddat (42:23), and the heavens & earth weeping (44:29).",
            summaryUr = "مستند شیعہ تفاسیر میں امام حسینؑ اور واقعہ کربلا سے متعلق نمایاں قرآنی حوالہ جات میں نفسِ مطمئنہ (سورہ فجر ۸۹:۲۷ تا ۳۰)، ذبحِ عظیم (۳۷:۱۰۷)، شہداء کی ابدی حیات (۳:۱۶۹)، آیتِ تطہیر (۳۳:۳۳)، آیتِ مودت (۴۲:۲۳)، اور آسمان و زمین کا رونا (۴۴:۲۹) شامل ہیں۔",
            tafseerSummaryEn = "Imam Ja'far al-Sadiq (AS) explicitly called Surah Al-Fajr 'Surah al-Hussain (AS)' and explained that 'O tranquil soul' (89:27) refers pre-eminently to Imam Hussain ibn Ali (AS). Similarly, 3:169 affirms the eternal life of martyrs slain in Allah's path.",
            tafseerSummaryUr = "امام جعفر صادقؑ سے مروی ہے کہ سورہ فجر امام حسینؑ کی سورہ ہے اور «یَا أَیَّتُہَا النَّفْسُ الْمُطْمَئِنَّةُ» کا کامل مصداق امام حسینؑ ہیں۔",
            triggers = setOf(
                "karbala", "kerbala", "karbla", "ashura", "ashoora", "imam hussain", "hussain", "husayn",
                "shuhada e karbala", "karbala quran", "zibh e azeem", "nafs e mutmainnah", "waqia karbala",
                "کربلا", "كربلاء", "عاشورا", "عاشوراء", "امام حسین", "شہداء کربلا", "ذبح عظیم", "واقعہ کربلا"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(89, 27, false, "Surah Al-Fajr ('Surah of Imam Hussain AS'): 'O tranquil soul (Nafs-e-Mutma'innah)!'", "سورہ فجر (امام صادقؑ کے مطابق سورہ امام حسینؑ): اے نفسِ مطمئنہ!"),
                QuranTopicVerseRef(89, 28, false, "'Return to your Lord, well-pleased and pleasing to Him'", "اپنے رب کی طرف راضی و مرضی ہو کر لوٹ آ"),
                QuranTopicVerseRef(37, 107, false, "'And We ransomed him with a Great Sacrifice (Zibh-e-Azeem)' — linked in narrations to Imam Hussain (AS)", "ذبحِ عظیم: روایاتِ اہلِ بیتؑ میں امام حسینؑ کی عظیم قربانی کی طرف اشارہ"),
                QuranTopicVerseRef(3, 169, false, "'Never think of those slain in the way of Allah as dead; rather they are alive with their Lord'", "راہِ خدا کے شہداء کو مردہ گمان نہ کرو بلکہ وہ اپنے رب کے پاس زندہ ہیں"),
                QuranTopicVerseRef(33, 33, false, "Ayat-e-Tat'heer — Purity of the Ahlul Bayt (AS), including Imam Hussain (AS)", "آیتِ تطہیر: اہلِ بیتِ رسولؐ (بشمول امام حسینؑ) کی کامل طہارت"),
                QuranTopicVerseRef(42, 23, false, "Ayat-e-Mawaddat — Love of the Prophet's (SAW) near kin (Ahlul Bayt AS)", "آیتِ مودت: رسالت کا اجر قرابتدارانِ رسولؐ (اہلِ بیتؑ) کی محبت"),
                QuranTopicVerseRef(44, 29, false, "Heavens and earth did not weep for Firaun's people — narrations state they wept only for Yahya (AS) and Imam Hussain (AS)", "آسمان و زمین کا رونا: روایات کے مطابق آسمان حضرت یحییٰؑ اور امام حسینؑ کی شہادت پر رویا"),
                QuranTopicVerseRef(17, 33, false, "'Whoever is slain unjustly, We have given his heir (Wali) authority' — linked in Tafseer to Imam Mahdi (AJTF) avenging Imam Hussain (AS)", "مظلوم کے ولی کو اختیار: تفاسیر میں امام حسینؑ کے خون کے وارث امام مہدیؑ کی طرف اشارہ")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Ahlul Bayt", "Shahadat")
        ),
        QuranTopicProfile(
            id = "HAZRAT_YUSUF_AS",
            titleEn = "Prophet Yusuf (AS) — Ahsan al-Qasas",
            titleUr = "حضرت یوسفؑ — احسن القصص (بہترین قصہ)",
            titleAr = "النبي يوسف عليه السلام",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Yusuf (AS) (يوسف) is explicitly named 27 times, with the entire Surah Yusuf (Surah 12) devoted to his story.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت یوسفؑ کا نام قرآن میں ۲۷ مرتبہ آیا ہے اور پوری سورہ یوسف (سورہ ۱۲) آپؑ کے قصے پر مشتمل ہے۔",
            summaryEn = "Called 'the best of stories' (Ahsan al-Qasas), Surah Yusuf narrates his prophetic dream of eleven stars, the sun and moon bowing to him, betrayal by his brothers, steadfast chastity in Egypt, prison, dream interpretation, rise to treasury leadership, and merciful reunion with Prophet Yaqub (AS).",
            summaryUr = "قرآن نے قصہِ یوسفؑ کو «احسن القصص» قرار دیا ہے، جس میں آپؑ کا خواب، بھائیوں کا کنویں میں ڈالنا، عفت و پاکدامنی، قید، خوابوں کی تعبیر، مصر کی وزارت اور حضرت یعقوبؑ سے ملاپ بیان ہوا ہے۔",
            tafseerSummaryEn = "Surah Yusuf teaches patience (Sabr-e-Jameel), reliance on Allah in adversity, chastity, and forgiveness toward those who wronged you.",
            tafseerSummaryUr = "سورہ یوسف صبرِ جمیل، پاکدامنی، توکل اور عفو و درگزر کا عظیم قرآنی درس دیتی ہے۔",
            triggers = setOf(
                "yusuf", "yousuf", "yousaf", "joseph", "zulaikha", "yaqub", "yaqoob", "jacob", "ahsan ul qasas",
                "یوسف", "حضرت یوسف", "یعقوب", "حضرت یعقوب", "زلیخا", "احسن القصص"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(12, 3, true, "Allah reveals to the Prophet (SAW) the most beautiful of stories (Ahsan al-Qasas)", "احسن القصص کا آغاز"),
                QuranTopicVerseRef(12, 4, true, "Yusuf's (AS) dream of eleven stars, the sun, and the moon prostrating to him", "حضرت یوسفؑ کا گیارہ ستاروں، سورج اور چاند کا خواب"),
                QuranTopicVerseRef(12, 18, true, "Prophet Yaqub's (AS) response: 'Beautiful patience (Sabrun Jameel), and Allah is the One sought for help'", "حضرت یعقوبؑ کا فرمان: صبرِ جمیل، اور اللہ ہی سے مدد مانگی جاتی ہے"),
                QuranTopicVerseRef(12, 23, true, "Yusuf's (AS) steadfast chastity: 'I seek refuge in Allah!'", "حضرت یوسفؑ کی پاکدامنی اور «معاذ اللہ»"),
                QuranTopicVerseRef(12, 55, true, "Yusuf (AS) appointed over the storehouses of the land as a trustworthy guardian and knowledgeable leader", "حضرت یوسفؑ کی مصر کے خزانوں پر امین اور دانا وزیر کے طور پر تقرری"),
                QuranTopicVerseRef(12, 86, true, "Prophet Yaqub (AS): 'I complain of my grief and sorrow only to Allah'", "حضرت یعقوبؑ کا فرمان: میں اپنے غم و اندوہ کی شکایت صرف اللہ سے کرتا ہوں"),
                QuranTopicVerseRef(12, 92, true, "Yusuf (AS) forgives his brothers: 'No blame upon you today; may Allah forgive you'", "حضرت یوسفؑ کا اپنے بھائیوں کو معاف فرمانا"),
                QuranTopicVerseRef(12, 100, true, "Fulfillment of Yusuf's (AS) dream as his parents and brothers bow in honor and enter Egypt in peace", "حضرت یوسفؑ کے خواب کی تعبیر اور والدین و بھائیوں سے ملاپ")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Hazrat Musa (AS)", "Patience")
        ),
        QuranTopicProfile(
            id = "HAZRAT_SULAIMAN_AS",
            titleEn = "Prophet Sulaiman (AS) — Wisdom & Kingdom",
            titleUr = "حضرت سلیمانؑ — حکمت، پرندوں کی بولی اور عظیم سلطنت",
            titleAr = "النبي سليمان عليه السلام",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Sulaiman (AS) (سليمان) is explicitly named 17 times in the Holy Quran.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت سلیمانؑ کا نام قرآنِ مجید میں ۱۷ مرتبہ آیا ہے۔",
            summaryEn = "Son of Prophet Dawood (AS), Prophet Sulaiman (AS) was taught the speech of birds and ants, commanded the winds and jinn by Allah's leave, spoke with the ant in the Valley of Ants, and invited Queen Bilqis of Saba to Tawheed.",
            summaryUr = "حضرت داؤدؑ کے فرزند حضرت سلیمانؑ کو پرندوں اور چیونٹیوں کی بولی کا علم، ہواؤں اور جنات پر اختیار اور عظیم حکمت عطا فرمائی گئی۔ آپؑ نے ملکہ سبا کو توحید کی دعوت دی۔",
            tafseerSummaryEn = "Surah An-Naml (27:15–44) emphasizes that Sulaiman (AS) saw his immense kingdom as a test of gratitude ('This is from the favor of my Lord to test whether I am grateful').",
            tafseerSummaryUr = "حضرت سلیمانؑ نے اپنی عظیم نعمتوں کو ہمیشہ «ہٰذَا مِن فَضْلِ رَبِّی» کہہ کر اللہ کے شکر کا امتحان قرار دیا۔",
            triggers = setOf("sulaiman", "suleman", "sulayman", "solomon", "hazrat sulaiman", "سلیمان", "سليمان", "حضرت سلیمان"),
            primaryVerses = listOf(
                QuranTopicVerseRef(27, 16, true, "Sulaiman (AS) inherits from Dawood (AS) and is taught the language of birds", "حضرت سلیمانؑ کو حضرت داؤدؑ کی وراثت اور پرندوں کی بولی کا علم"),
                QuranTopicVerseRef(27, 18, true, "The Valley of the Ants and Sulaiman's (AS) smile of gratitude", "وادیِ نمل (چیونٹیوں کی وادی) اور حضرت سلیمانؑ کا تبسم و شکر"),
                QuranTopicVerseRef(27, 30, true, "Sulaiman's (AS) letter to Saba opening with Bismillah", "ملکہ سبا کے نام حضرت سلیمانؑ کا خط"),
                QuranTopicVerseRef(34, 12, true, "Control of the winds and spring of molten copper granted to Sulaiman (AS)", "حضرت سلیمانؑ کے لیے ہواؤں کی تسخیر اور تانبے کا چشمہ"),
                QuranTopicVerseRef(38, 35, true, "Sulaiman's (AS) prayer for forgiveness and a unique kingdom", "حضرت سلیمانؑ کی مغفرت اور بے مثال سلطنت کی دعا")
            ),
            relatedTopics = listOf("Saba", "Zulqarnain", "Hazrat Dawood (AS)")
        ),
        QuranTopicProfile(
            id = "HAZRAT_NUH_AS",
            titleEn = "Prophet Nuh (AS) & The Great Ark (Tufan-e-Nuh)",
            titleUr = "حضرت نوحؑ اور کشتیِ نوح (طوفانِ نوح)",
            titleAr = "النبي نوح وسفينة النجاة",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Nuh (AS) (نوح) is explicitly named 43 times across 28 Surahs, including Surah Nuh (Surah 71).",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت نوحؑ کا نام ۲۸ سورتوں میں ۴۳ مرتبہ آیا ہے اور سورہ ۷۱ آپؑ کے نام پر ہے۔",
            summaryEn = "Prophet Nuh (AS) called his people to Allah for 950 years (29:14). When only a few believed, Allah commanded him to build the Ark (Safinat-un-Nuh), saving the believers from the great flood. The Prophet (SAW) famously compared his Ahlul Bayt (AS) to the Ark of Nuh (AS).",
            summaryUr = "حضرت نوحؑ نے ۹۵۰ سال تک اپنی قوم کو توحید کی دعوت دی۔ حکمِ الٰہی سے کشتی تیار کی جس میں اہلِ ایمان طوفان سے نجات پا گئے۔ حدیثِ سفینہ میں رسولِ اکرمؐ نے اہلِ بیتؑ کو کشتیِ نوحؑ سے تشبیہ دی۔",
            tafseerSummaryEn = "Surah Hud (11:25–48) details the construction of the Ark, the waves like mountains, and the Ark resting upon Mount Judi.",
            tafseerSummaryUr = "سورہ ہود (۱۱:۲۵ تا ۴۸) میں کشتی کی تعمیر، طوفان کی موجوں اور جودی پہاڑ پر کشتی کے ٹھہرنے کا تفصیلی بیان ہے۔",
            triggers = setOf(
                "nuh", "nooh", "noah", "ark", "flood", "kashti e nuh", "tufan e nuh", "toofan e nooh",
                "نوح", "حضرت نوح", "طوفان نوح", "کشتی نوح", "سفینہ نوح"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(11, 37, true, "Allah commands Nuh (AS): 'Construct the Ark under Our watchful eye and inspiration'", "حکمِ الٰہی: ہماری نگرانی اور وحی کے مطابق کشتی بناؤ"),
                QuranTopicVerseRef(11, 41, true, "'Embark therein; in the name of Allah is its course and its anchorage'", "کشتی میں سوار ہو جاؤ، اللہ ہی کے نام سے اس کا چلنا اور ٹھہرنا ہے"),
                QuranTopicVerseRef(11, 42, true, "The Ark sails with them through waves like mountains, and Nuh (AS) calls out to his son", "پہاڑوں جیسی موجوں میں کشتی کا سفر اور حضرت نوحؑ کا اپنے بیٹے کو پکارنا"),
                QuranTopicVerseRef(11, 44, true, "The flood subsides and the Ark comes to rest on Mount Judi", "طوفان کا تھمنا اور کشتی کا کوہِ جودی پر ٹھہرنا"),
                QuranTopicVerseRef(29, 14, true, "Prophet Nuh (AS) stayed among his people 950 years calling them to truth", "حضرت نوحؑ کی ۹۵۰ سالہ دعوتِ حق"),
                QuranTopicVerseRef(71, 1, true, "Opening of Surah Nuh — mission of warning his people", "سورہ نوح کا آغاز")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Hazrat Musa (AS)", "Karbala")
        ),
        QuranTopicProfile(
            id = "HAZRAT_ISA_MARYAM",
            titleEn = "Prophet Isa (AS) & Bibi Maryam (SA)",
            titleUr = "حضرت عیسیٰؑ اور بی بی مریمؑ",
            titleAr = "عيسى بن مريم ومريم الصديقة عليها السلام",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Isa (AS) (عيسى) is named 25 times and Bibi Maryam (SA) (مريم) is named 34 times — the only woman named explicitly in the Quran (Surah Maryam, Surah 19).",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت عیسیٰؑ کا نام ۲۵ مرتبہ اور بی بی مریمؑ کا نام ۳۴ مرتبہ (بشمول سورہ مریم) صراحت سے آیا ہے۔",
            summaryEn = "Bibi Maryam (SA) was chosen and purified above the women of her time. By Allah's word 'Be', she miraculously bore Prophet Isa (AS), who spoke in the cradle declaring himself a servant and prophet of Allah, healed the blind and lepers by Allah's leave, and was raised by Allah.",
            summaryUr = "بی بی مریمؑ کو اللہ نے برگزیدہ و پاکیزہ قرار دیا۔ معجزانہ ولادت کے بعد حضرت عیسیٰؑ نے گہوارے میں کلام فرمایا، اذنِ الٰہی سے بیماروں کو شفا دی اور توحید کی دعوت دی۔",
            tafseerSummaryEn = "Surah Aal-e-Imran (3:42–55) and Surah Maryam (19:16–34) present the pure Islamic monotheistic account of Maryam (SA) and Isa (AS).",
            tafseerSummaryUr = "سورہ آلِ عمران اور سورہ مریم میں حضرت مریمؑ کی پاکیزگی اور حضرت عیسیٰؑ کی رسالت و عبدیت کا واضح بیان ہے۔",
            triggers = setOf("isa", "eesa", "jesus", "maryam", "mariam", "mary", "masih", "messiah", "عیسی", "عيسى", "مریم", "مريم", "مسیح"),
            primaryVerses = listOf(
                QuranTopicVerseRef(3, 42, true, "Angels announce to Maryam (SA) that Allah has chosen and purified her", "فرشتوں کی بی بی مریمؑ کو برگزیدگی اور طہارت کی بشارت"),
                QuranTopicVerseRef(3, 45, true, "Glad tidings of the Messiah, Isa son of Maryam (AS)", "حضرت عیسیٰ مسیح ابنِ مریمؑ کی ولادت کی بشارت"),
                QuranTopicVerseRef(3, 59, true, "The likeness of Isa (AS) before Allah is as that of Adam (AS)", "اللہ کے نزدیک عیسیٰؑ کی مثال آدمؑ کی طرح ہے"),
                QuranTopicVerseRef(19, 30, true, "Infant Isa (AS) speaks from the cradle: 'Indeed I am the servant of Allah'", "گہوارے میں حضرت عیسیٰؑ کا کلام: میں اللہ کا بندہ ہوں"),
                QuranTopicVerseRef(4, 157, true, "Clarification that Isa (AS) was neither slain nor crucified, but raised by Allah", "حضرت عیسیٰؑ کو قتل و صلیب نہ کیے جانے اور اللہ کی طرف اٹھائے جانے کا بیان"),
                QuranTopicVerseRef(5, 114, true, "Isa son of Maryam prays for the sending down of a Table Spread (Ma'idah) from heaven", "حضرت عیسیٰ ابنِ مریمؑ کی آسمان سے مائدہ (دسترخوان) نازل ہونے کی دعا")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Hazrat Zakariya (AS)", "Mubahala")
        ),
        QuranTopicProfile(
            id = "ASHAB_E_FEEL",
            titleEn = "Ashab-e-Feel (People of the Elephant) & Abraha's Army",
            titleUr = "اصحابِ فیل اور ابرہہ کے لشکر کی ہلاکت",
            titleAr = "أصحاب الفيل",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Ashab al-Feel (أصحاب الفيل) are explicitly narrated in Surah Al-Feel (Surah 105:1–5).",
            mentionClarityUr = "صریح قرآنی ذکر — «اصحابِ فیل» کا مکمل واقعہ سورہ فیل (سورہ ۱۰۵) میں صراحت کے ساتھ بیان ہوا ہے۔",
            summaryEn = "In the year Prophet Muhammad (SAW) was born (Am al-Feel), the Yemeni ruler Abraha marched with elephants to destroy the Kaaba. Hazrat Abdul Muttalib (AS) declared 'The House has a Lord Who will protect it.' Allah sent flocks of Ababil birds pelting the army with stones of baked clay, protecting the Sacred Kaaba.",
            summaryUr = "عام الفیل (ولادتِ نبویؐ کے سال) ابرہہ ہاتھیوں کا لشکر لے کر خانہ کعبہ ڈھانے آیا۔ حضرت عبدالمطلبؑ نے فرمایا کہ اس گھر کا ایک رب ہے جو اس کی حفاظت کرے گا۔ اللہ نے ابابیل پرندوں کے جھنڈ بھیج کر لشکر کو تباہ کر دیا۔",
            tafseerSummaryEn = "Surah Al-Feel demonstrates Allah's direct protection of the Kaaba and foreshadows the dawn of the Final Prophethood in Makkah.",
            tafseerSummaryUr = "سورہ فیل خانہ کعبہ کی حفاظتِ الٰہی اور ظہورِ نبوتِ محمدیؐ کی تمہید کا بیان ہے۔",
            triggers = setOf(
                "ashab e feel", "ashab-e-feel", "ashabul feel", "abraha", "ababil", "ababeel", "elephant", "feel",
                "اصحاب فیل", "اصحاب الفيل", "ابرہہ", "ابرهه", "ابابیل", "ہاتھی والوں کا واقعہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(105, 1, true, "Have you not seen how your Lord dealt with the Companions of the Elephant?", "کیا آپ نے نہیں دیکھا کہ آپ کے رب نے اصحابِ فیل کے ساتھ کیا کیا؟"),
                QuranTopicVerseRef(105, 2, true, "Did He not make their treacherous plan go astray?", "کیا اس نے ان کی تدبیر کو بے کار نہیں کر دیا؟"),
                QuranTopicVerseRef(105, 3, true, "Allah sent against them flocks of birds (Tayran Ababil)", "ان پر پرندوں کے جھنڈ (ابابیل) بھیجے"),
                QuranTopicVerseRef(105, 4, true, "Pelting them with stones of hard-baked clay (Sijjeel)", "جو ان پر پکی ہوئی مٹی کے کنکر برساتے تھے"),
                QuranTopicVerseRef(105, 5, true, "Turning the invading army like devoured straw", "پس انہیں کھائے ہوئے بھوسے کی مانند کر دیا")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Saba", "Ashab-e-Kahf")
        ),
        QuranTopicProfile(
            id = "GHADIR_WILAYAH_MUBAHALA",
            titleEn = "Ghadir Khumm, Wilayah & Mubahala in the Quran",
            titleUr = "غدیرِ خم، آیتِ ولایت، اکمالِ دین اور مباہلہ — قرآنی آیات",
            titleAr = "الغدير والولاية والمباهلة في القرآن",
            kind = TopicSectionKind.AHLUL_BAYT_THEMATIC,
            isExplicitlyNamedInQuran = false,
            mentionClarityEn = "Classical Tafseeri Reference — Authentic Shia & classical Tafseer directly link verses 5:67 (Tableegh), 5:3 (Ikmal-e-Deen), 5:55 (Wilayah), and 3:61 (Mubahala) to Ghadir Khumm, Imam Ali (AS), and the Panjatan Pak (AS).",
            mentionClarityUr = "تفسیری حوالہ — مستند تفاسیر و روایات کے مطابق آیتِ تبلیغ (۵:۶۷)، آیتِ اکمالِ دین (۵:۳)، آیتِ ولایت (۵:۵۵) اور آیتِ مباہلہ (۳:۶۱) غدیر، ولایتِ امیرالمومنینؑ اور واقعہ مباہلہ کے موقع پر نازل ہوئیں۔",
            summaryEn = "Key verses establishing the spiritual guardianship (Wilayah) and high rank of Imam Ali (AS) and the Ahlul Bayt (AS): Ayat al-Tableegh (5:67), Perfection of Religion at Ghadir (5:3), Ayat al-Wilayah when Imam Ali (AS) gave his ring in Ruku (5:55), and Ayat al-Mubahala with the Christians of Najran (3:61).",
            summaryUr = "ولایتِ امیرالمومنینؑ اور فضیلتِ اہلِ بیتؑ سے متعلق بنیادی قرآنی آیات: آیتِ تبلیغ (۵:۶۷)، آیتِ اکمالِ دین (۵:۳)، حالتِ رکوع میں انگوٹھی صدقہ دینے پر آیتِ ولایت (۵:۵۵)، اور نجران کے عیسائیوں سے آیتِ مباہلہ (۳:۶۱)۔",
            tafseerSummaryEn = "Tafseer Al-Mizan and Tafseer-e-Namoona document extensive mutawatir narrations connecting 5:55 to Imam Ali (AS) and 3:61 to the Panjatan Pak (Prophet Muhammad SAW, Imam Ali, Bibi Fatima, Imam Hasan, and Imam Hussain AS).",
            tafseerSummaryUr = "تفسیر المیزان اور تفسیر نمونہ میں متواتر روایات کے ساتھ آیتِ ولایت (۵:۵۵) اور پنجتن پاکؑ کی شمولیت میں آیتِ مباہلہ (۳:۶۱) کی تفصیل بیان ہے۔",
            triggers = setOf(
                "ghadir", "ghadeer", "eid e ghadir", "wilayah", "wilayat", "ayat e wilayat",
                "tabligh", "ayat e tabligh", "ikmal e deen", "mubahala", "mubahila", "ayat e mubahila", "panjatan",
                "غدیر", "غدير", "ولایت", "ولايت", "آیت ولایت", "آیت تبلیغ", "اکمال دین", "مباہلہ", "مباهله", "آیت مباہلہ", "پنجتن"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(5, 67, true, "Ayat al-Tableegh — Command to deliver the decisive message at Ghadir Khumm", "آیتِ تبلیغ: غدیرِ خم کے موقع پر پیغامِ ولایت پہنچانے کا حکم"),
                QuranTopicVerseRef(5, 3, true, "Ayat al-Ikmal — 'Today I have perfected for you your religion and completed My favor'", "آیتِ اکمالِ دین: آج میں نے تمہارا دین کامل کر دیا"),
                QuranTopicVerseRef(5, 55, true, "Ayat al-Wilayah — Guardian is Allah, His Messenger, and those who give zakat while bowing in Ruku", "آیتِ ولایت: حالتِ رکوع میں زکوٰۃ (انگوٹھی) دینے والے ولیِ امر"),
                QuranTopicVerseRef(3, 61, true, "Ayat al-Mubahala — 'Our sons, our women, and ourselves' (Panjatan Pak AS)", "آیتِ مباہلہ: پنجتن پاکؑ کے ساتھ نجران کے وفد سے مباہلہ"),
                QuranTopicVerseRef(33, 33, true, "Ayat al-Tat'heer — Complete purification of the Ahlul Bayt (AS)", "آیتِ تطہیر: اہلِ بیتؑ سے ہر رجس کو دور رکھنے کا ارادہِ الٰہی")
            ),
            relatedTopics = listOf("Karbala", "Ahlul Bayt", "Hazrat Isa (AS)")
        ),
        QuranTopicProfile(
            id = "GHAZWA_E_BADR",
            titleEn = "Battle of Badr (Ghazwa-e-Badr & Yawm al-Furqan)",
            titleUr = "غزوہِ بدر (یوم الفرقان) — قرآنی آیات اور ملائکہ کی نصرت",
            titleAr = "غزوة بدر ويوم الفرقان",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Badr (بدر) is explicitly named in Surah Aal-e-Imran (3:123) and narrated in detail throughout Surah Al-Anfal (8:5–19, 8:41–44).",
            mentionClarityUr = "صریح قرآنی ذکر — «بدر» کا نام سورہ آلِ عمران (۳:۱۲۳) میں صراحت سے آیا ہے اور سورہ انفال میں یوم الفرقان کے عنوان سے تفصیلی بیان موجود ہے۔",
            summaryEn = "Fought on 17 Ramadan 2 AH, the Battle of Badr (Yawm al-Furqan — Day of Criterion) saw 313 ill-equipped believers triumph over a 1,000-strong Quraysh army through divine assistance, tranquility, rain, and ranks of angels, with Imam Ali (AS) leading the vanguard.",
            summaryUr = "۱۷ رمضان ۲ ہجری کو حق و باطل کا پہلا معرکہ «غزوہ بدر» پیش آیا جسے قرآن نے «یوم الفرقان» قرار دیا۔ اللہ تعالیٰ نے ۳۱۳ مومنین کی فرشتوں کے نزول، تسکینِ قلب اور بارش کے ذریعے نصرت فرمائی۔",
            tafseerSummaryEn = "Surah Aal-e-Imran (3:123–126) and Surah Al-Anfal (8:9–17, 8:41) highlight that true victory comes exclusively from Allah (`wa ma al-nasru illa min 'indillah`).",
            tafseerSummaryUr = "سورہ آلِ عمران اور سورہ انفال کے مطابق غزوہ بدر میں فتح اور فرشتوں کا نزول اس حقیقت کی علامت ہے کہ حقیقی نصرت صرف اللہ کی جانب سے ہوتی ہے۔",
            triggers = setOf(
                "badr", "badar", "ghazwa badr", "ghazwa e badr", "jang e badr", "battle of badr", "yawm al furqan", "yaum ul furqan",
                "بدر", "غزوہ بدر", "غزوه بدر", "جنگ بدر", "یوم الفرقان"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(3, 123, true, "And Allah certainly helped you at Badr while you were weak; so fear Allah that you may be grateful", "اور یقیناً اللہ نے بدر میں تمہاری مدد فرمائی جب تم کمزور تھے"),
                QuranTopicVerseRef(3, 124, true, "When you said to the believers: 'Is it not sufficient that your Lord should reinforce you with three thousand angels sent down?'", "کیا تمہارے لیے کافی نہیں کہ تمہارا رب تین ہزار نازل شدہ فرشتوں سے تمہاری مدد کرے"),
                QuranTopicVerseRef(3, 125, true, "If you are patient and God-fearing, your Lord will reinforce you with five thousand angels having marks", "اگر تم صبر اور تقویٰ اختیار کرو تو اللہ پانچ ہزار نشان زدہ فرشتوں سے مدد فرمائے گا"),
                QuranTopicVerseRef(8, 9, true, "When you sought help of your Lord and He answered: 'I will reinforce you with a thousand angels in succession'", "جب تم اپنے رب سے فریاد کر رہے تھے تو اس نے قبول فرمایا کہ میں ایک ہزار پے در پے فرشتوں سے مدد کروں گا"),
                QuranTopicVerseRef(8, 17, true, "And you did not kill them, rather Allah killed them; and you did not throw when you threw, rather Allah threw", "اور جب آپؐ نے کنکریاں پھینکیں تو وہ آپؐ نے نہیں بلکہ اللہ نے پھینکیں"),
                QuranTopicVerseRef(8, 41, true, "The Day of Criterion (Yawm al-Furqan), the day the two armies met at Badr", "یوم الفرقان — جس دن (بدر میں) دونوں لشکر آمنے سامنے ہوئے")
            ),
            relatedTopics = listOf("Ghazwa-e-Uhud", "Ghazwa-e-Khandaq", "Imam Ali (AS)")
        ),
        QuranTopicProfile(
            id = "GHAZWA_E_UHUD",
            titleEn = "Battle of Uhud (Ghazwa-e-Uhud)",
            titleUr = "غزوہِ اُحد — استقامت، آزمائش اور شہداء کی ابدی حیات",
            titleAr = "غزوة أحد في سورة آل عمران",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Narrative — Over 50 verses of Surah Aal-e-Imran (3:121–175) directly chronicle the Battle of Uhud.",
            mentionClarityUr = "صریح قرآنی بیان — سورہ آلِ عمران کی ۵۰ سے زائد آیات (۳:۱۲۱ تا ۱۷۵) میں غزوہِ احد کے واقعات، تیر اندازوں کی غفلت، رسولِ خداؐ اور حضرت علیؑ کی استقامت اور شہداءِ احد کی عظمت بیان ہوئی ہے۔",
            summaryEn = "In Shawwal 3 AH at Mount Uhud, the Muslims initially prevailed until archers left their assigned mountain pass for war spoils. When false rumors spread that the Prophet (SAW) had been martyred, many fled, while Imam Ali (AS) and a handful of steadfast companions shielded the Prophet (SAW).",
            summaryUr = "شوال ۳ ہجری میں غزوہِ احد کے دوران جب درّے پر متعین تیر اندازوں نے حکمِ نبویؐ چھوڑ کر مالِ غنیمت کی طرف توجہ کی تو پانسہ پلٹ گیا۔ افواہِ شہادت پر اکثر لوگ بھاگ کھڑے ہوئے مگر حضرت علیؑ نے پروانہ وار رسولِ اکرمؐ کا دفاع کیا۔",
            tafseerSummaryEn = "Surah Aal-e-Imran (3:144, 3:152–155, 3:169) immortalizes the lesson of obedience to the Prophet (SAW) and declares that the martyrs of Uhud (led by Hazrat Hamza AS) are alive with their Lord.",
            tafseerSummaryUr = "آیات ۳:۱۴۴، ۳:۱۵۲ تا ۱۵۵ اور ۳:۱۶۹ میں اطاعتِ رسولؐ کی اہمیت اور سید الشہداء حضرت حمزہؑ و شہداءِ احد کی ابدی زندگی کا اعلان ہے۔",
            triggers = setOf(
                "uhud", "ohad", "ohud", "ghazwa uhud", "ghazwa e uhud", "jang e uhud", "battle of uhud", "hazrat hamza",
                "احد", "أحد", "غزوہ احد", "غزوه احد", "جنگ احد", "شہداء احد"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(3, 121, true, "When you left your family in the morning to post the believers at their stations for the Battle of Uhud", "جب آپؐ صبح کے وقت مومنین کو جنگ (احد) کے مورچوں پر متعین کرنے کے لیے نکلے"),
                QuranTopicVerseRef(3, 140, true, "If a wound has touched you, a similar wound has touched the opposing people; such days We alternate among people", "اگر تمہیں زخم پہنچا ہے تو دشمن قوم کو بھی ویسا ہی زخم پہنچ چکا ہے؛ یہ ایام ہم لوگوں کے درمیان بدلتے رہتے ہیں"),
                QuranTopicVerseRef(3, 144, true, "Muhammad is not but a Messenger; if he were to die or be slain, would you turn back on your heels?", "محمدؐ تو صرف رسول ہیں؛ کیا اگر وہ وفات پا جائیں یا شہید کر دیے جائیں تو تم الٹے پاؤں پھر جاؤ گے؟"),
                QuranTopicVerseRef(3, 152, true, "Allah fulfilled His promise to you until you wavered and disputed about the order on the archers' mount", "اللہ نے اپنا وعدہ سچ کر دکھایا یہاں تک کہ تم نے ہمت ہاری اور حکم میں تنازع کیا"),
                QuranTopicVerseRef(3, 153, true, "When you were running uphill without looking back at anyone while the Messenger was calling you from behind", "جب تم پہاڑ پر چڑھے جا رہے تھے اور کسی کو مڑ کر نہ دیکھتے تھے جبکہ رسولؐ تمہیں پیچھے سے پکار رہے تھے"),
                QuranTopicVerseRef(3, 169, true, "Never think of those slain in the way of Allah as dead; rather, they are alive with their Lord, receiving provision", "جو لوگ راہِ خدا میں شہید ہوئے انہیں ہرگز مردہ گمان نہ کرو بلکہ وہ اپنے رب کے پاس زندہ ہیں اور رزق پا رہے ہیں")
            ),
            relatedTopics = listOf("Ghazwa-e-Badr", "Ghazwa-e-Khandaq", "Karbala")
        ),
        QuranTopicProfile(
            id = "GHAZWA_E_KHANDAQ_AHZAB",
            titleEn = "Battle of Khandaq / Ahzab (Battle of the Trench)",
            titleUr = "غزوہِ خندق (غزوہِ احزاب) — سورہ احزاب کی آیات",
            titleAr = "غزوة الخندق والأحزاب",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — An entire Surah, Surah Al-Ahzab (Surah 33:9–27), is named after and narrates the Battle of the Confederates (Khandaq).",
            mentionClarityUr = "صریح قرآنی ذکر — سورہ احزاب (سورہ ۳۳، آیات ۹ تا ۲۷) اسی غزوہ کے نام پر ہے اور اس کے تمام مراحل کو تفصیل سے بیان کرتی ہے۔",
            summaryEn = "When confederate tribes (Al-Ahzab) besieged Madinah, Salman al-Farsi (RA) proposed digging a defensive trench (Khandaq). When the champion Amr ibn Abd Wadd crossed the trench, Imam Ali (AS) defeated him in single combat, and Allah sent a fierce wind and unseen hosts that dispersed the siege.",
            summaryUr = "جب کفار کے متحدہ لشکروں (احزاب) نے مدینہ کا محاصرہ کیا تو حضرت سلمان فارسیؓ کے مشورے سے خندق کھودی گئی۔ عمرو بن عبد ود کے خندق پار کرنے پر حضرت علیؑ نے اسے شکست دی اور اللہ نے تیز آندھی اور غیبی لشکروں سے دشمن کا محاصرہ توڑ دیا۔",
            tafseerSummaryEn = "Classical commentators under 33:25 ('And Allah sufficed the believers in fighting') record the Prophet's (SAW) declaration: 'The strike of Ali on the Day of Khandaq is superior to the worship of both worlds (Thaqalayn).'",
            tafseerSummaryUr = "تفسیر المیزان و نمونہ میں آیت ۳۳:۲۵ («وَکَفَی اللَّہُ الْمُؤْمِنِینَ الْقِتَالَ») کے تحت ضربتِ علیؑ بروزِ خندق کی فضیلت متواتر روایات سے منقول ہے۔",
            triggers = setOf(
                "khandaq", "khandak", "ahzab", "ahzaab", "trench", "battle of the trench",
                "ghazwa khandaq", "ghazwa e khandaq", "ghazwa ahzab", "amr ibn abdwadd",
                "خندق", "احزاب", "غزوہ خندق", "غزوہ احزاب", "جنگ خندق"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(33, 9, true, "O you who believe, remember the favor of Allah upon you when armies came to you and We sent against them a wind and forces you did not see", "اے ایمان والو! اللہ کی نعمت یاد کرو جب تم پر لشکر چڑھ آئے تو ہم نے ان پر آندھی اور ایسے لشکر بھیجے جنہیں تم نے نہیں دیکھا"),
                QuranTopicVerseRef(33, 10, true, "When they came at you from above you and from below you, and when eyes shifted in terror and hearts reached the throats", "جب وہ تمہارے اوپر اور نیچے کی طرف سے چڑھ آئے اور خوف سے آنکھیں پتھرا گئیں اور کلیجے منہ کو آ گئے"),
                QuranTopicVerseRef(33, 21, true, "There has certainly been for you in the Messenger of Allah an excellent pattern (Uswatun Hasanah)", "تمہارے لیے رسول اللہؐ کی ذات میں بہترین نمونہِ عمل ہے"),
                QuranTopicVerseRef(33, 22, true, "When the believers saw the Confederate armies (Al-Ahzab), they said: 'This is what Allah and His Messenger promised us'", "جب مومنین نے احزاب کے لشکروں کو دیکھا تو پکار اٹھے کہ یہ وہی ہے جس کا اللہ اور اس کے رسولؐ نے ہم سے وعدہ فرمایا تھا"),
                QuranTopicVerseRef(33, 25, true, "And Allah repelled the disbelievers in their rage, not having obtained any good; and Allah sufficed the believers in battle", "اور اللہ نے کفار کو ان کے غیظ و غضب سمیت ناکام لوٹا دیا اور جنگ میں مومنین کے لیے اللہ ہی کافی ہو گیا")
            ),
            relatedTopics = listOf("Ghazwa-e-Badr", "Ghazwa-e-Uhud", "Imam Ali (AS)")
        ),
        QuranTopicProfile(
            id = "GHAZWA_E_HUNAYN_TABUK",
            titleEn = "Battles of Hunayn & Tabuk",
            titleUr = "غزوہِ حنین اور غزوہِ تبوک — سورہ توبہ کی آیات",
            titleAr = "غزوة حنين وغزوة تبوك",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Hunayn (حنين) is explicitly named in Surah At-Tawbah (9:25), and the expedition of Tabuk (Sa'at al-'Usrah) is detailed in Surah At-Tawbah (9:38–42, 9:117–118).",
            mentionClarityUr = "صریح قرآنی ذکر — «حنین» کا نام سورہ توبہ (۹:۲۵) میں صراحت سے آیا ہے اور غزوہِ تبوک (ساعۃ العسرۃ) کا ذکر سورہ توبہ کی آیات ۱۱۷ تا ۱۱۸ میں موجود ہے۔",
            summaryEn = "At Hunayn (8 AH), when some boasted of their large numbers (12,000), an ambush caused a sudden retreat until the Prophet (SAW), Imam Ali (AS), and the Banu Hashim stood firm and Allah sent down Sakina and unseen forces. Later at Tabuk (9 AH), the believers marched in scorching heat during the 'Hour of Hardship.'",
            summaryUr = "غزوہِ حنین (۸ ہجری) میں جب کثرتِ تعداد پر ناز کیا گیا اور اچانک حملے سے بھگدڑ مچ گئی تو رسولِ خداؐ اور حضرت علیؑ و بنی ہاشم ثابت قدم رہے اور اللہ نے سکینت اور غیبی لشکر نازل فرمائے۔ ۹ ہجری میں تنگدستی اور گرمی کے عالم میں غزوہِ تبوک پیش آیا۔",
            tafseerSummaryEn = "Surah At-Tawbah (9:25–26) teaches that military numbers avail nothing without Allah's help and inner steadfastness.",
            tafseerSummaryUr = "سورہ توبہ واضح کرتی ہے کہ کثرتِ تعداد بذاتِ خود فتح کی ضامن نہیں بلکہ اصل قوت اللہ کی نصرت اور ایمان و ثباتِ قدم ہے۔",
            triggers = setOf(
                "hunayn", "hunain", "ghazwa hunayn", "ghazwa e hunain", "tabuk", "ghazwa tabuk", "ghazwa e tabuk",
                "حنین", "حنين", "غزوہ حنین", "تبوک", "تبوك", "غزوہ تبوک", "جیش العسرۃ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(9, 25, true, "Allah has already given you victory in many regions and on the Day of Hunayn, when your great number pleased you, but it did not avail you at all", "اللہ نے بہت سے میدانوں میں اور حنین کے دن تمہاری مدد کی جب تمہیں اپنی کثرت نے خوش فہمی میں ڈالا مگر وہ تمہارے کچھ کام نہ آئی"),
                QuranTopicVerseRef(9, 26, true, "Then Allah sent down His tranquility upon His Messenger and upon the believers and sent down forces you did not see", "پھر اللہ نے اپنے رسولؐ اور مومنین پر اپنی سکینت نازل فرمائی اور ایسے لشکر اتارے جنہیں تم نے نہیں دیکھا"),
                QuranTopicVerseRef(9, 117, true, "Allah has certainly turned in mercy to the Prophet and the Muhajireen and Ansar who followed him in the hour of difficulty (Tabuk)", "اللہ نے نبیؐ، مہاجرین اور انصار پر رحمت سے توجہ فرمائی جنہوں نے تنگی کی گھڑی (تبوک) میں آپؐ کا ساتھ دیا"),
                QuranTopicVerseRef(9, 118, true, "And also to the three who were left behind until the earth, vast as it was, closed in upon them, and Allah accepted their repentance", "اور ان تین افراد کی توبہ بھی قبول فرمائی جو پیچھے رہ گئے تھے یہاں تک کہ زمین فراخی کے باوجود ان پر تنگ ہو گئی")
            ),
            relatedTopics = listOf("Ghazwa-e-Badr", "Sulh Hudaybiyyah", "Ghazwa-e-Khandaq")
        ),
        QuranTopicProfile(
            id = "SULH_HUDAYBIYYAH_FATH_MAKKAH",
            titleEn = "Treaty of Hudaybiyyah, Bay'at al-Ridwan & Conquest of Makkah",
            titleUr = "صلحِ حدیبیہ، بیعتِ رضوان اور فتحِ مکہ (سورہ فتح و نصر)",
            titleAr = "صلح الحديبية وبيعة الرضوان وفتح مكة",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Surah Al-Fath (Surah 48:1–29) and Surah An-Nasr (Surah 110:1–3) were revealed directly regarding the Treaty of Hudaybiyyah, Bay'at al-Ridwan under the tree, and the Conquest of Makkah.",
            mentionClarityUr = "صریح قرآنی بیان — پوری سورہ فتح (سورہ ۴۸) صلحِ حدیبیہ اور بیعتِ رضوان کے بارے میں اور سورہ نصر (سورہ ۱۱۰) فتحِ مکہ کے بارے میں نازل ہوئی۔",
            summaryEn = "In 6 AH at Hudaybiyyah, believers pledged allegiance to the Prophet (SAW) under the tree (Bay'at al-Ridwan, 48:18) and concluded a peace treaty that the Quran proclaimed a 'Clear Victory' (Fath-e-Mubeen, 48:1), paving the way for the peaceful entry into Masjid al-Haram and the Conquest of Makkah in 8 AH.",
            summaryUr = "۶ ہجری میں حدیبیہ کے مقام پر درخت کے نیچے بیعتِ رضوان (۴۸:۱۸) اور صلحِ حدیبیہ ہوئی جسے قرآن نے «فتحِ مبین» (۴۸:۱) قرار دیا، اور جس کے نتیجے میں ۸ ہجری میں فتحِ مکہ نصیب ہوئی۔",
            tafseerSummaryEn = "Surah Al-Fath demonstrates that peaceful wisdom and strategic patience often achieve far greater spiritual and historical victories than armed conflict.",
            tafseerSummaryUr = "سورہ فتح اس قرآنی حکمت کو ظاہر کرتی ہے کہ بصیرت پر مبنی امن اور صلح ظاہری جنگ سے بڑی «فتحِ مبین» ثابت ہوتی ہے۔",
            triggers = setOf(
                "hudaybiyyah", "hudaibiya", "hudaybiya", "sulh hudaibiya", "bayat ridwan", "bait e ridwan",
                "fath makkah", "fateh makkah", "fath e مکہ", "conquest of makkah", "fath e mubeen",
                "حدیبیہ", "صلح حدیبیہ", "بیعت رضوان", "فتح مکہ", "فتح مبین"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(48, 1, true, "Indeed, We have given you a clear conquest (Fathan Mubeena)", "بے شک ہم نے آپؐ کو ایک کھلی ہوئی فتح (فتحِ مبین) عطا فرمائی"),
                QuranTopicVerseRef(48, 10, true, "Indeed, those who pledge allegiance to you are actually pledging allegiance to Allah; the Hand of Allah is over their hands", "جو لوگ آپؐ کی بیعت کرتے ہیں وہ درحقیقت اللہ ہی کی بیعت کرتے ہیں؛ اللہ کا ہاتھ ان کے ہاتھوں کے اوپر ہے"),
                QuranTopicVerseRef(48, 18, true, "Certainly was Allah pleased with the believers when they pledged allegiance to you under the tree (Bay'at al-Ridwan)", "یقیناً اللہ مومنین سے راضی ہوا جب وہ (حدیبیہ میں) درخت کے نیچے آپؐ کی بیعت کر رہے تھے"),
                QuranTopicVerseRef(48, 27, true, "Certainly has Allah showed to His Messenger the vision in truth: you will surely enter al-Masjid al-Haram in safety", "بلاشبہ اللہ نے اپنے رسولؐ کو سچا خواب دکھایا کہ تم ان شاء اللہ امن و امان کے ساتھ مسجد الحرام میں داخل ہو گے"),
                QuranTopicVerseRef(110, 1, true, "When the victory of Allah has come and the Conquest (Surah An-Nasr)", "جب اللہ کی نصرت اور فتح (فتحِ مکہ) آ پہنچی")
            ),
            relatedTopics = listOf("Ghazwa-e-Badr", "Hijrat", "Hazrat Ibrahim (AS)")
        ),
        QuranTopicProfile(
            id = "ISRA_WAL_MIRAJ",
            titleEn = "Al-Isra wal-Mi'raj (The Prophet's Night Journey & Ascension)",
            titleUr = "واقعہِ معراج و اسراء — مسجد الحرام سے مسجد اقصیٰ اور سدرۃ المنتہیٰ",
            titleAr = "الإسراء والمعراج وسدرة المنتهى",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — The Night Journey (Al-Isra) is explicitly stated in Surah Al-Isra (17:1), and the heavenly Ascension (Al-Mi'raj) to Sidrat al-Muntaha is narrated in Surah An-Najm (53:1–18).",
            mentionClarityUr = "صریح قرآنی ذکر — سفرِ اسراء کا صریح بیان سورہ اسراء (۱۷:۱) میں اور معراجِ آسمانی و سدرۃ المنتہیٰ کا بیان سورہ نجم (۵۳:۱ تا ۱۸) میں موجود ہے۔",
            summaryEn = "By Allah's power, Prophet Muhammad (SAW) was taken by night from Masjid al-Haram in Makkah to Masjid al-Aqsa (Al-Isra, 17:1) and ascended through the heavens beyond Sidrat al-Muntaha (the Lote Tree of the Utmost Boundary) to the station of Qaba Qawsayn aw Adna (53:9), beholding the greatest signs of his Lord.",
            summaryUr = "اللہ تعالیٰ نے اپنے حبیب حضرت محمد مصطفیٰؐ کو رات کے ایک حصے میں مسجد الحرام سے مسجد اقصیٰ تک سیر کرائی (اسراء ۱۷:۱) اور وہاں سے آسمانوں کی بلندیوں، سدرۃ المنتہیٰ اور مقامِ «قاب قوسین او ادنیٰ» (نجم ۵۳:۹) تک عروج عطا فرمایا۔",
            tafseerSummaryEn = "Tafseer Al-Mizan and Namoona affirm that the Prophet's (SAW) Isra and Mi'raj was a real bodily and spiritual miracle demonstrating his supreme proximity to the Divine.",
            tafseerSummaryUr = "تفسیر المیزان اور تفسیر نمونہ کے مطابق معراجِ نبویؐ روحانی و جسمانی معجزہ اور خاتم الانبیاءؐ کے کمالِ قربِ الٰہی کی دلیل ہے۔",
            triggers = setOf(
                "miraj", "meraj", "mairaj", "meraaj", "isra", "shab e meraj", "waqia meraj", "waqia e meraj",
                "sidratul muntaha", "qaba qawsayn", "masjid al aqsa",
                "معراج", "اسراء", "شب معراج", "واقعہ معراج", "سدرۃ المنتہی", "قاب قوسین", "مسجد اقصی"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(17, 1, true, "Exalted is He Who took His Servant by night from al-Masjid al-Haram to al-Masjid al-Aqsa, whose surroundings We have blessed, to show him of Our signs", "پاک ہے وہ ذات جو اپنے بندے کو رات کے ایک حصے میں مسجد الحرام سے مسجد اقصیٰ تک لے گئی تاکہ ہم انہیں اپنی عظیم نشانیاں دکھائیں"),
                QuranTopicVerseRef(53, 8, true, "Then he approached and came closer", "پھر وہ قریب ہوئے اور اور زیادہ نزدیک آ گئے"),
                QuranTopicVerseRef(53, 9, true, "And was at a distance of two bow-lengths or nearer (Qaba Qawsayn aw Adna)", "پس دو کمانوں کے فاصلے کے برابر یا اس سے بھی قریب تر ہو گئے"),
                QuranTopicVerseRef(53, 13, true, "And certainly he saw him in another descent", "اور بلاشبہ آپؐ نے انہیں ایک اور بار بھی اترتے دیکھا"),
                QuranTopicVerseRef(53, 14, true, "At the Lote Tree of the Utmost Boundary (Sidrat al-Muntaha)", "سدرۃ المنتہیٰ کے پاس"),
                QuranTopicVerseRef(53, 15, true, "Near it is the Garden of Abode (Jannat al-Ma'wa)", "جس کے پاس جنت الماویٰ ہے"),
                QuranTopicVerseRef(53, 18, true, "He certainly saw of the greatest signs of his Lord", "یقیناً آپؐ نے اپنے رب کی بڑی بڑی آیات و نشانیاں دیکھیں")
            ),
            relatedTopics = listOf("Shaq-ul-Qamar", "Hijrat", "Ghadir & Wilayah")
        ),
        QuranTopicProfile(
            id = "SHAQ_UL_QAMAR",
            titleEn = "Shaq-ul-Qamar (Miracle of the Splitting of the Moon)",
            titleUr = "معجزہِ شق القمر (چاند کا دو ٹکڑے ہونا)",
            titleAr = "معجزة انشقاق القمر",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — The splitting of the moon (Inshiqaq al-Qamar) is explicitly stated in the opening verse of Surah Al-Qamar (54:1–2).",
            mentionClarityUr = "صریح قرآنی ذکر — سورہ قمر کی پہلی آیت («اقْتَرَبَتِ السَّاعَةُ وَانشَقَّ الْقَمَرُ») میں چاند کے شق ہونے کا معجزہ صراحت سے بیان ہوا ہے۔",
            summaryEn = "When the polytheists of Makkah demanded a clear celestial miracle from Prophet Muhammad (SAW), the full moon split into two distinct halves by Allah's command before their eyes, yet the obstinate disbelievers dismissed it as 'passing magic.'",
            summaryUr = "مشرکینِ مکہ کے مطالبے پر رسولِ اکرمؐ کے اشارے اور اذنِ الٰہی سے چاند دو ٹکڑے ہو گیا جسے مکہ والوں اور مسافروں نے اپنی آنکھوں سے دیکھا، مگر ہٹ دھرم کفار نے اسے جادو کہہ کر ٹال دیا۔",
            tafseerSummaryEn = "Both Shia and Sunni exegetes record mutawatir reports confirming that 54:1 refers to the historical miracle of the moon splitting during the Makkan period.",
            tafseerSummaryUr = "شیعہ و سنی تفاسیر میں متواتر احادیث موجود ہیں کہ آیت ۵۴:۱ مکہ مکرمہ میں ظاہر ہونے والے معجزہِ شق القمر کے بارے میں نازل ہوئی۔",
            triggers = setOf(
                "shaq ul qamar", "shaqqul qamar", "inshiqaq al qamar", "splitting of the moon", "moon split", "chand ka do tukray",
                "شق القمر", "انشق القمر", "انشقاق القمر", "چاند کا دو ٹکڑے ہونا", "معجزہ شق القمر"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(54, 1, true, "The Hour has come near, and the moon has split (Iqtarabatis-Sa'atu wanshaqqal-Qamar)", "قیامت قریب آ گئی اور چاند شق ہو گیا (دو ٹکڑے ہو گیا)"),
                QuranTopicVerseRef(54, 2, true, "And if they see a sign (miracle), they turn away and say: 'Passing magic'", "اور اگر وہ کوئی معجزہ دیکھتے ہیں تو منہ پھیر لیتے ہیں اور کہتے ہیں کہ یہ تو چلتا ہوا جادو ہے")
            ),
            relatedTopics = listOf("Isra wal-Mi'raj", "Ashab-e-Feel", "Ghazwa-e-Badr")
        ),
        QuranTopicProfile(
            id = "HIJRAT_LAYLAT_AL_MABIT",
            titleEn = "Hijrat (Migration to Madinah), Cave of Thawr & Laylat al-Mabit",
            titleUr = "ہجرتِ مدینہ، لیلۃ المبیت اور غارِ ثور",
            titleAr = "الهجرة النبوية وليلة المبيت والغار",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct & Tafseeri Quranic Mention — The plot at Dar al-Nadwah (8:30), the Cave during Hijrat (9:40), and Imam Ali's (AS) self-sacrifice on the Prophet's bed on Laylat al-Mabit (2:207) are celebrated across the Quran and classical Tafseer.",
            mentionClarityUr = "صریح و تفسیری قرآنی ذکر — دارالندوہ کی سازش (۸:۳۰)، سفرِ ہجرت میں غار کا ذکر (۹:۴۰) اور لیلۃ المبیت کی رات بسترِ رسولؐ پر حضرت علیؑ کی جان نثاری میں نازل ہونے والی آیت (۲:۲۰۷)۔",
            summaryEn = "When Quraysh plotted to assassinate Prophet Muhammad (SAW) in his home (8:30), Imam Ali (AS) fearlessly slept in the Prophet's bed wrapped in his green mantle on Laylat al-Mabit (2:207) while the Prophet (SAW) departed for the Cave of Thawr (9:40) and migrated to Madinah.",
            summaryUr = "جب قریش نے دارالندوہ میں رسولِ خداؐ کے قتل کی سازش کی (۸:۳۰) تو لیلۃ المبیت کی شب حضرت علیؑ اپنی جان ہتھیلی پر رکھ کر بسترِ نبویؐ پر سو گئے جس پر آیت ۲:۲۰۷ نازل ہوئی، اور رسولِ اکرمؐ غارِ ثور (۹:۴۰) سے ہوتے ہوئے مدینہ منورہ ہجرت فرما گئے۔",
            tafseerSummaryEn = "Exegetes including Al-Tha'labi, Fakhr al-Din al-Razi, and Allamah Tabataba'i in Al-Mizan record that Surah Al-Baqarah 2:207 ('And among people is he who sells his soul seeking the pleasure of Allah') was revealed in honor of Imam Ali (AS) on the night of Hijrat.",
            tafseerSummaryUr = "تفسیر المیزان، تفسیر کبیر اور ثعلبی کے مطابق آیت «وَمِنَ النَّاسِ مَن یَشْرِی نَفْسَہُ ابْتِغَاءَ مَرْضَاتِ اللَّہِ» (۲:۲۰۷) شبِ ہجرت (لیلۃ المبیت) حضرت علیؑ کی شان میں نازل ہوئی۔",
            triggers = setOf(
                "hijrat", "hijrah", "migration", "waqia hijrat", "lailatul mabit", "laylat al mabit", "shab e hijrat",
                "ghar e saur", "cave of thawr", "bistar e rasool",
                "ہجرت", "هجرت", "واقعہ ہجرت", "لیلۃ المبیت", "لیلة المبیت", "شب ہجرت", "غار ثور"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 207, false, "Laylat al-Mabit: 'And of the people is he who sells himself seeking the pleasure of Allah' — revealed for Imam Ali (AS) sleeping on the Prophet's bed", "آیتِ لیلۃ المبیت: اور لوگوں میں وہ بھی ہے جو اللہ کی خوشنودی کے لیے اپنی جان بیچ دیتا ہے (شبِ ہجرت حضرت علیؑ کی فداکاری)"),
                QuranTopicVerseRef(8, 30, true, "And remember when the disbelievers plotted against you to restrain you or kill you or evict you; they planned, and Allah also planned", "اور یاد کرو جب کفار آپؐ کے خلاف تدبیریں کر رہے تھے کہ آپؐ کو قید کر لیں یا شہید کر دیں یا وطن سے نکال دیں"),
                QuranTopicVerseRef(9, 40, true, "When the disbelievers drove him out and he was the second of two, when they were in the cave and he said: 'Do not grieve; indeed Allah is with us'", "جب کفار نے آپؐ کو مکہ سے نکلنے پر مجبور کیا اور دونوں غار میں تھے، جب آپؐ نے فرمایا: غم نہ کرو بے شک اللہ ہمارے ساتھ ہے")
            ),
            relatedTopics = listOf("Ghadir & Wilayah", "Ghazwa-e-Badr", "Isra wal-Mi'raj")
        ),
        QuranTopicProfile(
            id = "WAQIA_IFK",
            titleEn = "Incident of Al-Ifk (The Great Slander in Surah An-Noor)",
            titleUr = "واقعہِ افک (بہتان کی مذمت اور مومنین کا اخلاقی معیار)",
            titleAr = "حادثة الإفك في سورة النور",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Al-Ifk (الإفك) is explicitly named and addressed across ten verses of Surah An-Noor (24:11–20).",
            mentionClarityUr = "صریح قرآنی ذکر — سورہ نور کی آیات ۱۱ تا ۲۰ میں «افک» (جھوٹے بہتان) کا صراحت کے ساتھ ذکر اور اسلامی معاشرے کے لیے اخلاقی قوانین بیان ہوئے ہیں۔",
            summaryEn = "Surah An-Noor (24:11–20) strongly condemns spreading unverified rumors and slander (Al-Ifk) against chaste believers, instructing believers to think well of one another, demand four witnesses, and declare: 'Glory be to You, O Allah! This is a tremendous slander.'",
            summaryUr = "سورہ نور (۲۴:۱۱ تا ۲۰) میں بے بنیاد افواہوں اور پاکدامن افراد پر بہتان تراشی (افک) کی سخت مذمت کی گئی ہے اور حکم دیا گیا ہے کہ مومنین ایک دوسرے کے بارے میں حسنِ ظن رکھیں اور بلا تحقیق بات پھیلانے سے بچیں۔",
            tafseerSummaryEn = "In Tafseer Al-Mizan and Namoona, the verses of Ifk establish foundational Islamic social ethics protecting honor and forbidding backbiting and rumour-mongering.",
            tafseerSummaryUr = "تفسیر المیزان اور نمونہ کے مطابق آیاتِ افک اسلامی معاشرے میں عزت و آبرو کے تحفظ اور افواہ سازی کے سدِ باب کا عظیم منشور ہیں۔",
            triggers = setOf(
                "ifk", "waqia ifk", "waqia e ifk", "incident of ifk", "bohtan", "slander in quran",
                "افک", "افك", "واقعہ افک", "بہتان"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(24, 11, true, "Indeed, those who came with the falsehood (Al-Ifk) are a group among you; do not think it bad for you, rather it is good for you", "بے شک جو لوگ یہ بڑا بہتان (افک) گھڑ لائے ہیں وہ تم ہی میں سے ایک ٹولہ ہے"),
                QuranTopicVerseRef(24, 12, true, "Why, when you heard it, did not the believing men and believing women think good of themselves and say: 'This is an obvious falsehood'?", "جب تم نے یہ بات سنی تھی تو مومن مردوں اور عورتوں نے اپنے لوگوں کے متعلق نیک گمان کیوں نہ کیا اور کیوں نہ کہہ دیا کہ یہ کھلا ہوا بہتان ہے؟"),
                QuranTopicVerseRef(24, 15, true, "When you received it with your tongues and said with your mouths that of which you had no knowledge and thought it was trivial, while with Allah it was tremendous", "جب تم اسے اپنی زبانوں سے ایک دوسرے کو نقل کر رہے تھے اور منہ سے وہ بات کہہ رہے تھے جس کا تمہیں کوئی علم نہ تھا"),
                QuranTopicVerseRef(24, 16, true, "And why, when you heard it, did you not say: 'It is not for us to speak of this; Exalted are You, this is a great slander (Buhtanun Azeem)'?", "اور جب تم نے اسے سنا تو کیوں نہ کہہ دیا کہ ہمیں ایسی بات زبان پر لانا زیبا نہیں، سبحان اللہ! یہ تو بہت بڑا بہتان ہے")
            ),
            relatedTopics = listOf("Hazrat Yusuf (AS)", "Bibi Maryam (SA)", "Justice")
        ),
        QuranTopicProfile(
            id = "HADITH_KISA_TATHEER_MAWADDAT_DAHR",
            titleEn = "Ahlul Bayt (AS): Ayat al-Tat'heer, Mawaddat & Surah Al-Insan (Hal Ata)",
            titleUr = "فضائلِ اہلِ بیتؑ — آیتِ تطہیر، آیتِ مودت اور سورہ دہر (ہل اتیٰ)",
            titleAr = "آية التطهير وآية المودة وسورة الإنسان في أهل البيت",
            kind = TopicSectionKind.AHLUL_BAYT_THEMATIC,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention & Mutawatir Tafseer — 'Ahlul Bayt' (أهل البيت) is explicitly named in 33:33 (Ayat al-Tat'heer), near kin (Al-Qurba) in 42:23 (Ayat al-Mawaddat), and their 3-day fast charity in Surah Al-Insan (76:7–10).",
            mentionClarityUr = "صریح قرآنی ذکر و متواتر تفسیر — آیتِ تطہیر (۳۳:۳۳) میں لفظ «أَہْلَ الْبَیْتِ» صراحت سے آیا ہے، آیتِ مودت (۴۲:۲۳) میں قرابتدارانِ رسولؐ کی محبت، اور سورہ دہر (۷۶:۷ تا ۱۰) میں حسنین کریمینؑ کی نذر اور تین دن کے روزوں و ایثار کا واقعہ بیان ہوا ہے۔",
            summaryEn = "Under the Yemeni Cloak (Hadith al-Kisa), Allah revealed Ayat al-Tat'heer (33:33) proclaiming the complete infallibility and purity of Prophet Muhammad (SAW), Imam Ali (AS), Bibi Fatima (SA), Imam Hasan (AS), and Imam Hussain (AS). In 42:23, love for them is made the reward of Prophethood, and Surah Al-Insan (76:5–22) celebrates their feeding the needy, orphan, and captive while fasting for three days.",
            summaryUr = "حدیثِ کساء کے موقع پر پنجتن پاکؑ کی شان میں آیتِ تطہیر (۳۳:۳۳) نازل ہوئی، آیتِ مودت (۴۲:۲۳) میں اہلِ بیتؑ کی محبت کو اجرِ رسالت قرار دیا گیا، اور سورہ انسان/دہر (۷۶:۷ تا ۱۰) میں حضرت علیؑ، سیدہ فاطمہؑ اور حسنینؑ کے تین روزے رکھ کر مسکین، یتیم اور اسیر کو افطار دے دینے کا واقعہ نازل ہوا۔",
            tafseerSummaryEn = "Both Shia and Sunni collections (Sahih Muslim, Tirmidhi, Al-Kashshaf, Tafseer Al-Mizan) confirm the revelation of 33:33 for the Five of the Cloak and 76:7–10 for the household of Imam Ali (AS) and Bibi Fatima (SA).",
            tafseerSummaryUr = "شیعہ و سنی مصادرِ حدیث و تفسیر میں متواتر طور پر ثابت ہے کہ آیتِ تطہیر پنجتن پاکؑ اور سورہ دہر کی آیاتِ ایثار اہلِ بیتؑ کے حق میں نازل ہوئیں۔",
            triggers = setOf(
                "tatheer", "ayat e tatheer", "ayat tatheer", "mawaddat", "ayat e mawaddat", "hadith e kisa", "hadith al kisa",
                "hal ata", "surah dahr", "surah insan", "ahlul bayt", "ahlulbayt", "ahlebait",
                "تطہیر", "آیت تطہیر", "مودت", "آیت مودت", "حدیث کساء", "ہل اتی", "سورہ دہر", "سورہ انسان", "اہل بیت"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(33, 33, true, "Ayat al-Tat'heer: 'Allah only intends to keep all impurity away from you, O People of the House (Ahlul Bayt), and to purify you with a thorough purification'", "آیتِ تطہیر: اللہ کا بس یہی ارادہ ہے کہ اے اہلِ بیتؑ! تم سے ہر قسم کی ناپاکی کو دور رکھے اور تمہیں کامل طہارت عطا فرمائے"),
                QuranTopicVerseRef(42, 23, true, "Ayat al-Mawaddat: 'Say: I do not ask of you any reward for it except love for my near kin (Al-Qurba)'", "آیتِ مودت: فرما دیجیے کہ میں اس تبلیغِ رسالت پر تم سے کوئی اجر نہیں مانگتا سوائے میرے قرابتداروں (اہلِ بیتؑ) کی محبت کے"),
                QuranTopicVerseRef(76, 7, true, "Surah Al-Insan (Hal Ata): 'They fulfill their vows and fear a Day whose evil will be widespread'", "وہ اپنی نذر پوری کرتے ہیں اور اس دن سے ڈرتے ہیں جس کی سختی پھیلی ہوئی ہو گی"),
                QuranTopicVerseRef(76, 8, true, "'And they give food, in spite of love for it (or out of love for Him), to the needy, the orphan, and the captive'", "اور وہ اللہ کی محبت میں مسکین، یتیم اور قیدی کو کھانا کھلاتے ہیں"),
                QuranTopicVerseRef(76, 9, true, "'We feed you only for the Countenance of Allah; we wish from you neither reward nor gratitude'", "ہم تمہیں صرف للہ اور رضائے الٰہی کے لیے کھلاتے ہیں، نہ تم سے بدلہ چاہتے ہیں اور نہ شکریہ")
            ),
            relatedTopics = listOf("Ghadir & Wilayah", "Karbala", "Bibi Fatima (SA)")
        ),
        QuranTopicProfile(
            id = "MUSA_AND_KHIDR",
            titleEn = "Prophet Musa (AS) & Hazrat Khidr (AS) at Majma' al-Bahrain",
            titleUr = "حضرت موسیٰؑ اور حضرت خضرؑ کا علمی سفر (مجمع البحرین)",
            titleAr = "قصة موسى والخضر في سورة الكهف",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Narrative — Narrated across 23 verses of Surah Al-Kahf (18:60–82), describing Allah's righteous servant endowed with divine knowledge ('Ilm-e-Ladunni) identified in universal Hadith & Tafseer as Hazrat Khidr (AS).",
            mentionClarityUr = "صریح قرآنی قصہ — سورہ کہف کی آیات ۶۰ تا ۸۲ میں حضرت موسیٰؑ اور علمِ لدنی رکھنے والے عبدِ صالح (حضرت خضرؑ) کا تفصیلی واقعہ بیان ہوا ہے۔",
            summaryEn = "Prophet Musa (AS) traveled with his young attendant (Yusha' ibn Nun) to the junction of the two seas (Majma' al-Bahrain), where the fish miraculously made its way into the sea. There he met Hazrat Khidr (AS) and accompanied him through three profound events—scuttling the poor fishermen's boat, the youth, and rebuilding the wall protecting two orphans' buried treasure—revealing the hidden wisdom of divine decree.",
            summaryUr = "حضرت موسیٰؑ اپنے خادم (یوشع بن نون) کے ہمراہ مجمع البحرین پہنچے جہاں حضرت خضرؑ سے ملاقات ہوئی۔ کشتی میں شگاف ڈالنے، لڑکے کے واقعے اور یتیم بچوں کے خزانے والی گرتی دیوار کو بلامعاوضہ تعمیر کرنے کے تین واقعات کے ذریعے باطنی حکمتِ الٰہی اور علمِ لدنی کے اسرار واضح ہوئے۔",
            tafseerSummaryEn = "Surah Al-Kahf (18:60–82) teaches humility in seeking knowledge and reveals that apparent hardships often conceal divine mercy and protection.",
            tafseerSummaryUr = "یہ قرآنی واقعہ طلبِ علم کے آداب، صبر اور اس حقیقت کو آشکار کرتا ہے کہ بظاہر ناگوار نظر آنے والے امور کے پیچھے اللہ کی گہری حکمت اور رحمت پوشیدہ ہوتی ہے۔",
            triggers = setOf(
                "khidr", "khizr", "khizar", "hazrat khizr", "musa aur khizr", "musa and khidr",
                "majma ul bahrain", "ilm e ladunni",
                "خضر", "حضرت خضر", "موسی اور خضر", "مجمع البحرین", "علم لدنی"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(18, 60, true, "When Musa said to his boy-servant: 'I will not cease until I reach the junction of the two seas (Majma' al-Bahrain)'", "جب موسیٰؑ نے اپنے جوان ساتھی سے کہا کہ میں اس وقت تک نہیں رکوں گا جب تک دو دریاؤں کے سنگم (مجمع البحرین) تک نہ پہنچ جاؤں"),
                QuranTopicVerseRef(18, 65, true, "And they found a servant from among Our servants (Khidr AS) to whom We had given mercy from Us and had taught him from Us a special knowledge", "پس انہوں نے ہمارے بندوں میں سے ایک بندہِ خاص (حضرت خضرؑ) کو پایا جنہیں ہم نے اپنی رحمت اور علمِ لدنی عطا فرمایا تھا"),
                QuranTopicVerseRef(18, 66, true, "Musa said to him: 'May I follow you on condition that you teach me of what you have been taught of sound guidance?'", "موسیٰؑ نے ان سے کہا: کیا میں آپ کے ساتھ رہوں تاکہ آپ مجھے اس علمِ رشد میں سے سکھائیں جو آپ کو سکھایا گیا ہے؟"),
                QuranTopicVerseRef(18, 71, true, "So they set out, until when they boarded the ship, he damaged it", "پس دونوں چلے یہاں تک کہ جب کشتی میں سوار ہوئے تو انہوں نے اس میں شگاف ڈال دیا"),
                QuranTopicVerseRef(18, 77, true, "They found in the town a wall about to collapse, so he restored it", "انہوں نے اس بستی میں ایک دیوار پائی جو گرنے والی تھی تو حضرت خضرؑ نے اسے سیدھا کر کے کھڑا کر دیا"),
                QuranTopicVerseRef(18, 79, true, "Khidr (AS) explains: 'As for the ship, it belonged to poor people working at sea, and I intended to flaw it because behind them was a king seizing every sound ship by force'", "حضرت خضرؑ نے حکمت بتائی: وہ کشتی غریب مساکین کی تھی اور آگے ایک ظالم بادشاہ تھا جو ہر سالم کشتی غصب کر لیتا تھا"),
                QuranTopicVerseRef(18, 82, true, "'And as for the wall, it belonged to two orphan boys in the city, and beneath it was a treasure for them, and their father had been righteous'", "اور وہ دیوار شہر کے دو یتیم بچوں کی تھی، اس کے نیچے ان کا خزانہ تھا اور ان کا باپ ایک نیک انسان تھا")
            ),
            relatedTopics = listOf("Hazrat Musa (AS)", "Ashab-e-Kahf", "Zulqarnain")
        ),
        QuranTopicProfile(
            id = "SAMIRI_GOLDEN_CALF",
            titleEn = "Samiri & The Golden Calf (Goosala-e-Samiri)",
            titleUr = "سامری اور سونے کے بچھڑے کا واقعہ",
            titleAr = "السامري وعجل بني إسرائيل",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Al-Samiri (السامري) is explicitly named 3 times in Surah Taha (20:85, 20:87, 20:95), and the Calf (Al-'Ijl) is narrated in Surahs Al-Baqarah, Al-A'raf, and Taha.",
            mentionClarityUr = "صریح قرآنی ذکر — «سامری» کا نام سورہ طٰہٰ (۲۰:۸۵، ۸۷، ۹۵) میں ۳ مرتبہ صراحت سے آیا ہے اور بچھڑے کی پرستش کا واقعہ سورہ بقرہ، اعراف اور طٰہٰ میں بیان ہوا ہے۔",
            summaryEn = "While Prophet Musa (AS) was at Mount Tur for forty nights receiving the Torah, Samiri fashioned a calf out of gold ornaments that produced a lowing sound, leading many among Bani Israel into trial despite Prophet Harun's (AS) warnings. Upon returning, Musa (AS) banished Samiri and burned and scattered the idol into the sea.",
            summaryUr = "جب حضرت موسیٰؑ چالیس راتوں کے لیے کوہِ طور پر تشریف لے گئے تو سامری نے زیورات سے ایک بچھڑا بنایا جس سے آواز نکلتی تھی۔ حضرت ہارونؑ کی نصیحت کے باوجود قوم آزمائش میں پڑ گئی۔ واپسی پر حضرت موسیٰؑ نے سامری کو سزا دی اور بچھڑے کو جلا کر سمندر میں بکھیر دیا۔",
            tafseerSummaryEn = "Surah Taha (20:85–97) exposes how false charismatic leaders exploit spiritual weakness during the absence of divine guides.",
            tafseerSummaryUr = "سورہ طٰہٰ (۲۰:۸۵ تا ۹۷) واضح کرتی ہے کہ رہبرِ الٰہی کی غیبت میں سامری صفت افراد کس طرح قوموں کو گمراہ کرنے کی کوشش کرتے ہیں۔",
            triggers = setOf(
                "samiri", "samri", "saamri", "golden calf", "calf of samiri", "bachra", "goosala",
                "سامری", "سامري", "بچھڑا", "سونے کا بچھڑا", "گوسالہ سامری", "عجل"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(20, 85, true, "Allah said: 'Indeed, We have tried your people after you departed, and the Samiri has led them astray'", "اللہ نے فرمایا: ہم نے آپ کے بعد آپ کی قوم کو آزمائش میں ڈالا اور سامری نے انہیں گمراہ کر دیا"),
                QuranTopicVerseRef(20, 88, true, "Then he brought out for them a calf — a lifeless body that had a lowing sound", "پس اس نے ان کے لیے ایک بچھڑے کا قالب نکالا جس سے بیل کی سی آواز نکلتی تھی"),
                QuranTopicVerseRef(20, 90, true, "And Harun (AS) had certainly told them before: 'O my people, you are only being tested by it, and indeed your Lord is the Most Merciful'", "اور حضرت ہارونؑ نے پہلے ہی ان سے کہہ دیا تھا کہ اے میری قوم! تم اس کے ذریعے صرف آزمائے گئے ہو اور تمہارا رب تو رحمٰن ہے"),
                QuranTopicVerseRef(20, 95, true, "Musa said: 'And what is your case, O Samiri?'", "حضرت موسیٰؑ نے پوچھا: اے سامری! تیرا کیا معاملہ ہے؟"),
                QuranTopicVerseRef(20, 97, true, "Musa sentences Samiri to isolation and declares that his idol will be burned and scattered completely into the sea", "سامری کو لا مساس کی سزا اور اس کے بنائے ہوئے معبود کو جلا کر سمندر میں اڑا دینے کا اعلان"),
                QuranTopicVerseRef(7, 148, true, "And the people of Musa made, after his departure, from their ornaments a calf — an image having a lowing sound", "اور قومِ موسیٰ نے ان کے جانے کے بعد اپنے زیورات سے ایک بچھڑے کا دھڑ بنا لیا")
            ),
            relatedTopics = listOf("Hazrat Musa (AS)", "Firaun", "Qaroon")
        ),
        QuranTopicProfile(
            id = "BANI_ISRAEL_BAQARAH_COW",
            titleEn = "The Cow of Bani Israel (Waqia-e-Baqarah)",
            titleUr = "بنی اسرائیل کی گائے کا واقعہ (سورہ بقرہ)",
            titleAr = "قصة بقرة بني إسرائيل",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — The longest Surah of the Quran, Surah Al-Baqarah (The Cow), takes its name from this event narrated in 2:67–73.",
            mentionClarityUr = "صریح قرآنی ذکر — قرآنِ مجید کی سب سے طویل سورہ «البقرہ» کا نام اسی واقعے پر ہے جو آیات ۶۷ تا ۷۳ میں تفصیل سے بیان ہوا ہے۔",
            summaryEn = "To expose an unsolved murder among Bani Israel, Allah commanded them through Prophet Musa (AS) to sacrifice a cow. Instead of obeying promptly, they asked obstinate questions about its age, color, and work until it became exceedingly rare and costly. When they finally sacrificed it and struck the slain man with a piece of it, Allah brought him back to life to name his killer.",
            summaryUr = "بنی اسرائیل میں ایک قتل کے معمہ کو حل کرنے کے لیے اللہ نے انہیں ایک گائے ذبح کرنے کا حکم دیا۔ انہوں نے فوری اطاعت کے بجائے اس کی عمر، رنگ اور کام کے بارے میں پے در پے سوالات کر کے اپنے اوپر معاملہ سخت کر لیا۔ بالآخر گائے کا ایک ٹکڑا مقتول کے جسم کو مارا گیا جس سے وہ زندہ ہو گیا اور قاتل کا راز فاش ہو گیا۔",
            tafseerSummaryEn = "Surah Al-Baqarah (2:67–73) serves both as a proof of Allah's power over resurrection and a warning against pedantic obstinacy in obeying divine commands.",
            tafseerSummaryUr = "یہ واقعہ مردوں کو زندہ کرنے پر قدرتِ الٰہی کی دلیل بھی ہے اور احکامِ الٰہی میں بے جا حیلہ جوئی سے بچنے کا درس بھی۔",
            triggers = setOf(
                "baqarah cow", "cow of bani israel", "story of the cow", "gaye ka waqia", "baqarah waqia", "bani israel cow",
                "گائے کا واقعہ", "بقرہ کا واقعہ", "بنی اسرائیل کی گائے", "بقرة بنی اسرائیل"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 67, true, "And remember when Musa said to his people: 'Indeed, Allah commands you to slaughter a cow'", "اور یاد کرو جب موسیٰؑ نے اپنی قوم سے فرمایا کہ بے شک اللہ تمہیں ایک گائے ذبح کرنے کا حکم دیتا ہے"),
                QuranTopicVerseRef(2, 68, true, "He said: 'He says it is a cow neither old nor virgin, but median between that, so do what you are commanded'", "فرمایا کہ وہ ایسی گائے ہو جو نہ بوڑھی ہو اور نہ بچھیا بلکہ درمیانی عمر کی ہو، پس جو حکم دیا جاتا ہے اس پر عمل کرو"),
                QuranTopicVerseRef(2, 69, true, "'It is a yellow cow, bright in its color, pleasing to the observers'", "وہ زرد رنگ کی گائے ہے جس کا رنگ خوب چمکتا ہوا ہو اور دیکھنے والوں کو بھلی لگے"),
                QuranTopicVerseRef(2, 71, true, "'It is a cow neither trained to plow the earth nor to irrigate the field, sound with no blemish upon her'", "وہ ایسی گائے ہے جس سے نہ زمین جوتی گئی ہو اور نہ کھیتی کو پانی دیا گیا ہو، بے عیب ہو اور اس میں کوئی داغ نہ ہو"),
                QuranTopicVerseRef(2, 73, true, "So We said: 'Strike the slain man with part of it.' Thus does Allah bring the dead to life and show you His signs", "پھر ہم نے فرمایا کہ اس گائے کا ایک ٹکڑا مقتول کو مارو؛ اس طرح اللہ مردوں کو زندہ کرتا ہے اور تمہیں اپنی نشانیاں دکھاتا ہے")
            ),
            relatedTopics = listOf("Hazrat Musa (AS)", "Samiri", "Firaun")
        ),
        QuranTopicProfile(
            id = "TALUT_JALUT_DAWOOD",
            titleEn = "Talut (Saul), Jalut (Goliath) & Prophet Dawood (AS)",
            titleUr = "طالوت و جالوت کا معرکہ اور حضرت داؤدؑ",
            titleAr = "طالوت وجالوت والنبي داود عليه السلام",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Talut (طالوت), Jalut (جالوت), and Prophet Dawood (AS) (داود) are explicitly named in Surah Al-Baqarah (2:246–251), with Dawood (AS) named 16 times across the Quran.",
            mentionClarityUr = "صریح قرآنی ذکر — «طالوت»، «جالوت» اور «حضرت داؤدؑ» کا صریح ذکر سورہ بقرہ (۲:۲۴۶ تا ۲۵۱) میں موجود ہے اور حضرت داؤدؑ کا نام قرآن میں ۱۶ مرتبہ آیا ہے۔",
            summaryEn = "Allah appointed Talut as king over Bani Israel, endowed with knowledge and strength, confirmed by the return of the Ark of the Covenant (Tabut). After testing his army at a river, a small band of steadfast believers faced the tyrant Jalut, calling upon Allah for patience and firmness. Young Prophet Dawood (AS) slew Jalut, and Allah granted him kingship, wisdom, the Zabur (Psalms), and made iron soft in his hands.",
            summaryUr = "اللہ نے طالوت کو علم اور جسمانی قوت کی بنا پر بادشاہ مقرر کیا جس کی نشانی تابوتِ سکینہ کی واپسی تھی۔ نہر پر آزمائش کے بعد مومنین کی مختصر جماعت نے جالوت کے لشکر کا مقابلہ کیا۔ حضرت داؤدؑ نے جالوت کو قتل کیا اور اللہ نے آپؑ کو سلطنت، حکمت، زبور اور لوہے کو موم کرنے کا معجزہ عطا فرمایا۔",
            tafseerSummaryEn = "Surah Al-Baqarah (2:249) establishes the golden Quranic rule: 'How often a small company has overcome a large company by permission of Allah; and Allah is with the patient.'",
            tafseerSummaryUr = "سورہ بقرہ کی آیت ۲۴۹ («کَم مِّن فِئَةٍ قَلِیلَةٍ غَلَبَتْ فِئَةً کَثِیرَةً بِإِذْنِ اللَّہِ») تاریخِ اسلام کا سنہری اصول ہے۔",
            triggers = setOf(
                "talut", "jalut", "taloot", "jaloot", "dawood", "dawud", "david", "saul", "goliath", "tabut e sakina",
                "طالوت", "جالوت", "داؤد", "داود", "حضرت داؤد", "تابوت سکینہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 247, true, "Their prophet said to them: 'Indeed, Allah has sent to you Talut as a king... and increased him abundantly in knowledge and stature'", "ان کے نبی نے فرمایا کہ اللہ نے طالوت کو تمہارا بادشاہ مقرر کیا ہے اور اسے علم اور جسم میں وسعت عطا فرمائی ہے"),
                QuranTopicVerseRef(2, 248, true, "'Indeed, a sign of his kingship is that the Ark (Tabut) will come to you in which is tranquility from your Lord'", "اس کی بادشاہت کی نشانی یہ ہے کہ تمہارے پاس وہ تابوت آئے گا جس میں تمہارے رب کی طرف سے سکینت ہے"),
                QuranTopicVerseRef(2, 249, true, "Testing at the river & the believers' declaration: 'How many a small company has overcome a large company by permission of Allah!'", "نہر کے پانی سے لشکر کی آزمائش اور مومنین کا اعلان: کتنی ہی چھوٹی جماعتیں اللہ کے اذن سے بڑی جماعتوں پر غالب آ گئیں"),
                QuranTopicVerseRef(2, 250, true, "And when they went forth to Jalut and his soldiers, they said: 'Our Lord, pour upon us patience and plant firmly our feet and give us victory'", "جب وہ جالوت اور اس کے لشکر کے مقابلے میں نکلے تو دعا کی: اے ہمارے رب! ہم پر صبر نازل فرما اور ہمارے قدم جما دے"),
                QuranTopicVerseRef(2, 251, true, "So they defeated them by permission of Allah, and Dawood killed Jalut, and Allah gave him kingship and prophethood", "پس انہوں نے اللہ کے اذن سے انہیں شکست دی اور حضرت داؤدؑ نے جالوت کو قتل کیا اور اللہ نے انہیں ملک و حکمت عطا فرمائی"),
                QuranTopicVerseRef(34, 10, true, "And We certainly gave Dawood from Us bounty: 'O mountains, repeat praises with him, and the birds as well,' and We made iron pliable for him", "اور ہم نے داؤدؑ کو اپنا فضل عطا فرمایا: اے پہاڑو اور پرندو! ان کے ساتھ تسبیح پڑھو، اور ہم نے ان کے لیے لوہے کو نرم کر دیا"),
                QuranTopicVerseRef(38, 26, true, "'O Dawood, indeed We have made you a successor upon the earth, so judge between the people in truth'", "اے داؤدؑ! ہم نے آپ کو زمین میں خلیفہ بنایا ہے، پس لوگوں کے درمیان حق کے ساتھ فیصلہ کیجیے")
            ),
            relatedTopics = listOf("Hazrat Sulaiman (AS)", "Ghazwa-e-Badr", "Hazrat Musa (AS)")
        ),
        QuranTopicProfile(
            id = "HAZRAT_YUNUS_WHALE",
            titleEn = "Prophet Yunus (AS) / Dhul-Nun & The Whale (Ayat-e-Karima)",
            titleUr = "حضرت یونسؑ (ذوالنون)، مچھلی کا واقعہ اور آیتِ کریمہ",
            titleAr = "النبي يونس (ذو النون) والحوت وآية الكريمة",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Yunus (AS) (يونس / ذو النون / صاحب الحوت) is explicitly named in 4 Surahs (including Surah Yunus, Surah 10) and his story is narrated in Surahs Al-Anbiya (21:87–88), As-Saffat (37:139–148), and Al-Qalam (68:48–50).",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت یونسؑ کا ذکر سورہ یونس، سورہ انبیاء (آیتِ کریمہ ۲۱:۸۷)، سورہ صافات (۳۷:۱۳۹ تا ۱۴۸) اور سورہ قلم میں صراحت کے ساتھ آیا ہے۔",
            summaryEn = "Known as Dhul-Nun (Companion of the Whale), Prophet Yunus (AS) boarded a laden ship after leaving his people, was cast into the sea after drawing lots, and was swallowed by a great fish. In the three layers of darkness, he glorified Allah with the immortal supplication (Ayat-e-Karima: 'La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin'), and Allah saved him and guided his people of over 100,000 souls to faith.",
            summaryUr = "حضرت یونسؑ (ذوالنون) کشتی میں قرعہ نکلنے پر سمندر میں ڈالے گئے اور مچھلی نے آپؑ کو نگل لیا۔ تاریکیوں میں آپؑ نے تسبیح و مناجات (آیتِ کریمہ: لَا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ) پڑھی جس کی برکت سے اللہ نے آپؑ کو نجات دی اور آپؑ کی ایک لاکھ سے زائد قوم ایمان لے آئی۔",
            tafseerSummaryEn = "Surah Al-Anbiya (21:87–88) promises that just as Allah rescued Yunus (AS) from distress through this sincere Tasbih, 'thus do We save the believers.'",
            tafseerSummaryUr = "آیت ۲۱:۸۸ («وَکَذَٰلِکَ نُنجِی الْمُؤْمِنِینَ») ہر دور کے مومنین کے لیے بشارت ہے کہ اس تسبیح سے اللہ ہر غم و مشکل سے نجات عطا فرماتا ہے۔",
            triggers = setOf(
                "yunus", "younus", "jonah", "dhul nun", "zunnoon", "sahib al hoot", "whale", "machli", "ayat e karima", "la ilaha illa anta subhanaka",
                "یونس", "حضرت یونس", "ذوالنون", "مچھلی", "مچھلی کا واقعہ", "آیت کریمہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(21, 87, true, "Ayat-e-Karima: And Dhul-Nun, when he called out in the depths of darkness: 'There is no deity except You; exalted are You! Indeed, I have been of the wrongdoers'", "آیتِ کریمہ: اور ذوالنون (یونسؑ) نے تاریکیوں میں پکارا: تیرے سوا کوئی معبود نہیں، تو پاک ہے، بے شک میں ہی قصورواروں میں سے تھا"),
                QuranTopicVerseRef(21, 88, true, "So We responded to him and saved him from the distress; and thus do We save the believers", "پس ہم نے ان کی دعا قبول فرمائی اور انہیں غم سے نجات دی، اور ہم اسی طرح مومنین کو نجات دیتے ہیں"),
                QuranTopicVerseRef(37, 139, true, "And indeed, Yunus was among the messengers", "اور بے شک یونسؑ رسولوں میں سے تھے"),
                QuranTopicVerseRef(37, 142, true, "Then the whale swallowed him while he was blameworthy", "پھر مچھلی نے انہیں نگل لیا"),
                QuranTopicVerseRef(37, 143, true, "And had he not been of those who exalt Allah (Musabbiheen), he would have remained inside its belly until the Day they are resurrected", "پس اگر وہ تسبیح کرنے والوں میں سے نہ ہوتے تو قیامت کے دن تک مچھلی کے شکم میں رہتے"),
                QuranTopicVerseRef(10, 98, true, "Why was there not a single city that believed so its faith benefited it, except the people of Yunus? When they believed, We removed from them the torment", "قومِ یونسؑ کے سوا کوئی بستی ایسی کیوں نہ ہوئی جو ایمان لاتی تو اس کا ایمان اسے نفع دیتا؟ جب وہ ایمان لائے تو ہم نے ان سے عذاب ٹال دیا")
            ),
            relatedTopics = listOf("Hazrat Ayyub (AS)", "Hazrat Nuh (AS)", "Patience")
        ),
        QuranTopicProfile(
            id = "HAZRAT_ADAM_IBLIS",
            titleEn = "Creation of Prophet Adam (AS) & Refusal of Iblis",
            titleUr = "تخلیقِ حضرت آدمؑ، خلافتِ الٰہیہ اور ابلیس کا انکارِ سجدہ",
            titleAr = "خلق آدم عليه السلام وإباء إبليس",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Adam (AS) (آدم) is named 25 times and Iblis (إبليس) 11 times across Surahs Al-Baqarah, Al-A'raf, Al-Hijr, Al-Isra, Al-Kahf, Taha, and Sad.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت آدمؑ کا نام ۲۵ مرتبہ اور ابلیس کا نام ۱۱ مرتبہ سورہ بقرہ، اعراف، حجر، کہف، طٰہٰ اور صٓ میں صراحت سے آیا ہے۔",
            summaryEn = "Allah appointed Prophet Adam (AS) as His vicegerent (Khalifah) on earth, taught him the names of all things, and commanded the angels to prostrate in honor. All prostrated except Iblis, who refused out of arrogance ('I am better than him; You created me from fire and him from clay'). Later, Adam (AS) received sacred words from his Lord (2:37) and his repentance was accepted.",
            summaryUr = "اللہ تعالیٰ نے حضرت آدمؑ کو زمین پر خلیفہ قرار دیا، انہیں تمام اسماء کا علم سکھایا اور فرشتوں کو سجدہِ تعظیمی کا حکم دیا۔ ابلیس کے سوا سب نے سجدہ کیا، جبکہ ابلیس نے تکبر کیا۔ بعد ازاں حضرت آدمؑ نے اپنے رب سے کلمات سیکھے (۲:۳۷) جن کے وسیلے سے اللہ نے ان کی توبہ قبول فرمائی۔",
            tafseerSummaryEn = "In Shia & Sunni Tafseer (Al-Mizan, Al-Durr al-Manthur), the 'Words' (Kalimat) Adam (AS) received from his Lord in 2:37 included invoking Allah through the luminous names of the Five Ahlul Bayt (Panjatan Pak AS).",
            tafseerSummaryUr = "تفسیر المیزان اور الدر المنثور میں منقول ہے کہ سورہ بقرہ آیت ۳۷ کے وہ «کلمات» جن کے ذریعے حضرت آدمؑ کی توبہ قبول ہوئی، اسمائے پنجتن پاکؑ کا توسل تھا۔",
            triggers = setOf(
                "adam", "hazrat adam", "iblis", "iblees", "shaitan", "satan", "takhleeq e adam", "creation of adam",
                "آدم", "حضرت آدم", "ابلیس", "شیطان", "تخلیق آدم", "سجدہ ملائکہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 30, true, "When your Lord said to the angels: 'Indeed, I will make upon the earth a successive authority (Khalifah)'", "اور جب آپ کے رب نے فرشتوں سے فرمایا کہ میں زمین میں ایک خلیفہ بنانے والا ہوں"),
                QuranTopicVerseRef(2, 31, true, "And He taught Adam the names — all of them — then showed them to the angels", "اور اللہ نے آدمؑ کو تمام ناموں کا علم سکھایا"),
                QuranTopicVerseRef(2, 34, true, "And when We said to the angels: 'Prostrate to Adam'; so they prostrated, except for Iblis. He refused and was arrogant", "اور جب ہم نے فرشتوں سے فرمایا کہ آدمؑ کو سجدہ کرو تو ابلیس کے سوا سب نے سجدہ کیا، اس نے انکار اور تکبر کیا"),
                QuranTopicVerseRef(2, 37, true, "Then Adam received from his Lord Words (Kalimat), and He accepted his repentance", "پھر آدمؑ نے اپنے رب سے چند کلمات حاصل کیے تو اللہ نے ان کی توبہ قبول فرما لی"),
                QuranTopicVerseRef(7, 12, true, "Allah said: 'What prevented you from prostrating when I commanded you?' Iblis said: 'I am better than him; You created me from fire and created him from clay'", "ابلیس نے تکبر سے کہا: میں اس سے بہتر ہوں، تو نے مجھے آگ سے پیدا کیا اور اسے مٹی سے")
            ),
            relatedTopics = listOf("Habil & Qabil", "Hazrat Ibrahim (AS)", "Ahlul Bayt")
        ),
        QuranTopicProfile(
            id = "HABIL_AND_QABIL",
            titleEn = "Habil & Qabil (The Two Sons of Adam AS)",
            titleUr = "ہابیل اور قابیل (فرزندانِ آدمؑ اور روئے زمین کا پہلا قتل)",
            titleAr = "قصة ابني آدم (هابيل وقابيل)",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Narrative — Narrated as 'the two sons of Adam' (Ibnay Adam) in Surah Al-Ma'idah (5:27–32), universally identified in Tafseer as Habil (Abel) and Qabil (Cain).",
            mentionClarityUr = "صریح قرآنی قصہ — سورہ مائدہ (۵:۲۷ تا ۳۲) میں «ابْنَیْ آدَمَ» (آدمؑ کے دو بیٹوں ہابیل اور قابیل) کا واقعہ تفصیل سے بیان ہوا ہے۔",
            summaryEn = "When the two sons of Prophet Adam (AS) offered sacrifices to Allah, the offering of the pious Habil was accepted while Qabil's was not, because 'Allah accepts only from the God-fearing (Muttaqeen).' Driven by envy, Qabil murdered his righteous brother, then learned how to bury him after watching a crow sent by Allah scratch the earth, becoming overwhelmed with remorse.",
            summaryUr = "حضرت آدمؑ کے دو بیٹوں (ہابیل اور قابیل) نے قربانی پیش کی تو متقی بھائی ہابیل کی قربانی قبول ہوئی۔ حسد کی آگ میں قابیل نے اپنے بے گناہ بھائی کو قتل کر دیا، پھر اللہ کی طرف سے بھیجے گئے کوے کو زمین کھودتے دیکھ کر لاش دفنانے کا طریقہ سیکھا اور نادم ہوا۔",
            tafseerSummaryEn = "Surah Al-Ma'idah (5:32) concludes this narrative with the universal sanctity of human life: 'Whoever kills a soul unless for a soul or corruption in the land, it is as if he had slain mankind entirely; and whoever saves one, it is as if he saved mankind entirely.'",
            tafseerSummaryUr = "اس واقعے کے اختتام پر آیت ۵:۳۲ میں انسانی جان کی حرمت کا عالمگیر قانون بیان ہوا کہ ایک بے گناہ انسان کا قتل پوری انسانیت کے قتل کے مترادف ہے اور ایک جان بچانا پوری انسانیت کو بچانا ہے۔",
            triggers = setOf(
                "habil", "qabil", "habeel", "qabeel", "kabeel", "abel", "cain", "sons of adam", "ibnay adam",
                "ہابیل", "قابیل", "هابيل", "قابيل", "فرزندان آدم", "ہابیل اور قابیل"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(5, 27, true, "And recite to them the story of the two sons of Adam in truth, when they offered a sacrifice and it was accepted from one of them: 'Indeed, Allah only accepts from the righteous (Muttaqeen)'", "اور انہیں آدمؑ کے دو بیٹوں کا سچا واقعہ پڑھ کر سنائیے جب دونوں نے قربانی پیش کی؛ بے شک اللہ صرف متقین ہی سے قبول فرماتا ہے"),
                QuranTopicVerseRef(5, 28, true, "Habil declares: 'If you should raise your hand against me to kill me, I shall not raise my hand against you to kill you; indeed, I fear Allah, Lord of the worlds'", "ہابیل کا جواب: اگر تم مجھے قتل کرنے کے لیے ہاتھ بڑھاؤ گے تو میں تمہیں قتل کرنے کے لیے ہاتھ نہیں بڑھاؤں گا، میں رب العالمین سے ڈرتا ہوں"),
                QuranTopicVerseRef(5, 30, true, "And his soul permitted to him the murder of his brother, so he killed him and became among the losers", "پس اس کے نفس نے اسے اپنے بھائی کے قتل پر آمادہ کر لیا، چنانچہ اس نے اسے قتل کر دیا اور خسارہ پانے والوں میں ہو گیا"),
                QuranTopicVerseRef(5, 31, true, "Then Allah sent a crow searching in the ground to show him how to hide the disgrace of his brother", "پھر اللہ نے ایک کوا بھیجا جو زمین کھود رہا تھا تاکہ اسے دکھائے کہ اپنے بھائی کی لاش کیسے چھپائے"),
                QuranTopicVerseRef(5, 32, true, "Whoever kills a soul unless for a soul or for corruption in the land — it is as if he had slain mankind entirely; and whoever saves one — it is as if he had saved mankind entirely", "جس نے کسی نفس کو بغیر قصاص یا زمین میں فساد کے قتل کیا تو گویا اس نے تمام انسانوں کو قتل کر دیا، اور جس نے ایک جان کو بچایا تو گویا تمام انسانوں کو زندگی بخش دی")
            ),
            relatedTopics = listOf("Hazrat Adam (AS)", "Justice", "Karbala")
        ),
        QuranTopicProfile(
            id = "HAZRAT_LUT_QAWM",
            titleEn = "Prophet Lut (AS) & The Destruction of His People",
            titleUr = "حضرت لوطؑ اور قومِ لوط کا عبرت ناک انجام",
            titleAr = "النبي لوط عليه السلام وقومه",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Lut (AS) (لوط) is explicitly named 27 times across 14 Surahs of the Holy Quran.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت لوطؑ کا نام قرآنِ مجید کی ۱۴ سورتوں میں ۲۷ مرتبہ صراحت کے ساتھ آیا ہے۔",
            summaryEn = "Nephew and contemporary of Prophet Ibrahim (AS), Prophet Lut (AS) warned the people of Sodom against unprecedented immorality and corruption. When angelic messengers arrived as guests, Allah commanded Lut (AS) and the believers to depart before dawn, then overturned the corrupt cities and rained down stones of baked clay (Sijjeel).",
            summaryUr = "حضرت ابراہیمؑ کے بھتیجے حضرت لوطؑ نے اپنی قوم کو بے حیائی اور بدکاری سے باز رہنے کی تبلیغ کی۔ جب فرشتے مہمان بن کر آئے تو حکمِ الٰہی سے حضرت لوطؑ اور مومنین رات کے پچھلے پہر بستی سے نکل گئے اور صبح ہوتے ہی ان کی بستیوں کو الٹ دیا گیا اور پکی ہوئی مٹی کے پتھروں کی بارش ہوئی۔",
            tafseerSummaryEn = "Surahs Al-A'raf (7:80–84), Hud (11:77–83), Al-Hijr (15:57–77), and At-Tahrim (66:10) emphasize moral purity and warn that even family ties cannot save an unrepentant wrongdoer (such as the wife of Lut).",
            tafseerSummaryUr = "سورہ ہود، حجر اور تحریم (۶۶:۱۰) واضح کرتی ہیں کہ نجات کا دارومدار ایمان و تقویٰ پر ہے، یہاں تک کہ حضرت نوحؑ اور حضرت لوطؑ کی نافرمان بیویاں بھی عذاب سے نہ بچ سکیں۔",
            triggers = setOf(
                "lut", "loot", "lot", "hazrat lut", "qaum e lut", "qawm e lut", "people of lut",
                "لوط", "حضرت لوط", "قوم لوط"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(7, 80, true, "And We had sent Lut when he said to his people: 'Do you commit such immorality as no one has preceded you with from among the worlds?'", "اور ہم نے لوطؑ کو بھیجا جب انہوں نے اپنی قوم سے فرمایا: کیا تم ایسی بے حیائی کا ارتکاب کرتے ہو جو تم سے پہلے دنیا میں کسی نے نہیں کی؟"),
                QuranTopicVerseRef(11, 81, true, "The angels said: 'O Lut, indeed we are messengers of your Lord; travel with your family during a portion of the night... indeed, their appointment is the morning'", "فرشتوں نے کہا: اے لوطؑ! ہم آپ کے رب کے بھیجے ہوئے ہیں، رات کے ایک حصے میں اپنے گھر والوں کو لے کر نکل جائیے، ان کے عذاب کا وعدہ صبح کا وقت ہے"),
                QuranTopicVerseRef(11, 82, true, "So when Our command came, We made the highest part of the city its lowest and rained upon them stones of layered hard clay", "پس جب ہمارا حکم آ پہنچا تو ہم نے اس بستی کے اوپر کے حصے کو نیچے پلٹ دیا اور ان پر پکی ہوئی مٹی کے پتھر برسائے"),
                QuranTopicVerseRef(66, 10, true, "Allah presents an example of those who disbelieved: the wife of Nuh and the wife of Lut; they were under two of Our righteous servants, yet they betrayed them", "اللہ نے کافروں کے لیے نوحؑ کی بیوی اور لوطؑ کی بیوی کی مثال بیان فرمائی جو ہمارے دو صالح بندوں کے نکاح میں تھیں مگر انہوں نے خیانت کی")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Hazrat Hud (AS)", "Hazrat Salih (AS)")
        ),
        QuranTopicProfile(
            id = "HAZRAT_HUD_AAD",
            titleEn = "Prophet Hud (AS) & The People of 'Ad (Iram)",
            titleUr = "حضرت ہودؑ اور قومِ عاد (ارم ذات العماد)",
            titleAr = "النبي هود عليه السلام وقوم عاد",
            kind = TopicSectionKind.NATION_PLACE,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Hud (AS) (هود) is named 7 times (including Surah Hud, Surah 11) and his nation 'Ad (عاد) is named 24 times.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت ہودؑ کا نام ۷ مرتبہ (بشمول سورہ ہود) اور قومِ عاد کا نام ۲۴ مرتبہ قرآنِ مجید میں آیا ہے۔",
            summaryEn = "The people of 'Ad (Iram of the Lofty Pillars) were famous for physical might and monumental architecture in southern Arabia, boasting 'Who is mightier than us in strength?' (41:15). When they rejected Prophet Hud (AS), Allah destroyed their tyranny with a screaming, freezing gale blowing for seven nights and eight days (69:6–7).",
            summaryUr = "قومِ عاد (ارم ذات العماد) اپنی جسمانی طاقت اور بلند ستونوں والی عمارتوں پر غرور کرتی تھی اور کہتی تھی کہ ہم سے زیادہ طاقتور کون ہے؟ حضرت ہودؑ کی دعوت رد کرنے پر اللہ نے سات راتیں اور آٹھ دن چلنے والی تند و تیز آندھی سے انہیں ہلاک کر دیا۔",
            tafseerSummaryEn = "Surah Hud (11:50–60), Fussilat (41:15), Al-Haqqah (69:6–8), and Al-Fajr (89:6–8) warn civilizations against pride in material and military power.",
            tafseerSummaryUr = "قومِ عاد کا واقعہ مادی طاقت اور تعمیراتی غرور میں مبتلا قوموں کے لیے دائمی تازیانہِ عبرت ہے۔",
            triggers = setOf(
                "hud", "hood", "hazrat hud", "aad", "qaum e aad", "qawm e aad", "iram", "iram zatul imad",
                "ہود", "هود", "حضرت ہود", "عاد", "قوم عاد", "ارم ذات العماد"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(7, 65, true, "And to 'Ad We sent their brother Hud. He said: 'O my people, worship Allah; you have no deity other than Him'", "اور قومِ عاد کی طرف ہم نے ان کے بھائی ہودؑ کو بھیجا؛ انہوں نے فرمایا: اے میری قوم! اللہ کی عبادت کرو، اس کے سوا تمہارا کوئی معبود نہیں"),
                QuranTopicVerseRef(11, 52, true, "'And O my people, ask forgiveness of your Lord and then repent to Him; He will send cloud-rain upon you in showers and add strength to your strength'", "اور اے میری قوم! اپنے رب سے استغفار کرو اور اس کی طرف توبہ کرو، وہ تم پر خوب بارش برسائے گا اور تمہاری قوت میں مزید قوت کا اضافہ کرے گا"),
                QuranTopicVerseRef(41, 15, true, "As for 'Ad, they were arrogant upon the earth without right and said: 'Who is mightier than us in strength?' Did they not consider that Allah Who created them was mightier than them?", "رہے عاد تو انہوں نے زمین میں ناحق تکبر کیا اور کہنے لگے کہ ہم سے زیادہ قوت والا کون ہے؟ کیا انہوں نے نہ دیکھا کہ جس اللہ نے انہیں پیدا کیا وہ ان سے کہیں زیادہ قوت والا ہے"),
                QuranTopicVerseRef(69, 6, true, "And as for 'Ad, they were destroyed by a screaming, violent wind", "اور قومِ عاد ایک نہایت تیز اور گرجتی ہوئی آندھی سے ہلاک کر دیے گئے"),
                QuranTopicVerseRef(89, 7, true, "With 'Ad — Iram of the lofty pillars, the likes of whom had never been created in the land", "کیا آپ نے نہیں دیکھا کہ آپ کے رب نے عاد (ارم ذات العماد) کے ساتھ کیا کیا، جن جیسے بلند ستونوں والے شہروں میں پیدا نہیں کیے گئے تھے")
            ),
            relatedTopics = listOf("Hazrat Salih (AS)", "Hazrat Nuh (AS)", "Firaun")
        ),
        QuranTopicProfile(
            id = "HAZRAT_SALIH_THAMUD_NAQAH",
            titleEn = "Prophet Salih (AS), People of Thamud & The Miraculous She-Camel",
            titleUr = "حضرت صالحؑ، قومِ ثمود اور معجزاتی اونٹنی (ناقۃ اللہ)",
            titleAr = "النبي صالح عليه السلام وثمود وناقة الله",
            kind = TopicSectionKind.NATION_PLACE,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Salih (AS) (صالح) is named 9 times and Thamud (ثمود) 26 times across the Holy Quran.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت صالحؑ کا نام ۹ مرتبہ اور قومِ ثمود کا نام ۲۶ مرتبہ قرآنِ مجید میں آیا ہے۔",
            summaryEn = "The people of Thamud carved palaces out of mountain rock and demanded a sign from Prophet Salih (AS). Allah brought forth a miraculous She-Camel (Naqatullah) with a shared water-day schedule. When the rebels hamstrung and killed the She-Camel in defiance, a mighty blast and earthquake (Rajfah / Sa'iqah) overtook them after three days.",
            summaryUr = "قومِ ثمود پہاڑوں کو تراش کر محلات بناتی تھی۔ ان کے مطالبے پر اللہ نے حضرت صالحؑ کی اونٹنی (ناقۃ اللہ) کو معجزہ بنا کر بھیجا اور پانی کی باری مقرر کی۔ جب سرکشوں نے اونٹنی کی کونچیں کاٹ کر اسے ہلاک کر دیا تو تین دن کی مہلت کے بعد ہولناک چنگھاڑ اور زلزلے نے انہیں نابود کر دیا۔",
            tafseerSummaryEn = "Surah Ash-Shams (91:11–15), Al-A'raf (7:73–79), and Hud (11:61–68) show how violating clear divine boundaries leads to collective ruin.",
            tafseerSummaryUr = "سورہ شمس (۹۱:۱۱ تا ۱۵)، اعراف اور ہود میں ناقۃ اللہ کے واقعے سے حدودِ الٰہی کی پامالی کے انجام سے خبردار کیا گیا ہے۔",
            triggers = setOf(
                "salih", "saleh", "hazrat salih", "hazrat saleh", "thamud", "samood", "qaum e samood",
                "naqah", "naqatullah", "she camel", "ontni",
                "صالح", "حضرت صالح", "ثمود", "قوم ثمود", "ناقة الله", "اونٹنی کا واقعہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(7, 73, true, "And to Thamud We sent their brother Salih: 'There has come to you clear evidence from your Lord — this is the she-camel of Allah as a sign for you'", "اور ثمود کی طرف ان کے بھائی صالحؑ کو بھیجا: تمہارے پاس رب کی واضح دلیل آ گئی ہے، یہ اللہ کی اونٹنی تمہارے لیے معجزہ ہے"),
                QuranTopicVerseRef(7, 77, true, "So they hamstrung the she-camel and were insolent toward the command of their Lord", "پس انہوں نے اونٹنی کی کونچیں کاٹ ڈالیں اور اپنے رب کے حکم سے سرکشی کی"),
                QuranTopicVerseRef(11, 65, true, "But they hamstrung her, so Salih said: 'Enjoy yourselves in your homes for three days; that is a promise not to be denied'", "پس انہوں نے اسے مار ڈالا تو صالحؑ نے فرمایا: اپنے گھروں میں تین دن اور فائدہ اٹھا لو، یہ ایسا وعدہ ہے جو جھوٹا نہ ہو گا"),
                QuranTopicVerseRef(91, 13, true, "And the messenger of Allah (Salih) said to them: 'Do not harm the she-camel of Allah or her drink!'", "تو اللہ کے رسول (صالحؑ) نے ان سے فرمایا کہ اللہ کی اونٹنی اور اس کے پانی پینے کی باری کا خیال رکھو"),
                QuranTopicVerseRef(91, 14, true, "But they denied him and hamstrung her; so their Lord brought down upon them destruction for their sin and leveled them", "مگر انہوں نے جھٹلایا اور اونٹنی کو ہلاک کر ڈالا، پس ان کے رب نے ان کے گناہ کے سبب ان پر عذاب نازل کر کے سب کو برابر کر دیا")
            ),
            relatedTopics = listOf("Hazrat Hud (AS)", "Hazrat Shu'aib (AS)", "Saba")
        ),
        QuranTopicProfile(
            id = "HAZRAT_SHUAIB_MADYAN",
            titleEn = "Prophet Shu'aib (AS) & The People of Madyan",
            titleUr = "حضرت شعیبؑ اور قومِ مدین (ناپ تول میں دیانت کا حکم)",
            titleAr = "النبي شعيب عليه السلام وأهل مدين",
            kind = TopicSectionKind.NATION_PLACE,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Shu'aib (AS) (شعيب) is explicitly named 11 times and Madyan (مدين) 10 times across the Holy Quran.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت شعیبؑ کا نام ۱۱ مرتبہ اور مدین کا نام ۱۰ مرتبہ قرآنِ مجید میں صراحت کے ساتھ آیا ہے۔",
            summaryEn = "Prophet Shu'aib (AS), known as Khatib al-Anbiya (Orator of the Prophets), was sent to the commercial city of Madyan and Ashab al-Aykah. He called them to Tawheed and commanded economic justice: 'Give full measure and weight in justice and do not defraud people of their property' (11:85).",
            summaryUr = "حضرت شعیبؑ (خطیب الانبیاء) کو مدین اور اصحابِ ایکہ کی طرف بھیجا گیا۔ آپؑ نے توحید کی دعوت کے ساتھ معاشی عدل و دیانت کا حکم دیا کہ ناپ اور تول انصاف کے ساتھ پورا کرو اور لوگوں کی چیزیں کم نہ دو۔",
            tafseerSummaryEn = "In Shia Tafseer, Prophet Shu'aib's (AS) words in 11:86 ('Baqiyyatullahi khayrun lakum' — 'What remains from Allah is best for you') are famously linked in Hadith to Imam al-Mahdi (AJTF), the Baqiyyatullah.",
            tafseerSummaryUr = "شیعہ روایاتِ تفسیر میں حضرت شعیبؑ کے فرمان «بَقِیَّتُ اللَّہِ خَیْرٌ لَّکُمْ» (۱۱:۸۶) کو حضرت بقیۃ اللہ امام مہدی المنتظرؑ کا قرآنی لقب قرار دیا گیا ہے۔",
            triggers = setOf(
                "shuaib", "shoaib", "shoeb", "hazrat shuaib", "madyan", "midian", "ashab al aikah", "baqiyyatullah",
                "شعیب", "شعيب", "حضرت شعیب", "مدین", "قوم مدین", "اصحاب ایکہ", "بقیۃ اللہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(7, 85, true, "And to Madyan We sent their brother Shu'aib: 'Give full measure and weight and do not deprive people of their due'", "اور مدین کی طرف ہم نے ان کے بھائی شعیبؑ کو بھیجا: ناپ اور تول پورا کرو اور لوگوں کو ان کی چیزیں گھٹا کر نہ دو"),
                QuranTopicVerseRef(11, 85, true, "'And O my people, give full measure and weight in justice and do not deprive the people of their things and do not commit abuse on the earth, spreading corruption'", "اور اے میری قوم! انصاف کے ساتھ ناپ اور تول پورا کرو اور زمین میں فساد نہ پھیلاؤ"),
                QuranTopicVerseRef(11, 86, true, "'What remains lawful from Allah (Baqiyyatullah) is best for you, if you would be believers'", "اللہ کا باقی رکھا ہوا حلال حصہ (بقیۃ اللہ) تمہارے لیے بہتر ہے اگر تم مومن ہو"),
                QuranTopicVerseRef(11, 88, true, "Shu'aib (AS) declares: 'I only intend reform as much as I am able; and my success is not but through Allah'", "حضرت شعیبؑ کا اعلان: میں تو جہاں تک میرے بس میں ہے اصلاح ہی چاہتا ہوں اور میری توفیق صرف اللہ ہی کی طرف سے ہے")
            ),
            relatedTopics = listOf("Hazrat Musa (AS)", "Hazrat Salih (AS)", "Justice")
        ),
        QuranTopicProfile(
            id = "HAZRAT_AYYUB_PATIENCE",
            titleEn = "Prophet Ayyub (AS) — Exemplary Patience & Miraculous Healing",
            titleUr = "حضرت ایوبؑ — صبرِ جمیل، دعا اور شفا کا معجزہ",
            titleAr = "النبي أيوب عليه السلام وصبره الجميل",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Ayyub (AS) (أيوب) is explicitly named 4 times in the Quran (4:163, 6:84, 21:83, 38:41).",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت ایوبؑ کا نام قرآنِ مجید میں ۴ مقامات پر صراحت کے ساتھ آیا ہے (۴:۱۶۳، ۶:۸۴، ۲۱:۸۳، ۳۸:۴۱)۔",
            summaryEn = "Prophet Ayyub (AS) endured severe physical illness and loss with unwavering gratitude and patience. When he supplicated humbly ('Indeed, adversity has touched me, and You are the Most Merciful of the merciful', 21:83), Allah commanded him to strike the earth with his foot, bringing forth a cool spring for washing and drinking that healed him and restored his family twofold.",
            summaryUr = "حضرت ایوبؑ نے طویل بیماری اور سخت آزمائش میں بے مثال صبر و شکر کا مظاہرہ کیا۔ جب آپؑ نے بارگاہِ الٰہی میں دعا کی («أَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ» ۲۱:۸۳) تو اللہ نے حکم دیا کہ زمین پر پاؤں مارو، جہاں سے ٹھنڈا چشمہ پھوٹا جس سے آپؑ کو کامل شفا ملی اور اہل و عیال دگنے ہو کر لوٹ آئے۔",
            tafseerSummaryEn = "Allah praises Ayyub (AS) in 38:44: 'Indeed, We found him patient — how excellent a servant! Indeed, he constantly turned to Allah.' His supplication in 21:83 is one of the greatest Quranic prayers for healing.",
            tafseerSummaryUr = "اللہ تعالیٰ نے سورہ صٓ (۳۸:۴۴) میں آپؑ کو «إِنَّا وَجَدْنَاہُ صَابِرًا نِّعْمَ الْعَبْدُ» کے لقب سے نوازا۔ آیت ۲۱:۸۳ بیماری اور مصیبت سے شفا کی عظیم قرآنی دعا ہے۔",
            triggers = setOf(
                "ayyub", "ayub", "job", "hazrat ayyub", "hazrat ayub", "sabr e ayyub", "dua e ayyub",
                "ایوب", "ايوب", "حضرت ایوب", "صبر ایوب"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(21, 83, true, "And Ayyub, when he called to his Lord: 'Indeed, adversity has touched me, and You are the Most Merciful of the merciful'", "اور ایوبؑ کو یاد کیجیے جب انہوں نے اپنے رب کو پکارا کہ مجھے تکلیف پہنچی ہے اور تو سب رحم کرنے والوں سے بڑھ کر رحم کرنے والا ہے"),
                QuranTopicVerseRef(21, 84, true, "So We responded to him and removed what afflicted him of adversity, and We gave him back his family and the like thereof with them as a mercy from Us", "پس ہم نے ان کی دعا سن لی اور ان کی تکلیف دور کر دی اور اپنی رحمتِ خاص سے انہیں ان کے گھر والے اور ان کے ساتھ اتنے ہی اور عطا فرمائے"),
                QuranTopicVerseRef(38, 41, true, "And remember Our servant Ayyub, when he called to his Lord: 'Indeed, Satan has touched me with hardship and torment'", "اور ہمارے بندے ایوبؑ کو یاد کیجیے جب انہوں نے اپنے رب کو پکارا"),
                QuranTopicVerseRef(38, 42, true, "Allah commanded: 'Strike the ground with your foot; this is a cool bath and a drink'", "حکم ہوا: اپنا پاؤں زمین پر مارو، یہ نہانے اور پینے کے لیے ٹھنڈا چشمہ ہے"),
                QuranTopicVerseRef(38, 44, true, "'Indeed, We found him patient — how excellent a servant! Indeed, he constantly turned to Allah'", "بے شک ہم نے انہیں صابر پایا، وہ کیا ہی اچھے بندے تھے! بے شک وہ اللہ کی طرف رجوع کرنے والے تھے")
            ),
            relatedTopics = listOf("Hazrat Yunus (AS)", "Hazrat Yusuf (AS)", "Patience")
        ),
        QuranTopicProfile(
            id = "HAZRAT_ZAKARIYA_YAHYA",
            titleEn = "Prophets Zakariya (AS) & Yahya (AS)",
            titleUr = "حضرت زکریاؑ اور حضرت یحییٰؑ — دعا اور معجزانہ ولادت",
            titleAr = "النبي زكريا والنبي يحيى عليهما السلام",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Prophet Zakariya (AS) (زكريا) is named 7 times and Prophet Yahya (AS) (يحيى) 5 times across Surahs Aal-e-Imran, Al-An'am, Maryam, and Al-Anbiya.",
            mentionClarityUr = "صریح قرآنی ذکر — حضرت زکریاؑ کا نام ۷ مرتبہ اور حضرت یحییٰؑ کا نام ۵ مرتبہ سورہ آلِ عمران، مریم اور انبیاء میں صراحت کے ساتھ آیا ہے۔",
            summaryEn = "Seeing the miraculous sustenance granted to Bibi Maryam (SA) in the sanctuary, elderly Prophet Zakariya (AS) prayed for a pure heir ('Rabbi hab li min ladunka dhurriyyatan tayyibah', 3:38; 'Rabbi la tadharni fardan', 21:89). Allah granted him glad tidings of Prophet Yahya (AS), a name never given before, endowed with wisdom, compassion, and purity from childhood.",
            summaryUr = "محرابِ عبادت میں بی بی مریمؑ کے پاس بے موسم پھل دیکھ کر حضرت زکریاؑ نے بڑھاپے میں پاکیزہ اولاد کی دعا مانگی (۳:۳۸، ۲۱:۸۹)۔ اللہ نے انہیں حضرت یحییٰؑ کی بشارت دی جنہیں بچپن ہی میں حکمت، طہارت اور خشیتِ الٰہی عطا فرمائی گئی۔",
            tafseerSummaryEn = "Classical Shia narrations often compare the martyrdom and pure life of Prophet Yahya (AS) with that of Imam Hussain (AS), noting that the heavens wept for both.",
            tafseerSummaryUr = "شیعہ روایاتِ تفسیر میں حضرت یحییٰؑ اور سید الشہداء امام حسینؑ کی شہادت اور آسمان کے گریہ کرنے میں گہری مماثلت بیان ہوئی ہے۔",
            triggers = setOf(
                "zakariya", "zakaria", "zakariyya", "yahya", "zechariah", "john the baptist", "hazrat zakariya", "hazrat yahya",
                "زکریا", "زكريا", "حضرت زکریا", "یحیی", "يحيى", "حضرت یحیی"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(3, 38, true, "At that, Zakariya called upon his Lord, saying: 'My Lord, grant me from Yourself a good offspring. Indeed, You are the Hearer of supplication'", "وہیں زکریاؑ نے اپنے رب سے دعا کی: اے میرے رب! مجھے اپنی جناب سے پاکیزہ اولاد عطا فرما، بے شک تو دعا کا سننے والا ہے"),
                QuranTopicVerseRef(3, 39, true, "So the angels called him while he was standing in prayer in the chamber: 'Indeed, Allah gives you good tidings of Yahya, confirming a word from Allah and noble, abstinent, and a prophet'", "فرشتوں نے انہیں آواز دی جب وہ محراب میں کھڑے نماز پڑھ رہے تھے کہ اللہ آپ کو یحییٰؑ کی بشارت دیتا ہے جو سردار، پارسا اور صالحین میں سے نبی ہوں گے"),
                QuranTopicVerseRef(19, 7, true, "'O Zakariya, indeed We give you good tidings of a boy whose name will be Yahya; We have not assigned to any before him that name'", "اے زکریاؑ! ہم آپ کو ایک لڑکے کی بشارت دیتے ہیں جس کا نام یحییٰ ہے، ہم نے اس سے پہلے اس نام کا کوئی ہم نام نہیں بنایا"),
                QuranTopicVerseRef(19, 12, true, "'O Yahya, take the Scripture with determination' — and We gave him wisdom while yet a child", "اے یحییٰؑ! کتابِ الٰہی کو مضبوطی سے تھام لو — اور ہم نے انہیں بچپن ہی میں حکمت عطا فرمائی"),
                QuranTopicVerseRef(21, 89, true, "And Zakariya, when he called to his Lord: 'My Lord, do not leave me alone (childless), while You are the best of inheritors'", "اور زکریاؑ جب انہوں نے اپنے رب کو پکارا: اے میرے رب! مجھے تنہا نہ چھوڑ اور تو ہی سب سے بہتر وارث ہے")
            ),
            relatedTopics = listOf("Prophet Isa & Bibi Maryam", "Karbala", "Duas in Quran")
        ),
        QuranTopicProfile(
            id = "HAZRAT_LUQMAN_ADVICE",
            titleEn = "Hazrat Luqman (AS) — Wisdom & Advice to His Son",
            titleUr = "حضرت لقمانِ حکیمؑ اور بیٹے کو سنہری نصیحتیں (سورہ لقمان)",
            titleAr = "لقمان الحكيم ووصاياه لابنه",
            kind = TopicSectionKind.PROPHET_PERSONALITY,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Luqman (لقمان) is explicitly named twice in Surah Luqman (Surah 31:12–13), with his timeless counsels recorded in 31:12–19.",
            mentionClarityUr = "صریح قرآنی ذکر — سورہ لقمان (سورہ ۳۱، آیات ۱۲ تا ۱۹) حضرت لقمانِ حکیمؑ کے نام پر ہے اور اس میں ان کی حکیمانہ نصیحتیں درج ہیں۔",
            summaryEn = "Allah granted Hazrat Luqman (AS) profound wisdom (Hikmah). In Surah Luqman (31:12–19), he counsels his son: shun shirk ('indeed shirk is a great injustice'), honor your parents, remember that Allah brings forth even the weight of a mustard seed, establish prayer, enjoin good, forbid wrong, bear trials with patience, never walk arrogantly, and lower your voice.",
            summaryUr = "اللہ تعالیٰ نے حضرت لقمانؑ کو عظیم حکمت عطا فرمائی۔ سورہ لقمان میں آپؑ نے اپنے بیٹے کو نصیحت کی: شرک سے بچو کہ شرک ظلمِ عظیم ہے، والدین کے ساتھ احسان کرو، اللہ رائی کے دانے کے برابر عمل سے بھی باخبر ہے، نماز قائم کرو، نیکی کا حکم دو، برائی سے روکو، مصیبت پر صبر کرو، تکبر سے نہ چلو اور اپنی آواز پست رکھو۔",
            tafseerSummaryEn = "Surah Luqman (31:12–19) forms a complete curriculum of Islamic faith (Aqidah), gratitude, filial piety, worship, and social manners (Akhlaq).",
            tafseerSummaryUr = "سورہ لقمان کی آیات ۱۲ تا ۱۹ عقیدہ، اخلاق، ادبِ والدین اور اسلامی طرزِ زندگی کا جامع نصاب ہیں۔",
            triggers = setOf(
                "luqman", "lukman", "hazrat luqman", "luqman hakeem", "nasihat luqman", "advice of luqman",
                "لقمان", "حضرت لقمان", "لقمان حکیم", "لقمان کی نصیحت"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(31, 12, true, "And We had certainly given Luqman wisdom, saying: 'Be grateful to Allah'; and whoever is grateful is grateful for the benefit of his own soul", "اور یقیناً ہم نے لقمانؑ کو حکمت عطا فرمائی کہ اللہ کا شکر ادا کرو، اور جو شکر کرتا ہے وہ اپنے ہی نفع کے لیے شکر کرتا ہے"),
                QuranTopicVerseRef(31, 13, true, "And when Luqman said to his son while advising him: 'O my dear son, do not associate anything with Allah; indeed, association with Him (Shirk) is great injustice'", "جب لقمانؑ نے اپنے بیٹے کو نصیحت کرتے ہوئے فرمایا: اے میرے پیارے بیٹے! اللہ کے ساتھ کسی کو شریک نہ ٹھہرانا، بے شک شرک بہت بڑا ظلم ہے"),
                QuranTopicVerseRef(31, 16, true, "'O my son, indeed if a deed should be the weight of a mustard seed and within a rock or in the heavens or in the earth, Allah will bring it forth'", "اے میرے بیٹے! اگر کوئی عمل رائی کے دانے کے برابر بھی ہو اور چٹان کے اندر یا آسمانوں یا زمین میں ہو تو اللہ اسے لے آئے گا"),
                QuranTopicVerseRef(31, 17, true, "'O my son, establish prayer, enjoin what is right, forbid what is wrong, and be patient over what befalls you'", "اے میرے بیٹے! نماز قائم کرو، نیکی کا حکم دو، برائی سے منع کرو اور جو مصیبت پہنچے اس پر صبر کرو"),
                QuranTopicVerseRef(31, 18, true, "'And do not turn your cheek in contempt toward people and do not walk through the earth exultantly'", "اور لوگوں کے سامنے تکبر سے اپنا رخ نہ پھیرو اور زمین میں اکڑ کر مت چلو"),
                QuranTopicVerseRef(31, 19, true, "'And be moderate in your pace and lower your voice'", "اور اپنی چال میں میانہ روی اختیار کرو اور اپنی آواز پست رکھو")
            ),
            relatedTopics = listOf("Parents in Quran", "Patience", "Hazrat Sulaiman (AS)")
        ),
        QuranTopicProfile(
            id = "ASHAB_AL_UKHDOOD",
            titleEn = "Ashab al-Ukhdood (Companions of the Fiery Trench)",
            titleUr = "اصحاب الاخدود (خندق کی آگ میں ایمان پر استقامت کا واقعہ)",
            titleAr = "أصحاب الأخدود في سورة البروج",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Ashab al-Ukhdood (أصحاب الأخدود) are explicitly named and narrated in Surah Al-Burooj (85:4–9).",
            mentionClarityUr = "صریح قرآنی ذکر — سورہ بروج (۸۵:۴ تا ۹) میں «اصحاب الاخدود» کا واقعہ صراحت کے ساتھ بیان ہوا ہے۔",
            summaryEn = "In ancient Najran, a tyrant ruler (Dhu Nuwas) dug deep trenches filled with blazing fire and demanded that the believers renounce their faith in Allah. Refusing to apostatize, the believers endured martyrdom in the fiery trench while the tyrants watched, earning eternal reward as Allah condemned the persecutors.",
            summaryUr = "نجران کے ظالم بادشاہ نے ایمان لانے والوں کو توحید سے پھیرنے کے لیے بڑی خندقیں کھدوا کر ان میں آگ بھڑکائی۔ اہلِ ایمان نے اپنا عقیدہ چھوڑنے سے انکار کیا اور آگ میں شہید ہو گئے۔ اللہ تعالیٰ نے سورہ بروج میں ظالموں پر لعنت اور اہلِ ایمان کی عظیم کامیابی کا اعلان فرمایا۔",
            tafseerSummaryEn = "Surah Al-Burooj (85:4–11) comforts persecuted believers across history, showing that Allah is Witness over everything and reserves the 'Great Triumph' for the steadfast.",
            tafseerSummaryUr = "سورہ بروج مظلوم اہلِ ایمان کو تسلی دیتی ہے کہ اللہ ہر ظلم پر گواہ ہے اور استقامت دکھانے والوں کے لیے جنت اور فوزِ کبیر ہے۔",
            triggers = setOf(
                "ukhdood", "ukhdud", "ashab al ukhdood", "ashab e ukhdood", "companions of the trench",
                "اخدود", "أخدود", "اصحاب اخدود", "اصحاب الاخدود"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(85, 4, true, "Cursed were the companions of the trench (Qutila Ashab al-Ukhdood)", "ہلاک کیے گئے خندقوں والے (اصحاب الاخدود)"),
                QuranTopicVerseRef(85, 5, true, "Containing the fire full of fuel", "اس آگ والی خندق کے جو ایندھن سے بھری ہوئی تھی"),
                QuranTopicVerseRef(85, 6, true, "When they were sitting near it", "جب وہ اس کے کنارے بیٹھے ہوئے تھے"),
                QuranTopicVerseRef(85, 7, true, "And they, to what they were doing against the believers, were witnesses", "اور جو ظلم وہ مومنین کے ساتھ کر رہے تھے اسے خود دیکھ رہے تھے"),
                QuranTopicVerseRef(85, 8, true, "And they resented them not except because they believed in Allah, the Exalted in Might, the Praiseworthy", "اور ان لوگوں کو مومنین سے اس کے سوا کوئی دشمنی نہ تھی کہ وہ اللہ عزیز و حمید پر ایمان لے آئے تھے")
            ),
            relatedTopics = listOf("Ashab-e-Kahf", "Ashab-e-Feel", "Karbala")
        ),
        QuranTopicProfile(
            id = "ASHAB_AL_SABT_AND_QARYAH",
            titleEn = "Ashab al-Sabt (People of the Sabbath) & Ashab al-Qaryah (Surah Yaseen)",
            titleUr = "اصحابِ سبت اور اصحاب القریہ (سورہ یٰس و مومنِ آلِ یٰس حبیب نجار)",
            titleAr = "أصحاب السبت وأصحاب القرية في سورة يس",
            kind = TopicSectionKind.NATION_PLACE,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Mention — Ashab al-Sabt are narrated in 2:65, 4:47, and 7:163–166, while Ashab al-Qaryah (أصحاب القرية) are explicitly named in Surah Yaseen (36:13–29).",
            mentionClarityUr = "صریح قرآنی ذکر — اصحابِ سبت کا ذکر سورہ بقرہ (۲:۶۵) اور اعراف (۷:۱۶۳) میں، اور اصحاب القریہ व مومنِ آلِ یٰس (حبیب نجار) کا ذکر سورہ یٰس (۳۶:۱۳ تا ۲۹) میں موجود ہے۔",
            summaryEn = "Ashab al-Sabt were inhabitants of a coastal town who violated the Sabbath prohibition on fishing through deceitful nets and were transformed in punishment (2:65, 7:163). In Surah Yaseen (36:13–27), three messengers were sent to a city (Antioch / Ashab al-Qaryah), and a righteous believer (Habib al-Najjar) ran from the far end of the city urging his people to follow the messengers, entering Paradise upon his martyrdom.",
            summaryUr = "اصحابِ سبت نے ہفتے کے دن مچھلی کے شکار کی ممانعت کو حیلے سے توڑا جس پر وہ عذاب کا شکار ہوئے (۲:۶۵، ۷:۱۶۳)۔ سورہ یٰس (۳۶:۱۳ تا ۲۷) میں اصحاب القریہ کی طرف تین رسولوں کی بعثت اور شہر کے کنارے سے دوڑ کر آنے والے مومن (حبیب نجار) کی نصیحت، شہادت اور جنت میں داخلے کا ایمان افروز واقعہ بیان ہوا ہے۔",
            tafseerSummaryEn = "Surah Yaseen (36:26–27) highlights the noble forgiving heart of Habib al-Najjar, who even upon entering Paradise wished his people knew how his Lord forgave and honored him.",
            tafseerSummaryUr = "سورہ یٰس میں مومنِ آلِ یٰس (حبیب نجار) کا قول کہ «کاش میری قوم جانتی کہ میرے رب نے مجھے بخش دیا اور عزت والوں میں شامل فرمایا» اخلاص و خیرخواہی کی اعلیٰ مثال ہے۔",
            triggers = setOf(
                "ashab al sabt", "ashab e sabt", "sabt", "sabbath", "ashab al qaryah", "ashab e qarya", "habib najjar", "momin aal e yaseen",
                "اصحاب سبت", "اصحاب السبت", "اصحاب القریہ", "اصحاب القریه", "حبیب نجار", "مومن آل یس"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 65, true, "And you had already known about those who transgressed among you concerning the Sabbath, and We said to them: 'Be apes, despised'", "اور تم اپنے ان لوگوں کو خوب جانتے ہو جنہوں نے سبت (ہفتے کے دن) کے حکم میں حد سے تجاوز کیا"),
                QuranTopicVerseRef(7, 163, true, "And ask them about the town that was by the sea — when they transgressed in the matter of the Sabbath", "اور ان سے اس بستی کا حال پوچھیے جو سمندر کے کنارے واقع تھی جب وہ سبت کے معاملے میں زیادتی کرتے تھے"),
                QuranTopicVerseRef(36, 13, true, "And present to them an example: the people of the city (Ashab al-Qaryah), when the messengers came to it", "اور ان کے سامنے بستی والوں (اصحاب القریہ) کی مثال بیان کیجیے جب ان کے پاس فرستادہ رسول آئے"),
                QuranTopicVerseRef(36, 20, true, "And there came from the farthest end of the city a man (Habib al-Najjar) running. He said: 'O my people, follow the messengers!'", "اور شہر کے دور کنارے سے ایک مردِ مومن (حبیب نجار) دوڑتا ہوا آیا اور بولا: اے میری قوم! رسولوں کی پیروی کرو"),
                QuranTopicVerseRef(36, 26, true, "It was said: 'Enter Paradise.' He said: 'I wish my people could know of how my Lord has forgiven me and placed me among the honored'", "ان سے کہا گیا: جنت میں داخل ہو جاؤ۔ انہوں نے کہا: کاش میری قوم کو معلوم ہو جاتا کہ میرے رب نے مجھے بخش دیا اور عزت والوں میں شامل فرمایا")
            ),
            relatedTopics = listOf("Ashab-e-Kahf", "Bani Israel Cow", "Firaun")
        ),
        QuranTopicProfile(
            id = "UZAIR_HUNDRED_YEARS",
            titleEn = "The Man Revived After 100 Years (Hazrat Uzair / Irmiya AS)",
            titleUr = "سو سال موت کے بعد دوبارہ زندہ کیے جانے کا واقعہ (سورہ بقرہ ۲:۲۵۹)",
            titleAr = "الذي أماته الله مائة عام ثم بعثه",
            kind = TopicSectionKind.HISTORICAL_EVENT,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Narrative — Narrated in Surah Al-Baqarah (2:259), identified in classical Tafseer as Prophet Uzair (AS) or Prophet Irmiya (Jeremiah AS); Uzair (عزير) is also named explicitly in 9:30.",
            mentionClarityUr = "صریح قرآنی واقعہ — سورہ بقرہ آیت ۲۵۹ میں سو سال بعد زندہ کیے جانے کا واقعہ بیان ہوا ہے جنہیں مفسرین نے حضرت عزیرؑ یا حضرت ارمیاؑ قرار دیا ہے، اور لفظ «عزیر» سورہ توبہ ۹:۳۰ میں بھی آیا ہے۔",
            summaryEn = "Passing by a ruined city (Jerusalem), a righteous prophet wondered: 'How will Allah bring this to life after its death?' Allah caused him to die for 100 years, then revived him. When asked how long he had remained, he thought it was a day or part of a day—yet his food and drink were untouched by time while his donkey's bones were reassembled and clothed with flesh before his eyes.",
            summaryUr = "ایک اجڑی ہوئی بستی کے پاس سے گزرتے ہوئے اللہ کے بندے (حضرت عزیرؑ/ارمیاؑ) نے سوچا کہ اللہ اس بستی کو اس کی موت کے بعد کیسے زندہ فرمائے گا؟ اللہ نے انہیں سو سال تک موت کی حالت میں رکھا پھر زندہ کیا۔ ان کا کھانا اور پینا ویسا ہی تازہ رہا جبکہ ان کی آنکھوں کے سامنے گدھے کی بوسیدہ ہڈیوں کو جوڑ کر گوشت چڑھایا گیا اور زندہ کیا گیا۔",
            tafseerSummaryEn = "Placed right after Ibrahim's (AS) debate with Namrood (2:258) and before Ibrahim's birds of resurrection (2:260), verse 2:259 provides tangible proof of bodily resurrection.",
            tafseerSummaryUr = "سورہ بقرہ کی آیات ۲۵۸ تا ۲۶۰ میں قیامت اور احیائے موتیٰ کے تین عظیم قرآنی دلائل یکے بعد دیگرے بیان ہوئے ہیں۔",
            triggers = setOf(
                "uzair", "ezra", "hazrat uzair", "100 years", "hundred years sleep", "sau saal",
                "عزیر", "عزير", "حضرت عزیر", "سو سال موت", "سو سال بعد زندہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 259, true, "Or consider such an example as the one who passed by a township which had fallen into ruin. He said: 'How will Allah bring this to life after its death?' So Allah caused him to die for a hundred years; then He revived him", "یا اس شخص کی مثال دیکھیے جو ایک ایسی بستی پر سے گزرا جو اپنی چھتوں پر الٹی پڑی تھی، اس نے کہا: اللہ اسے موت کے بعد کیسے زندہ کرے گا؟ پس اللہ نے اسے سو سال کے لیے موت دے دی پھر اسے زندہ اٹھایا"),
                QuranTopicVerseRef(2, 260, true, "And when Ibrahim said: 'My Lord, show me how You give life to the dead' — the miracle of the four birds", "اور جب ابراہیمؑ نے عرض کی: اے میرے رب! مجھے دکھا کہ تو مردوں کو کیسے زندہ فرماتا ہے — چار پرندوں کا معجزہ")
            ),
            relatedTopics = listOf("Ashab-e-Kahf", "Namrood", "Hazrat Ibrahim (AS)")
        ),
        QuranTopicProfile(
            id = "AYATUL_KURSI_AND_FAMOUS_AYAHS",
            titleEn = "Ayat al-Kursi, Ayat al-Noor & Famous Quranic Verses",
            titleUr = "آیت الکرسی، آیتِ نور، آمن الرسول اور مشہور قرآنی آیات",
            titleAr = "آية الكرسي وآية النور وأشهر آيات القرآن",
            kind = TopicSectionKind.AHLUL_BAYT_THEMATIC,
            isExplicitlyNamedInQuran = true,
            mentionClarityEn = "Direct Quranic Verses — Ayat al-Kursi (2:255–257), Amanar-Rasul (2:285–286), Ayat al-Shahadah (3:18), Ayat al-Noor (24:35), and the closing verses of Surah Al-Hashr (59:22–24).",
            mentionClarityUr = "صریح قرآنی آیات — آیت الکرسی (۲:۲۵۵ تا ۲۵۷)، آمن الرسول (۲:۲۸۵ تا ۲۸۶)، آیتِ شہادت (۳:۱۸)، آیتِ نور (۲۴:۳۵) اور سورہ حشر کی آخری آیات (۵۹:۲۲ تا ۲۴)۔",
            summaryEn = "Direct access to the most frequently recited and searched verses of the Holy Quran: Ayat al-Kursi (the Verse of the Throne, 2:255–257), the closing verses of Surah Al-Baqarah (Amanar-Rasul, 2:285–286), Ayat al-Noor (Verse of Light, 24:35), Ayat al-Shahadah (3:18), and the magnificent Divine Names at the end of Surah Al-Hashr (59:22–24).",
            summaryUr = "قرآنِ حکیم کی سب سے زیادہ تلاوت اور تلاش کی جانے والی عظیم آیات: آیت الکرسی (۲:۲۵۵ تا ۲۵۷)، سورہ بقرہ کی آخری آیات آمن الرسول (۲:۲۸۵ تا ۲۸۶)، آیتِ نور (۲۴:۳۵)، آیتِ شہادت (۳:۱۸) اور سورہ حشر کی آخری آیات (۵۹:۲۲ تا ۲۴)۔",
            tafseerSummaryEn = "In Shia Hadith, reciting Ayat al-Kursi through 2:257 ('hum fiha khalidun') after obligatory prayers brings immense divine protection and light.",
            tafseerSummaryUr = "احادیثِ معصومینؑ میں ہر واجب نماز کے بعد آیت الکرسی («ہم فیہا خالدون» ۲:۲۵۷ تک) کی تلاوت کی بے پناہ فضیلت اور حفاظت کا وعدہ وارد ہوا ہے۔",
            triggers = setOf(
                "ayatul kursi", "ayat ul kursi", "ayat al kursi", "kursi", "ayat e noor", "ayatul noor",
                "amanar rasul", "amana rasool", "ayat e shahadat",
                "آیت الکرسی", "ایت الکرسی", "آية الكرسي", "آیت نور", "آمن الرسول", "آیت شہادت"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 255, true, "Ayat al-Kursi (Verse of the Throne): 'Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence'", "آیت الکرسی: اللہ وہ ہے جس کے سوا کوئی معبود نہیں، وہ زندہ و جاوید اور کائنات کا تھامنے والا ہے"),
                QuranTopicVerseRef(2, 256, true, "'There shall be no compulsion in religion; the right course has become clear from the wrong; whoever disbelieves in Taghut and believes in Allah has grasped the most trustworthy handhold'", "دین میں کوئی جبر نہیں، ہدایت گمراہی سے واضح ہو چکی ہے، جس نے طاغوت کا انکار کیا اور اللہ پر ایمان لایا اس نے مضبوط رسی تھام لی"),
                QuranTopicVerseRef(2, 257, true, "'Allah is the Ally of those who believe; He brings them out from darknesses into the light'", "اللہ ایمان لانے والوں کا ولی و سرپرست ہے، وہ انہیں تاریکیوں سے نکال کر نور کی طرف لاتا ہے"),
                QuranTopicVerseRef(2, 285, true, "Amanar-Rasul: 'The Messenger has believed in what was revealed to him from his Lord, and so have the believers'", "آمن الرسول: رسولؐ اس پر ایمان لائے جو ان کے رب کی طرف سے ان پر نازل کیا گیا اور مومنین بھی"),
                QuranTopicVerseRef(2, 286, true, "'Allah does not charge a soul except within its capacity... Our Lord, do not impose blame upon us if we have forgotten or erred'", "اللہ کسی جان پر اس کی طاقت سے بڑھ کر بوجھ نہیں ڈالتا؛ اے ہمارے رب! اگر ہم بھول جائیں یا خطا کریں تو ہماری گرفت نہ فرما"),
                QuranTopicVerseRef(24, 35, true, "Ayat al-Noor (Verse of Light): 'Allah is the Light of the heavens and the earth. The example of His light is like a niche within which is a lamp...'", "آیتِ نور: اللہ آسمانوں اور زمین کا نور ہے، اس کے نور کی مثال ایسے طاق کی سی ہے جس میں چراغ روشن ہو"),
                QuranTopicVerseRef(3, 18, true, "Ayat al-Shahadah: 'Allah witnesses that there is no deity except Him, and so do the angels and those of knowledge — maintaining justice'", "آیتِ شہادت: اللہ نے خود گواہی دی کہ اس کے سوا کوئی معبود نہیں، اور فرشتوں اور صاحبانِ علم نے بھی عدل پر قائم رہتے ہوئے گواہی دی"),
                QuranTopicVerseRef(59, 22, true, "'He is Allah, other than Whom there is no deity, Knower of the unseen and the witnessed; He is the Entirely Merciful, the Especially Merciful'", "وہی اللہ ہے جس کے سوا کوئی معبود نہیں، غیب اور حاضر کا جاننے والا، بڑا مہربان نہایت رحم والا ہے")
            ),
            relatedTopics = listOf("Tawheed", "Ahlul Bayt", "Duas in Quran")
        )
    )

    /**
     * Precomputed map of `"${surahNumber}_${ayahNumber}"` -> all topic titles, triggers, and event
     * contexts so `UniversalSearchRepository` can embed Waqia & personality keywords directly into
     * the in-memory inverted index for each Quranic Ayah.
     */
    val verseTopicSearchKeywords: Map<String, String> by lazy {
        val map = HashMap<String, StringBuilder>(256)
        for (topic in topics) {
            val trigJoined = topic.triggers.joinToString(" ")
            val header = "${topic.titleEn} ${topic.titleUr} ${topic.titleAr} $trigJoined"
            for (vRef in topic.primaryVerses) {
                val key = "${vRef.surahNumber}_${vRef.ayahNumber}"
                val sb = map.getOrPut(key) { StringBuilder(256) }
                if (sb.isNotEmpty()) sb.append(" • ")
                sb.append(header)
                    .append(" — ")
                    .append(vRef.eventContextEn)
                    .append(" — ")
                    .append(vRef.eventContextUr)
            }
        }
        map.mapValues { it.value.toString() }
    }

    /**
     * Matches one or more offline Quranic topic profiles against the user's multilingual query
     * using normalized phrase containment, modifier-stripped subject matching, token matching,
     * and fuzzy phonetic similarity.
     */
    fun matchTopics(rawQuery: String): List<QuranTopicProfile> {
        val normQuery = SearchTextNormalizer.normalizeForSearch(rawQuery)
        if (normQuery.length < 2) return emptyList()
        val rawTokens = SearchTextNormalizer.tokenizeRawNormalized(rawQuery)
            .filterNot { SearchTextNormalizer.isStopWord(it) }
        val subjectTokens = SearchTextNormalizer.filterGenericQueryModifiers(rawTokens)
        val subjectPhrase = subjectTokens.joinToString(" ").ifBlank { normQuery }
        val expanded = SearchTextNormalizer.expandMultilingualTokens(subjectTokens)

        val scored = ArrayList<Pair<QuranTopicProfile, Int>>()
        for (topic in topics) {
            var score = 0
            for (trig in topic.normalizedTriggers) {
                when {
                    normQuery == trig || subjectPhrase == trig -> score = maxOf(score, 100)
                    (normQuery.contains(trig) || subjectPhrase.contains(trig)) && trig.length >= 3 ->
                        score = maxOf(score, 90)
                    (trig.contains(normQuery) && normQuery.length >= 4) ||
                        (trig.contains(subjectPhrase) && subjectPhrase.length >= 3) ->
                        score = maxOf(score, 80)
                    subjectTokens.any { qt -> qt == trig } -> score = maxOf(score, 92)
                    expanded.any { ex -> ex == trig } -> score = maxOf(score, 84)
                    subjectTokens.any { qt ->
                        qt.length >= 4 && trig.length >= 4 &&
                            !trig.contains(' ') &&
                            SearchTextNormalizer.fuzzyTokenSimilarity(qt, trig) >= 0.78f
                    } -> score = maxOf(score, 72)
                }
            }
            if (score > 0) {
                scored.add(topic to score)
            }
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }
}
