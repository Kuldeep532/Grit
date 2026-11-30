/*
 * Copyright (C) 2026 Kuldeep Digital Services
 * Licensed under the GNU General Public License v3.0.
 */
package com.shub39.grit.shared.ui.assistant

data class AssistantSource(
    val name: String,
    val url: String,
    val description: String,
)

data class AssistantAnswer(
    val text: String,
    val matched: Boolean,
    val sourceNames: List<String>,
)

object LocalAssistantLibrary {
    val sources = listOf(
        AssistantSource("India.gov.in", "https://www.india.gov.in/", "Official Government of India information"),
        AssistantSource("MyGov India", "https://www.mygov.in/", "Government initiatives and public information"),
        AssistantSource("World Health Organization", "https://www.who.int/", "International public-health guidance"),
        AssistantSource("NHS", "https://www.nhs.uk/", "Health information and practical guidance"),
        AssistantSource("CDC", "https://www.cdc.gov/", "Public-health and prevention information"),
        AssistantSource("MedlinePlus", "https://medlineplus.gov/", "Medical information from the US National Library of Medicine"),
        AssistantSource("Mayo Clinic", "https://www.mayoclinic.org/", "Health topics and patient education"),
        AssistantSource("Encyclopaedia Britannica", "https://www.britannica.com/", "General reference and factual background"),
        AssistantSource("NASA", "https://www.nasa.gov/", "Space and science information"),
        AssistantSource("Khan Academy", "https://www.khanacademy.org/", "Free educational lessons"),
        AssistantSource("OpenStax", "https://openstax.org/", "Free, openly licensed textbooks"),
        AssistantSource("MIT OpenCourseWare", "https://ocw.mit.edu/", "Open university course materials"),
        AssistantSource("Stanford Encyclopedia of Philosophy", "https://plato.stanford.edu/", "Expert-written philosophy reference"),
        AssistantSource("Reserve Bank of India", "https://www.rbi.org.in/", "Official banking and monetary information"),
        AssistantSource("NITI Aayog", "https://www.niti.gov.in/", "Indian public policy and development information"),
    )

    private data class Entry(
        val keywords: List<String>,
        val english: String,
        val hindi: String,
        val sourceNames: List<String>,
    )

    private val entries = listOf(
        Entry(listOf("habit", "routine", "आदत", "दिनचर्या"), "A habit becomes easier when it is attached to a clear cue and kept small. Choose one action, connect it to something you already do, and repeat it consistently. Track completion without expecting perfection.", "आदत बनाना आसान होता है जब उसे किसी तय समय या पहले से मौजूद काम से जोड़ दिया जाए। एक छोटा काम चुनें, उसे रोज़ दोहराएँ और पूरा होने का रिकॉर्ड रखें। बीच में एक दिन छूट जाए तो दोबारा शुरू करें।", listOf("Khan Academy", "NHS")),
        Entry(listOf("focus", "concentration", "ध्यान", "एकाग्रता"), "Make the next task specific, remove one major distraction, and work for a short focused period. Take a brief break, then decide whether to continue. A clear next step is usually more useful than trying to force concentration.", "अगला काम बिल्कुल स्पष्ट रखें, एक बड़ी बाधा हटाएँ और थोड़े समय तक उसी काम पर ध्यान दें। फिर छोटा विराम लें और तय करें कि आगे जारी रखना है या नहीं।", listOf("NHS", "Khan Academy")),
        Entry(listOf("goal", "target", "लक्ष्य", "मकसद"), "Turn the goal into a result you can observe. Break it into small actions, give each action a realistic time, and review progress regularly. Adjust the plan when circumstances change instead of abandoning the goal.", "लक्ष्य को छोटे और मापे जा सकने वाले कामों में बाँटें। हर काम के लिए वास्तविक समय तय करें और नियमित रूप से प्रगति देखें। परिस्थिति बदलने पर योजना बदलें, लक्ष्य छोड़ें नहीं।", listOf("Khan Academy", "MIT OpenCourseWare")),
        Entry(listOf("time management", "manage time", "समय प्रबंधन", "समय कैसे"), "List what needs attention, choose the most important task, and reserve a realistic time block for it. Leave space for breaks and unexpected work. A short daily review helps keep the plan practical.", "ज़रूरी कामों की सूची बनाएँ, सबसे महत्वपूर्ण काम पहले चुनें और उसके लिए वास्तविक समय रखें। विराम और अचानक आने वाले कामों के लिए भी समय छोड़ें। दिन के अंत में छोटी समीक्षा करें।", listOf("Khan Academy", "MIT OpenCourseWare")),
        Entry(listOf("sleep", "नींद", "सोना"), "A regular sleep and wake time, a calm wind-down routine, and a comfortable dark environment can support better sleep. Reduce stimulating activities close to bedtime. Persistent or severe sleep problems should be discussed with a qualified health professional.", "रोज़ लगभग एक ही समय पर सोना और उठना, सोने से पहले शांत दिनचर्या रखना और कमरे को आरामदायक बनाना मददगार हो सकता है। लगातार नींद की परेशानी हो तो स्वास्थ्य विशेषज्ञ से बात करें।", listOf("WHO", "NHS", "MedlinePlus")),
        Entry(listOf("stress", "तनाव", "चिंता", "pressure"), "Pause and name what is causing the pressure. Try slow comfortable breathing, break the problem into manageable steps, and speak with someone you trust. If distress is intense, persistent, or affects daily life, seek professional support.", "थोड़ा रुककर समझें कि तनाव किस वजह से है। आराम से धीमी साँस लें, समस्या को छोटे हिस्सों में बाँटें और भरोसेमंद व्यक्ति से बात करें। परेशानी लगातार बनी रहे या रोज़मर्रा के जीवन को प्रभावित करे तो विशेषज्ञ की मदद लें।", listOf("WHO", "NHS", "MedlinePlus")),
        Entry(listOf("meditation", "ध्यान", "mindfulness"), "Start with a comfortable posture and a short period of attention on your breathing or another simple anchor. When the mind wanders, gently return to the anchor. There is no need to judge the session as good or bad.", "आरामदायक स्थिति में बैठें और कुछ समय तक साँस या किसी सरल विषय पर ध्यान रखें। मन भटके तो बिना खुद को दोष दिए ध्यान वापस ले आएँ। ध्यान के अभ्यास को अच्छा या बुरा ठहराने की ज़रूरत नहीं है।", listOf("WHO", "NHS")),
        Entry(listOf("exercise", "physical activity", "व्यायाम", "कसरत"), "Choose an activity that suits your current ability and begin gradually. Regular movement can include walking, cycling, stretching, or other enjoyable activities. Increase effort slowly and seek medical advice if you have a health concern or symptoms.", "अपनी क्षमता के अनुसार गतिविधि चुनें और धीरे-धीरे शुरुआत करें। चलना, साइकिल चलाना और हल्का स्ट्रेच करना भी गतिविधि हो सकती है। परेशानी या स्वास्थ्य संबंधी चिंता हो तो डॉक्टर से सलाह लें।", listOf("WHO", "CDC", "NHS")),
        Entry(listOf("water", "hydration", "पानी", "जल"), "Fluid needs vary with activity, weather, age, and health. Drink regularly and pay attention to thirst and your body's needs. People with medical conditions that affect fluid intake should follow their clinician's advice.", "पानी की ज़रूरत मौसम, गतिविधि, उम्र और स्वास्थ्य के अनुसार बदलती है। नियमित रूप से पानी पिएँ और शरीर की ज़रूरत पर ध्यान दें। यदि डॉक्टर ने तरल पदार्थ सीमित करने को कहा है तो उनकी सलाह मानें।", listOf("NHS", "MedlinePlus")),
        Entry(listOf("learn", "study", "पढ़ाई", "सीखना", "याद"), "Study in short sessions, retrieve information from memory instead of only rereading, and revisit the material after increasing intervals. Explain the idea in your own words and practise with examples.", "छोटे सत्रों में पढ़ें, केवल दोबारा पढ़ने के बजाय याद करके बताने की कोशिश करें और कुछ अंतराल के बाद विषय दोहराएँ। किसी विचार को अपने शब्दों में समझाना भी उपयोगी अभ्यास है।", listOf("Khan Academy", "OpenStax", "MIT OpenCourseWare")),
        Entry(listOf("motivation", "प्रेरणा", "मन नहीं"), "Motivation often follows action rather than appearing first. Make the starting step very small, prepare what you need in advance, and notice progress. On difficult days, aim for a manageable version of the task.", "कई बार प्रेरणा काम शुरू करने के बाद आती है। शुरुआत बहुत छोटी रखें, ज़रूरी चीज़ें पहले तैयार करें और प्रगति पर ध्यान दें। कठिन दिन में काम का छोटा रूप पूरा करना भी ठीक है।", listOf("Khan Academy", "NHS")),
        Entry(listOf("break", "rest", "विराम", "आराम"), "A useful break gives your attention a chance to recover. Step away from the task, change posture, stretch gently, or rest your eyes. Choose a break length that helps you return without losing the thread of the task.", "अच्छा विराम ध्यान को फिर से तैयार होने का अवसर देता है। काम से थोड़ी देर हटें, शरीर की स्थिति बदलें, हल्का स्ट्रेच करें या आँखों को आराम दें।", listOf("NHS", "CDC")),
        Entry(listOf("budget", "saving", "बचत", "बजट", "पैसा"), "Start by recording income and essential expenses. Set a realistic limit for flexible spending, plan for upcoming bills, and build savings gradually if possible. For banking rules, rates, or regulated financial products, check official RBI information.", "आय और ज़रूरी खर्च लिखकर शुरुआत करें। बाकी खर्चों की सीमा तय करें, आने वाले बिलों की योजना बनाएँ और संभव हो तो धीरे-धीरे बचत करें। बैंकिंग नियमों और वित्तीय उत्पादों की जानकारी RBI की आधिकारिक वेबसाइट से जाँचें।", listOf("Reserve Bank of India", "India.gov.in")),
        Entry(listOf("space", "planet", "nasa", "अंतरिक्ष", "ग्रह"), "For reliable space-science information, start with mission pages, images, and explainers published by NASA. Check the publication date and distinguish confirmed observations from mission plans or scientific hypotheses.", "अंतरिक्ष विज्ञान की विश्वसनीय जानकारी के लिए NASA के मिशन पेज और वैज्ञानिक लेख देखें। प्रकाशन की तारीख जाँचें और प्रमाणित खोजों को भविष्य की योजनाओं या वैज्ञानिक अनुमानों से अलग समझें।", listOf("NASA", "Encyclopaedia Britannica")),
        Entry(listOf("science", "विज्ञान", "experiment", "प्रयोग"), "A good scientific explanation separates observation, evidence, and interpretation. Look for repeatable methods, clear measurements, and independent confirmation. Educational references such as OpenStax and Britannica can help build background knowledge.", "अच्छी वैज्ञानिक व्याख्या में अवलोकन, प्रमाण और निष्कर्ष अलग-अलग होते हैं। दोहराए जा सकने वाले तरीके, स्पष्ट माप और स्वतंत्र पुष्टि देखें।", listOf("OpenStax", "Encyclopaedia Britannica", "NASA")),
        Entry(listOf("philosophy", "ethics", "दर्शन", "नैतिकता"), "A useful way to explore a philosophical question is to define its key terms, identify the assumptions behind each view, and compare the strongest arguments on both sides. The Stanford Encyclopedia of Philosophy provides expert-written topic introductions.", "दार्शनिक प्रश्न को समझने के लिए पहले मुख्य शब्दों का अर्थ स्पष्ट करें, अलग-अलग विचारों की मान्यताएँ पहचानें और दोनों पक्षों के मजबूत तर्कों की तुलना करें।", listOf("Stanford Encyclopedia of Philosophy", "Encyclopaedia Britannica")),
    )

    fun answer(question: String, variation: Int = 0): AssistantAnswer {
        val cleaned = question.trim()
        val hindi = cleaned.any { it in '\u0900'..'\u097F' }
        val normalized = cleaned.lowercase()
        val ranked = entries.map { entry ->
            val score = entry.keywords.sumOf { keyword ->
                when {
                    normalized.contains(keyword.lowercase()) -> 3
                    keyword.lowercase().split(' ').any { token -> token.length > 2 && normalized.split(Regex("[^\\p{L}\\p{N}]+")).contains(token) } -> 1
                    else -> 0
                }
            }
            entry to score
        }.maxByOrNull { it.second }

        val match = ranked?.takeIf { it.second > 0 }?.first
        if (match == null) {
            val text = if (hindi) {
                "इस सवाल का भरोसेमंद जवाब मेरी ऑफलाइन लाइब्रेरी में अभी उपलब्ध नहीं है। मैं अनुमान लगाकर गलत जानकारी नहीं देना चाहता। नीचे दिए गए विश्वसनीय संदर्भों में संबंधित विषय खोजें। इंटरनेट उपलब्ध होने पर वेबसाइट खोलकर जानकारी जाँच सकते हैं।"
            } else {
                "I could not find a reliable answer for this question in the offline library yet. I will not invent facts. Use the trusted reference websites below to look up the topic and verify current information."
            }
            return AssistantAnswer(text, false, sources.take(8).map { it.name })
        }

        val introductionsEnglish = listOf("Here is a practical answer:", "A useful way to look at it is this:", "Based on the local knowledge library:")
        val conclusionsEnglish = listOf("Keep the first step realistic and review what works for you.", "Start small, then adjust the approach as you learn.", "Use this as general guidance and check the linked references for more detail.")
        val introductionsHindi = listOf("इसका व्यावहारिक जवाब है:", "इसे इस तरह समझ सकते हैं:", "लोकल जानकारी के आधार पर:")
        val conclusionsHindi = listOf("शुरुआत छोटे कदम से करें और अपने अनुभव के अनुसार बदलाव करें।", "पहले आसान तरीका अपनाएँ, फिर ज़रूरत के अनुसार आगे बढ़ें।", "अधिक जानकारी के लिए दिए गए संदर्भ भी देख सकते हैं।")
        val index = ((cleaned.hashCode().toLong() + variation) % 3).let { if (it < 0) (it + 3).toInt() else it.toInt() }
        val answerText = if (hindi) {
            "${introductionsHindi[index]}\n\n${match.hindi}\n\n${conclusionsHindi[index]}"
        } else {
            "${introductionsEnglish[index]}\n\n${match.english}\n\n${conclusionsEnglish[index]}"
        }
        return AssistantAnswer(answerText, true, match.sourceNames)
    }
}
