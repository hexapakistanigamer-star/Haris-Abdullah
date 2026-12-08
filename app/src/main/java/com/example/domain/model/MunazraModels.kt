package com.example.domain.model

enum class DebateMode(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val instructionDirective: String
) {
    ACADEMIC(
        displayName = "Academic Munazra",
        shortLabel = "Academic",
        description = "Balanced logical rebuttal with Quran, Sahih Hadith, and historical context.",
        instructionDirective = "Adopt a comprehensive Academic Munazra style: present a clear premise, cite primary Quranic and Sahih Hadith references, analyze historical context objectively, and conclude with a unifying synthesis."
    ),
    CROSS_EXAM(
        displayName = "Cross-Examination",
        shortLabel = "Cross-Exam",
        description = "Direct counter-arguments addressing sectarian (firqa) objections point by point.",
        instructionDirective = "Adopt a sharp Cross-Examination Munazra style: isolate the logical fallacy or selective citation in the objection, test it against mutually accepted primary texts, ask incisive scholarly counter-questions, and dismantle the claim calmly."
    ),
    SOURCE_AUDIT(
        displayName = "Sanad & Matn Audit",
        shortLabel = "Sanad Audit",
        description = "Rigorous scrutiny of chains of narration (Isnad) vs. unverified Tarikh tales.",
        instructionDirective = "Focus heavily on Ulum al-Hadith (Sanad and Matn criticism): verify whether cited reports appear in Sahih al-Bukhari/Muslim vs. ungraded chronicles like Tabari, identify weak or fabricated narrators where relevant, and establish the authentic historical record."
    )
}

enum class DebateLanguage(
    val displayName: String,
    val shortLabel: String,
    val instructionDirective: String
) {
    ENGLISH(
        displayName = "English",
        shortLabel = "English",
        instructionDirective = "Respond in clear, scholarly English while including standard Islamic Arabic terminology (e.g., Isnad, Matn, Sahih, Khulfa-e-Rashedeen, RadiAllahu Anhum) where appropriate."
    ),
    ROMAN_URDU(
        displayName = "Roman Urdu",
        shortLabel = "Roman Urdu",
        instructionDirective = "Respond in crisp, articulate Roman Urdu (similar to South Asian scholarly research lectures) while keeping Quranic Surah/Ayah numbers and Hadith book citations accurate and easy to verify."
    ),
    BILINGUAL(
        displayName = "Urdu + English Mix",
        shortLabel = "Bilingual",
        instructionDirective = "Respond in clear English enriched with key Urdu/Arabic scholarly expressions and transliterations so readers from South Asian and international academic backgrounds follow effortlessly."
    )
}

data class MunazraTopic(
    val id: String,
    val title: String,
    val caliphOrFocus: String,
    val summary: String,
    val openingPrompt: String
)

data class PrimarySourceEntry(
    val id: String,
    val caliphName: String,
    val title: String,
    val sourceCitation: String,
    val keyPoint: String,
    val debatePrompt: String
)

object CuratedMunazraData {
    val topics = listOf(
        MunazraTopic(
            id = "abu_bakr_saqifa_fadak",
            title = "Khilafat of Hazrat Abu Bakr (RA)",
            caliphOrFocus = "Abu Bakr Siddiq (RA)",
            summary = "Saqifa Bani Sa'ida consensus, compilation of the Quran, & the primary-source context of Fadak.",
            openingPrompt = "Present an objective, primary-source defense of Hazrat Abu Bakr Siddiq (RA) regarding the legitimacy of his Khilafat at Saqifa Bani Sa'ida, his leadership during the Ridda Wars, and the authentic Hadith context behind the Fadak inheritance discussion."
        ),
        MunazraTopic(
            id = "umar_justice_shura",
            title = "Governance of Hazrat Umar (RA)",
            caliphOrFocus = "Umar Farooq (RA)",
            summary = "Institutional justice, Quranic consultation (Shura), & refuting fabricated polemics.",
            openingPrompt = "Analyze and defend the Khilafat and personal integrity of Hazrat Umar ibn al-Khattab (RA) using Sahih Bukhari, Sahih Muslim, and historical context—specifically addressing common sectarian misconceptions about his relationship with the Ahl al-Bayt."
        ),
        MunazraTopic(
            id = "uthman_mushaf_fitna",
            title = "Integrity of Hazrat Uthman (RA)",
            caliphOrFocus = "Uthman Ghani (RA)",
            summary = "Standardizing the Mushaf, addressing administrative allegations, & the tragedy of his siege.",
            openingPrompt = "Defend Hazrat Uthman ibn Affan (RA) with historical rigor regarding the standardization of the Quranic Mushaf, the political propaganda spread by insurgents during the first Fitna, and how Hazrat Ali (RA) and the Sahaba supported him."
        ),
        MunazraTopic(
            id = "ali_siffin_khawarij",
            title = "Wisdom of Hazrat Ali (RA)",
            caliphOrFocus = "Ali al-Murtaza (RA)",
            summary = "Legitimate Khilafat, battles of Jamal & Siffin, & refuting Khawarij & Ghulat extremism.",
            openingPrompt = "Provide a balanced scholarly defense of Hazrat Ali ibn Abi Talib (RA) regarding his rightful Khilafat, his restraint during Jamal and Siffin, his decisive refutation of the Khawarij at Nahrawan, and why Ahl al-Sunnah uphold his towering status."
        ),
        MunazraTopic(
            id = "firqa_unity_kitabi",
            title = "Firqa Polemics vs. Quran & Sunnah",
            caliphOrFocus = "Sectarian Reconciliation",
            summary = "Resolving Sunni-Shia & intra-Sunni disputes using shared authentic texts without takfir.",
            openingPrompt = "Using a logical, non-sectarian Kitabi approach, explain how Muslims can honor all four Khulfa-e-Rashedeen and the Ahl al-Bayt together, while exposing how fabricated historical tales fuel modern firqa divisions."
        ),
        MunazraTopic(
            id = "tarikh_vs_sahih_isnad",
            title = "Tarikh Reports vs. Sahih Hadith",
            caliphOrFocus = "Methodology (Usul)",
            summary = "Why Tarikh al-Tabari's raw chains cannot override Sahih Bukhari & Muslim in debates.",
            openingPrompt = "Explain the scholarly methodology for evaluating Islamic history: why historians like Imam al-Tabari preserved ungraded chains (like Abu Mikhnaf or Sayf ibn Umar) for record-keeping, and how Muhadditheen filter truth from fabrication when defending the Khulfa-e-Rashedeen."
        )
    )

    val primarySources = listOf(
        PrimarySourceEntry(
            id = "src_quran_tawbah",
            caliphName = "Abu Bakr Siddiq (RA)",
            title = "The Companion in the Cave (Thawr)",
            sourceCitation = "Surah At-Tawbah (9:40) & Sahih al-Bukhari 3653",
            keyPoint = "The Quran explicitly designates Hazrat Abu Bakr (RA) as the Prophet's companion ('Sahibihi') to whom Allah sent down tranquility during the Hijrah.",
            debatePrompt = "Explain the exegetical and historical significance of Surah At-Tawbah (9:40) and Sahih al-Bukhari 3653 in establishing Hazrat Abu Bakr Siddiq's (RA) unmatched companionship."
        ),
        PrimarySourceEntry(
            id = "src_bukhari_umar",
            caliphName = "Umar Farooq (RA)",
            title = "Mutual Love Between Umar (RA) & Ahl al-Bayt",
            sourceCitation = "Sahih al-Bukhari 3679, 3689 & Classical Lineage Records",
            keyPoint = "Authentic narrations confirm the Prophet's testimony to Umar's (RA) discernment, and classical sources document his marriage alliance and mutual respect with Hazrat Ali (RA).",
            debatePrompt = "Examine the authentic Hadith and historical documentation showing the mutual trust and cooperation between Hazrat Umar Farooq (RA) and Hazrat Ali (RA)."
        ),
        PrimarySourceEntry(
            id = "src_bukhari_uthman",
            caliphName = "Uthman Ghani (RA)",
            title = "Preservation of the Single Mushaf",
            sourceCitation = "Sahih al-Bukhari 4987 & Musnad Ahmad",
            keyPoint = "Under committee oversight led by Zayd ibn Thabit (RA) with full approval of the Sahaba including Hazrat Ali (RA), Hazrat Uthman (RA) unified the Ummah on one authoritative Quranic script.",
            debatePrompt = "Defend Hazrat Uthman Ghani's (RA) compilation and distribution of the standardized Mushaf using Sahih al-Bukhari 4987 and the consensus of the Sahaba."
        ),
        PrimarySourceEntry(
            id = "src_muslim_ali",
            caliphName = "Ali al-Murtaza (RA)",
            title = "Rightful Caliph & Defender Against Extremism",
            sourceCitation = "Sahih Muslim 2404 & Sahih al-Bukhari 3706",
            keyPoint = "The Prophet (SAW) declared Hazrat Ali's (RA) status akin to Harun (AS) to Musa (AS), and authentic reports establish his Haq against both Khawarij rebels and political opponents.",
            debatePrompt = "Analyze Sahih Muslim 2404 and Sahih al-Bukhari 3706 to show how authentic Sunni primary sources affirm Hazrat Ali's (RA) honor and legitimate Khilafat without sectarian distortion."
        ),
        PrimarySourceEntry(
            id = "src_quran_fath",
            caliphName = "All Khulfa-e-Rashedeen",
            title = "Quranic Testimony to the Muhajireen & Ansar",
            sourceCitation = "Surah Al-Fath (48:18, 48:29) & Surah Al-Hashr (59:8-10)",
            keyPoint = "Allah declares His pleasure with the sincere believers under the tree (Bay'at al-Ridwan) and commands later generations to pray for forgiveness for those who preceded them in faith.",
            debatePrompt = "Explain how Surah Al-Fath (48:18, 48:29) and Surah Al-Hashr (59:10) establish the Quranic benchmark for respecting all four Khulfa-e-Rashedeen and early Sahaba."
        )
    )
}
