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
 * Verified 100% offline Quranic Historical, Prophetic, Nation & Thematic Knowledge Base.
 *
 * Strictly distinguishes direct explicit Quranic mentions (e.g., Firaun, Musa, Ibrahim, Saba,
 * Qaroon, Haman, Ashab-e-Kahf, Zulqarnain) from indirect / contextual / Tafseeri references
 * (e.g., Namrood in 2:258, Karbala & Imam Hussain AS in classical Shia Tafseer) — NEVER claiming
 * a name appears literally in the Quran when it does not.
 */
object QuranTopicKnowledgeBase {

    val topics: List<QuranTopicProfile> = listOf(
        QuranTopicProfile(
            id = "NAMROOD_NIMROD",
            titleEn = "Namrood (Nimrod) & Prophet Ibrahim (AS)",
            titleUr = "نمرود اور حضرت ابراہیمؑ کا مناظرہ",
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
                "namrood", "namrud", "nimrod", "nimrood", "namrod", "numrod",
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
                "saba", "sabaa", "sheba", "queen of sheba", "bilqis", "bilkees", "balqis", "hudhud",
                "سبا", "سبأ", "قوم سبا", "ملکہ سبا", "بلقیس", "سیل عرم"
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
                "musa", "moosa", "moses", "hazrat musa", "prophet musa", "kaleemullah", "kalimullah",
                "موسی", "موسى", "موسیٰ", "حضرت موسی", "کلیم اللہ"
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
            relatedTopics = listOf("Firaun", "Haman", "Qaroon", "Hazrat Ibrahim (AS)")
        ),
        QuranTopicProfile(
            id = "HAZRAT_IBRAHIM_AS",
            titleEn = "Prophet Ibrahim (AS) — Khalilullah",
            titleUr = "حضرت ابراہیمؑ (خلیل اللہ) — امامت، کعبہ اور توحید",
            titleAr = "النبي إبراهيم خليل الله عليه السلام",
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
                "ابراہیم", "ابراهيم", "حضرت ابراہیم", "خلیل اللہ"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(2, 124, true, "Allah tests Ibrahim (AS) and appoints him Imam for mankind; 'My covenant does not include wrongdoers'", "آیتِ امامت: امتحان کے بعد حضرت ابراہیمؑ کو انسانوں کا امام مقرر کرنا"),
                QuranTopicVerseRef(2, 127, true, "Prophet Ibrahim (AS) and Prophet Ismail (AS) raising the foundations of the Kaaba", "حضرت ابراہیمؑ اور اسماعیلؑ کا خانہ کعبہ کی بنیادیں بلند کرنا"),
                QuranTopicVerseRef(2, 258, true, "Prophet Ibrahim's (AS) rational debate with the arrogant king (Namrood)", "مغرور بادشاہ (نمرود) کے ساتھ حضرت ابراہیمؑ کا مناظرہ"),
                QuranTopicVerseRef(4, 125, true, "And Allah took Ibrahim (AS) as an intimate friend (Khalil)", "اور اللہ نے ابراہیمؑ کو اپنا خلیل (دوست) بنایا"),
                QuranTopicVerseRef(6, 76, true, "Ibrahim's (AS) argument against worshipping setting stars, moon, and sun", "ستارے، چاند اور سورج کے غروب سے توحید پر استدلال"),
                QuranTopicVerseRef(14, 37, true, "Ibrahim's (AS) heartfelt prayer for Makkah and his righteous descendants", "مکہ مکرمہ اور اپنی ذریت کے لیے حضرت ابراہیمؑ کی دعا"),
                QuranTopicVerseRef(21, 69, true, "Miracle of the fire becoming cool and peaceful for Ibrahim (AS)", "حضرت ابراہیمؑ پر آگ کا ٹھنڈا اور سلامتی والا ہو جانا"),
                QuranTopicVerseRef(37, 102, true, "The supreme test of sacrifice with Prophet Ismail (AS) and Zibh-e-Azeem (37:107)", "حضرت اسماعیلؑ کی قربانی کا امتحان اور ذبحِ عظیم")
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
            titleEn = "Zulqarnain (Dhul-Qarnayn) & The Barrier",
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
                "zulkarnain", "yajooj", "majooj", "gog", "magog",
                "ذوالقرنین", "ذو القرنين", "ذوالقرنين", "یاجوج ماجوج", "يأجوج ومأجوج"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(18, 83, true, "They ask you about Dhul-Qarnayn; say: 'I will recite to you an account of him'", "ذوالقرنین کے بارے میں سوال اور اللہ کا ان کا تذکرہ فرمانا"),
                QuranTopicVerseRef(18, 84, true, "Allah established him firmly on earth and gave him the means to everything", "اللہ نے انہیں زمین میں اقتدار اور ہر چیز کے اسباب عطا فرمائے"),
                QuranTopicVerseRef(18, 86, true, "His journey to the farthest West and his principle of justice", "مغرب کی انتہا تک سفر اور عدل و انصاف کا اصول"),
                QuranTopicVerseRef(18, 90, true, "His journey to the rising place of the sun in the East", "مشرق (طلوعِ آفتاب) کی جانب سفر"),
                QuranTopicVerseRef(18, 94, true, "People ask Dhul-Qarnayn for protection from Yajooj and Majooj", "مظلوم قوم کی یاجوج و ماجوج کے فساد سے حفاظت کی درخواست"),
                QuranTopicVerseRef(18, 96, true, "Constructing the fortified wall of iron blocks and molten copper", "لوہے کے ٹکڑوں اور پگھلے ہوئے تانبے سے مضبوط آہنی دیوار کی تعمیر"),
                QuranTopicVerseRef(18, 98, true, "Zulqarnain's humility: 'This is a mercy from my Lord'", "ذوالقرنین کا عاجزانہ قول: یہ میرے رب کی رحمت ہے")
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
                "shuhada e karbala", "karbala quran", "zibh e azeem", "nafs e mutmainnah",
                "کربلا", "كربلاء", "عاشورا", "عاشوراء", "امام حسین", "شہداء کربلا", "ذبح عظیم"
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
            triggers = setOf("yusuf", "yousuf", "yousaf", "joseph", "zulaikha", "yaqub", "یوسف", "حضرت یوسف", "احسن القصص"),
            primaryVerses = listOf(
                QuranTopicVerseRef(12, 3, true, "Allah reveals to the Prophet (SAW) the most beautiful of stories (Ahsan al-Qasas)", "احسن القصص کا آغاز"),
                QuranTopicVerseRef(12, 4, true, "Yusuf's (AS) dream of eleven stars, the sun, and the moon prostrating to him", "حضرت یوسفؑ کا گیارہ ستاروں، سورج اور چاند کا خواب"),
                QuranTopicVerseRef(12, 23, true, "Yusuf's (AS) steadfast chastity: 'I seek refuge in Allah!'", "حضرت یوسفؑ کی پاکدامنی اور «معاذ اللہ»"),
                QuranTopicVerseRef(12, 86, true, "Prophet Yaqub (AS): 'I complain of my grief and sorrow only to Allah'", "حضرت یعقوبؑ کا فرمان: میں اپنے غم و اندوہ کی شکایت صرف اللہ سے کرتا ہوں"),
                QuranTopicVerseRef(12, 92, true, "Yusuf (AS) forgives his brothers: 'No blame upon you today; may Allah forgive you'", "حضرت یوسفؑ کا اپنے بھائیوں کو معاف فرمانا")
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
            titleEn = "Prophet Nuh (AS) & The Great Ark",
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
            triggers = setOf("nuh", "nooh", "noah", "ark", "flood", "kashti e nuh", "نوح", "حضرت نوح", "طوفان نوح", "کشتی نوح"),
            primaryVerses = listOf(
                QuranTopicVerseRef(11, 37, true, "Allah commands Nuh (AS): 'Construct the Ark under Our watchful eye and inspiration'", "حکمِ الٰہی: ہماری نگرانی اور وحی کے مطابق کشتی بناؤ"),
                QuranTopicVerseRef(11, 41, true, "'Embark therein; in the name of Allah is its course and its anchorage'", "کشتی میں سوار ہو جاؤ، اللہ ہی کے نام سے اس کا چلنا اور ٹھہرنا ہے"),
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
                QuranTopicVerseRef(4, 157, true, "Clarification that Isa (AS) was neither slain nor crucified, but raised by Allah", "حضرت عیسیٰؑ کو قتل و صلیب نہ کیے جانے اور اللہ کی طرف اٹھائے جانے کا بیان")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Hazrat Musa (AS)", "Mubahala")
        ),
        QuranTopicProfile(
            id = "ASHAB_E_FEEL",
            titleEn = "Ashab-e-Feel (People of the Elephant) & Year of the Prophet's Birth",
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
            triggers = setOf("ashab e feel", "ashab-e-feel", "abraha", "ababil", "elephant", "feel", "اصحاب فیل", "اصحاب الفيل", "ابرہہ", "ابابیل"),
            primaryVerses = listOf(
                QuranTopicVerseRef(105, 1, true, "Have you not seen how your Lord dealt with the Companions of the Elephant?", "کیا آپ نے نہیں دیکھا کہ آپ کے رب نے اصحابِ فیل کے ساتھ کیا کیا؟"),
                QuranTopicVerseRef(105, 3, true, "Allah sent against them flocks of birds (Tayran Ababil)", "ان پر پرندوں کے جھنڈ (ابابیل) بھیجے"),
                QuranTopicVerseRef(105, 4, true, "Pelting them with stones of hard-baked clay (Sijjeel)", "جو ان پر پکی ہوئی مٹی کے کنکر برساتے تھے"),
                QuranTopicVerseRef(105, 5, true, "Turning the invading army like devoured straw", "پس انہیں کھائے ہوئے بھوسے کی مانند کر دیا")
            ),
            relatedTopics = listOf("Hazrat Ibrahim (AS)", "Saba", "Ashab-e-Kahf")
        ),
        QuranTopicProfile(
            id = "GHADIR_WILAYAH_MUBAHALA",
            titleEn = "Ghadir Khumm, Wilayah & Mubahala in the Quran",
            titleUr = "غدیرِ خم، آیتِ ولایت اور مباہلہ — قرآنی آیات",
            titleAr = "الغدير والولاية والمباهلة في القرآن",
            kind = TopicSectionKind.AHLUL_BAYT_THEMATIC,
            isExplicitlyNamedInQuran = false,
            mentionClarityEn = "Classical Tafseeri Reference — While the place names 'Ghadir' and 'Mubahala' are historical terms, authentic Shia & classical Tafseer directly link verses 5:67 (Tableegh), 5:3 (Ikmal-e-Deen), 5:55 (Wilayah), and 3:61 (Mubahala) to these historic events.",
            mentionClarityUr = "تفسیری حوالہ — مستند تفاسیر و روایات کے مطابق آیتِ تبلیغ (۵:۶۷)، آیتِ اکمالِ دین (۵:۳)، آیتِ ولایت (۵:۵۵) اور آیتِ مباہلہ (۳:۶۱) غدیر، ولایتِ امیرالمومنینؑ اور واقعہ مباہلہ کے موقع پر نازل ہوئیں۔",
            summaryEn = "Key verses establishing the spiritual guardianship (Wilayah) and high rank of Imam Ali (AS) and the Ahlul Bayt (AS): Ayat al-Tableegh (5:67), Perfection of Religion at Ghadir (5:3), Ayat al-Wilayah when Imam Ali (AS) gave his ring in Ruku (5:55), and Ayat al-Mubahala with the Christians of Najran (3:61).",
            summaryUr = "ولایتِ امیرالمومنینؑ اور فضیلتِ اہلِ بیتؑ سے متعلق بنیادی قرآنی آیات: آیتِ تبلیغ (۵:۶۷)، آیتِ اکمالِ دین (۵:۳)، حالتِ رکوع میں انگوٹھی صدقہ دینے پر آیتِ ولایت (۵:۵۵)، اور نجران کے عیسائیوں سے آیتِ مباہلہ (۳:۶۱)۔",
            tafseerSummaryEn = "Tafseer Al-Mizan and Tafseer-e-Namoona document extensive mutawatir narrations connecting 5:55 to Imam Ali (AS) and 3:61 to the Panjatan Pak (Prophet Muhammad SAW, Imam Ali, Bibi Fatima, Imam Hasan, and Imam Hussain AS).",
            tafseerSummaryUr = "تفسیر المیزان اور تفسیر نمونہ میں متواتر روایات کے ساتھ آیتِ ولایت (۵:۵۵) اور پنجتن پاکؑ کی شمولیت میں آیتِ مباہلہ (۳:۶۱) کی تفصیل بیان ہے۔",
            triggers = setOf(
                "ghadir", "ghadeer", "wilayah", "wilayat", "mubahala", "mubahila", "panjatan", "tatheer", "ahlul bayt",
                "غدیر", "غدير", "ولایت", "ولايت", "مباہلہ", "مباهله", "تطہیر", "پنجتن", "اہل بیت"
            ),
            primaryVerses = listOf(
                QuranTopicVerseRef(5, 67, false, "Ayat al-Tableegh — Command to deliver the decisive message at Ghadir Khumm", "آیتِ تبلیغ: غدیرِ خم کے موقع پر پیغامِ ولایت پہنچانے کا حکم"),
                QuranTopicVerseRef(5, 3, false, "Ayat al-Ikmal — 'Today I have perfected for you your religion and completed My favor'", "آیتِ اکمالِ دین: آج میں نے تمہارا دین کامل کر دیا"),
                QuranTopicVerseRef(5, 55, false, "Ayat al-Wilayah — Guardian is Allah, His Messenger, and those who give zakat while bowing in Ruku", "آیتِ ولایت: حالتِ رکوع میں زکوٰۃ (انگوٹھی) دینے والے ولیِ امر"),
                QuranTopicVerseRef(3, 61, false, "Ayat al-Mubahala — 'Our sons, our women, and ourselves' (Panjatan Pak AS)", "آیتِ مباہلہ: پنجتن پاکؑ کے ساتھ نجران کے وفد سے مباہلہ"),
                QuranTopicVerseRef(33, 33, false, "Ayat al-Tat'heer — Complete purification of the Ahlul Bayt (AS)", "آیتِ تطہیر: اہلِ بیتؑ سے ہر رجس کو دور رکھنے کا ارادہِ الٰہی")
            ),
            relatedTopics = listOf("Karbala", "Hazrat Ibrahim (AS)", "Hazrat Isa (AS)")
        )
    )

    /**
     * Matches one or more offline Quranic topic profiles against the user's multilingual query
     * using normalized phrase containment, token matching, and fuzzy phonetic similarity.
     */
    fun matchTopics(rawQuery: String): List<QuranTopicProfile> {
        val normQuery = SearchTextNormalizer.normalizeForSearch(rawQuery)
        if (normQuery.length < 2) return emptyList()
        val queryTokens = SearchTextNormalizer.tokenizeRawNormalized(rawQuery)
            .filterNot { SearchTextNormalizer.isStopWord(it) }
        val expanded = SearchTextNormalizer.expandMultilingualTokens(queryTokens)

        val scored = ArrayList<Pair<QuranTopicProfile, Int>>()
        for (topic in topics) {
            var score = 0
            for (trig in topic.normalizedTriggers) {
                when {
                    normQuery == trig -> score = maxOf(score, 100)
                    normQuery.contains(trig) && trig.length >= 3 -> score = maxOf(score, 85)
                    trig.contains(normQuery) && normQuery.length >= 4 -> score = maxOf(score, 75)
                    queryTokens.any { qt -> qt == trig } -> score = maxOf(score, 90)
                    expanded.any { ex -> ex == trig } -> score = maxOf(score, 82)
                    queryTokens.any { qt ->
                        qt.length >= 4 && trig.length >= 4 &&
                            !trig.contains(' ') &&
                            SearchTextNormalizer.fuzzyTokenSimilarity(qt, trig) >= 0.78f
                    } -> score = maxOf(score, 70)
                }
            }
            if (score > 0) {
                scored.add(topic to score)
            }
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }
}
