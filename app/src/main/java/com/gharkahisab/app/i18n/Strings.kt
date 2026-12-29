package com.gharkahisab.app.i18n

data class LangOption(val code: String, val nativeName: String, val englishName: String)

data class HisabStrings(
    val appName: String,
    val chooseLanguage: String,
    val moreLanguages: String,
    val continueText: String,
    val nextServices: String,
    val startApp: String,
    val ledgerTitle: String,
    val ledgerSubtitle: String,
    val defaultRuleLabel: String,
    val pickServicesTitle: String,
    val tabToday: String,
    val tabDates: String,
    val tabHisab: String,
    val tabMore: String,
    val holiday: String,
    val runningTotal: String,
    val allDone: String,
    val pending: String,
    val done: String,
    val missed: String,
    val mark: String,
    val filterAll: String,
    val filterPending: String,
    val filterQty: String,
    val filterMonthly: String,
    val settleNow: String,
    val runningTab: String,
    val archiveTab: String,
    val settledBadge: String,
    val inProgressBadge: String,
    val includeToday: String,
    val excludeToday: String,
    val paymentMode: String,
    val attachProof: String,
    val confirmSettle: String,
    val reopen: String,
    val savePdf: String,
    val savePng: String,
    val undo: String,
    val call: String,
    val settings: String,
    val language: String,
    val theme: String,
    val appLock: String,
    val blurTransitions: String,
    val haptics: String,
    val sounds: String,
    val backupJson: String,
    val restoreJson: String,
    val reminderLabel: String,
    val budgetLabel: String,
    val warningTitle: String,
    val warningBody: String,
    val cancel: String,
    val enableAnyway: String,
    val privacyTitle: String,
    val privacyBody: String,
    val quickAction: String,
    val addOnDemand: String,
    val recordSettlement: String,
    val newService: String,
    val saveEntry: String,
    val close: String
)

object Strings {
    val supportedLanguages: List<LangOption> = listOf(
        LangOption("en", "English", "English"),
        LangOption("hi", "हिन्दी", "Hindi"),
        LangOption("mr", "मराठी", "Marathi"),
        LangOption("gu", "ગુજરાતી", "Gujarati"),
        LangOption("bn", "বাংলা", "Bengali"),
        LangOption("ta", "தமிழ்", "Tamil"),
        LangOption("te", "తెలుగు", "Telugu"),
        LangOption("kn", "ಕನ್ನಡ", "Kannada"),
        LangOption("ml", "മലയാളം", "Malayalam"),
        LangOption("pa", "ਪੰਜਾਬੀ", "Punjabi")
    )

    val En = HisabStrings(
        appName = "GharKaHisab", chooseLanguage = "Choose Language", moreLanguages = "More Languages",
        continueText = "Continue →", nextServices = "Next: Services →", startApp = "Start GharKaHisab →",
        ledgerTitle = "Your Ledger", ledgerSubtitle = "Printed neatly on PDF receipts you generate.",
        defaultRuleLabel = "Default Hisab Rule", pickServicesTitle = "Pick Daily Services",
        tabToday = "Today", tabDates = "Dates", tabHisab = "Hisab", tabMore = "More",
        holiday = "Holiday", runningTotal = "Running Total", allDone = "All Done",
        pending = "pending", done = "Done", missed = "Missed", mark = "Mark",
        filterAll = "All", filterPending = "Pending", filterQty = "Quantity", filterMonthly = "Monthly",
        settleNow = "Settle Now", runningTab = "Running", archiveTab = "Locked Archive",
        settledBadge = "SETTLED", inProgressBadge = "IN PROGRESS",
        includeToday = "Include today", excludeToday = "Up to yesterday",
        paymentMode = "Payment Mode", attachProof = "Attach Proof Photo (Offline)",
        confirmSettle = "Confirm & Start New Cycle", reopen = "Reopen",
        savePdf = "Share PDF", savePng = "Save PNG", undo = "Undo", call = "Call",
        settings = "Services & Settings", language = "Language", theme = "Appearance",
        appLock = "App Lock (PIN / Fingerprint)", blurTransitions = "Blur Transitions",
        haptics = "Haptic Feedback", sounds = "Subtle UI Sounds",
        backupJson = "Backup JSON", restoreJson = "Restore JSON",
        reminderLabel = "Daily Reminder", budgetLabel = "Monthly Budget",
        warningTitle = "Performance Notice",
        warningBody = "Blur transitions may lag on low-end devices. Enable anyway?",
        cancel = "Cancel", enableAnyway = "Enable Anyway",
        privacyTitle = "0 Internet Permission",
        privacyBody = "GharKaHisab stores everything strictly on your device. No login, no ads, no cloud.",
        quickAction = "Quick Action", addOnDemand = "Add On-Demand Entry",
        recordSettlement = "Record Settlement / Advance", newService = "New Household Service",
        saveEntry = "Save Entry", close = "Close"
    )

    val Hi = En.copy(
        chooseLanguage = "भाषा चुनें", moreLanguages = "अन्य भारतीय भाषाएँ",
        continueText = "आगे बढ़ें →", nextServices = "आगे: सर्विस चुनें →", startApp = "शुरू करें →",
        ledgerTitle = "घर का नाम", ledgerSubtitle = "यह नाम आपकी PDF रसीद पर छपेगा।",
        defaultRuleLabel = "हिसाब बंद करने का तरीका", pickServicesTitle = "रोज़ की सर्विस चुनें",
        tabToday = "आज", tabDates = "कैलेंडर", tabHisab = "हिसाब", tabMore = "सेटिंग्स",
        holiday = "छुट्टी", runningTotal = "चालू कुल हिसाब", allDone = "सब आया",
        pending = "बाक़ी", done = "आया", missed = "छूटा", mark = "डन",
        filterAll = "सभी", filterPending = "बाक़ी", filterQty = "मात्रा", filterMonthly = "मासिक",
        settleNow = "चुकता करें", runningTab = "जारी हिसाब", archiveTab = "लॉक रसीदें",
        settledBadge = "चुकता", inProgressBadge = "जारी",
        includeToday = "आज शामिल करें", excludeToday = "कल तक बंद करें",
        paymentMode = "पेमेंट तरीका", attachProof = "सबूत फ़ोटो जोड़ें (ऑफ़लाइन)",
        confirmSettle = "चुकता करें और नया शुरू", reopen = "दोबारा खोलें",
        savePdf = "PDF शेयर", savePng = "PNG सेव", undo = "वापस लें", call = "कॉल",
        settings = "सर्विस और सेटिंग्स", language = "भाषा", theme = "थीम",
        appLock = "ऐप लॉक (पिन / फ़िंगरप्रिंट)", blurTransitions = "ब्लर ट्रांज़िशन",
        haptics = "हैप्टिक वाइब्रेशन", sounds = "हल्की UI साउंड",
        backupJson = "JSON बैकअप", restoreJson = "JSON रीस्टोर",
        reminderLabel = "रोज़ का रिमाइंडर", budgetLabel = "मासिक बजट",
        warningTitle = "परफ़ॉर्मेंस चेतावनी",
        warningBody = "कमज़ोर या बजट फ़ोन पर ब्लर ट्रांज़िशन से ऐप धीमा हो सकता है। फिर भी चालू करें?",
        cancel = "रद्द करें", enableAnyway = "फिर भी चालू करें",
        privacyTitle = "0 इंटरनेट परमिशन",
        privacyBody = "पूरा हिसाब सिर्फ़ आपके फ़ोन पर सुरक्षित रहता है। कोई लॉगिन नहीं, कोई ऐड नहीं।",
        quickAction = "त्वरित एंट्री", addOnDemand = "ऑन-डिमांड एंट्री जोड़ें",
        recordSettlement = "चुकता / एडवांस दर्ज करें", newService = "नई सर्विस जोड़ें",
        saveEntry = "सेव करें", close = "बंद"
    )

    val Mr = En.copy(
        chooseLanguage = "भाषा निवडा", moreLanguages = "इतर भारतीय भाषा",
        continueText = "पुढे जा →", startApp = "सुरू करा →", tabToday = "आज", tabDates = "कॅलेंडर",
        tabHisab = "हिशोब", tabMore = "सेटिंग्ज", runningTotal = "चालू एकूण", allDone = "सर्व आले",
        done = "आले", missed = "चुकले", settleNow = "जमा करा", settledBadge = "पूर्ण",
        inProgressBadge = "सुरू", settings = "सेवा आणि सेटिंग्ज", language = "भाषा", undo = "मागे घ्या", cancel = "रद्द करा"
    )

    val Gu = En.copy(
        chooseLanguage = "ભાષા પસંદ કરો", moreLanguages = "અન્ય ભારતીય ભાષાઓ",
        continueText = "આગળ વધો →", startApp = "શરૂ કરો →", tabToday = "આજ", tabDates = "કેલેન્ડર",
        tabHisab = "હિસાબ", tabMore = "સેટિંગ્સ", runningTotal = "ચાલુ કુલ", allDone = "બધું આવ્યું",
        done = "આવ્યું", missed = "ચૂક્યું", settleNow = "ચૂકતે કરો", settledBadge = "પૂર્ણ",
        inProgressBadge = "ચાલુ", settings = "સેવાઓ અને સેટિંગ્સ", language = "ભાષા", undo = "પાછું લો", cancel = "રદ કરો"
    )

    val Bn = En.copy(
        chooseLanguage = "ভাষা বেছে নিন", moreLanguages = "অন্যান্য ভারতীয় ভাষা",
        continueText = "এগিয়ে যান →", startApp = "শুরু করুন →", tabToday = "আজ", tabDates = "ক্যালেন্ডার",
        tabHisab = "হিসাব", tabMore = "সেটিংস", runningTotal = "চলতি মোট", allDone = "সব এসেছে",
        done = "এসেছে", missed = "বাদ", settleNow = "পরিশোধ করুন", settledBadge = "পরিশোধিত",
        inProgressBadge = "চলছে", settings = "সার্ভিস ও সেটিংস", language = "ভাষা", undo = "ফিরিয়ে নিন", cancel = "বাতিল"
    )

    val Ta = En.copy(
        chooseLanguage = "மொழியைத் தேர்ந்தெடு", moreLanguages = "பிற இந்திய மொழிகள்",
        continueText = "தொடர்க →", startApp = "தொடங்கு →", tabToday = "இன்று", tabDates = "நாட்காட்டி",
        tabHisab = "கணக்கு", tabMore = "அமைப்புகள்", runningTotal = "மொத்தம்", allDone = "அனைத்தும்",
        done = "வந்தது", missed = "தவறியது", settleNow = "செட்டில்", settledBadge = "முடிந்தது",
        inProgressBadge = "நடக்கிறது", settings = "சேவைகள் & அமைப்புகள்", language = "மொழி", undo = "மீட்டமை", cancel = "ரத்து"
    )

    val Te = En.copy(
        chooseLanguage = "భాషను ఎంచుకోండి", moreLanguages = "ఇతర భారతీయ భాషలు",
        continueText = "కొనసాగండి →", startApp = "ప్రారంభించండి →", tabToday = "ఈరోజు", tabDates = "క్యాలెండర్",
        tabHisab = "లెక్క", tabMore = "సెట్టింగ్స్", runningTotal = "మొత్తం", allDone = "అన్నీ వచ్చాయి",
        done = "వచ్చింది", missed = "తప్పింది", settleNow = "చెల్లించండి", settledBadge = "చెల్లించబడింది",
        inProgressBadge = "కొనసాగుతోంది", settings = "సేవలు & సెట్టింగ్స్", language = "భాష", undo = "వెనక్కి", cancel = "రద్దు"
    )

    val Kn = En.copy(
        chooseLanguage = "ಭಾಷೆಯನ್ನು ಆಯ್ಕೆಮಾಡಿ", moreLanguages = "ಇತರ ಭಾರತೀಯ ಭಾಷೆಗಳು",
        continueText = "ಮುಂದುವರಿಸಿ →", startApp = "ಪ್ರಾರಂಭಿಸಿ →", tabToday = "ಇಂದು", tabDates = "ಕ್ಯಾಲೆಂಡರ್",
        tabHisab = "ಲೆಕ್ಕ", tabMore = "ಸೆಟ್ಟಿಂಗ್ಸ್", runningTotal = "ಒಟ್ಟು", allDone = "ಎಲ್ಲಾ ಬಂತು",
        done = "ಬಂತು", missed = "ತಪ್ಪಿತು", settleNow = "ಪಾವತಿಸಿ", settledBadge = "ಪಾವತಿಸಲಾಗಿದೆ",
        inProgressBadge = "ನಡೆಯುತ್ತಿದೆ", settings = "ಸೇವೆಗಳು & ಸೆಟ್ಟಿಂಗ್ಸ್", language = "ಭಾಷೆ", undo = "ಹಿಂತೆಗೆ", cancel = "ರದ್ದು"
    )

    val Ml = En.copy(
        chooseLanguage = "ഭാഷ തിരഞ്ഞെടുക്കുക", moreLanguages = "മറ്റ് ഇന്ത്യൻ ഭാഷകൾ",
        continueText = "തുടരുക →", startApp = "ആരംഭിക്കുക →", tabToday = "ഇന്ന്", tabDates = "കലണ്ടർ",
        tabHisab = "കണക്ക്", tabMore = "സെറ്റിംഗ്സ്", runningTotal = "ആകെ", allDone = "എല്ലാം ലഭിച്ചു",
        done = "ലഭിച്ചു", missed = "ഒഴിവായി", settleNow = "തീർക്കുക", settledBadge = "തീർത്തു",
        inProgressBadge = "തുടരുന്നു", settings = "സേവനങ്ങളും സെറ്റിംഗ്സും", language = "ഭാഷ", undo = "പഴയപടി", cancel = "റദ്ദാക്കുക"
    )

    val Pa = En.copy(
        chooseLanguage = "ਭਾਸ਼ਾ ਚੁਣੋ", moreLanguages = "ਹੋਰ ਭਾਰਤੀ ਭਾਸ਼ਾਵਾਂ",
        continueText = "ਅੱਗੇ ਵਧੋ →", startApp = "ਸ਼ੁਰੂ ਕਰੋ →", tabToday = "ਅੱਜ", tabDates = "ਕੈਲੰਡਰ",
        tabHisab = "ਹਿਸਾਬ", tabMore = "ਸੈਟਿੰਗਜ਼", runningTotal = "ਕੁੱਲ ਹਿਸਾਬ", allDone = "ਸਭ ਆਇਆ",
        done = "ਆਇਆ", missed = "ਛੁੱਟਿਆ", settleNow = "ਚੁਕਤਾ ਕਰੋ", settledBadge = "ਚੁਕਤਾ",
        inProgressBadge = "ਜਾਰੀ", settings = "ਸੇਵਾਵਾਂ ਅਤੇ ਸੈਟਿੰਗਜ਼", language = "ਭਾਸ਼ਾ", undo = "ਵਾਪਸ ਲਓ", cancel = "ਰੱਦ ਕਰੋ"
    )

    fun forCode(code: String): HisabStrings = when (code) {
        "hi" -> Hi; "mr" -> Mr; "gu" -> Gu; "bn" -> Bn; "ta" -> Ta
        "te" -> Te; "kn" -> Kn; "ml" -> Ml; "pa" -> Pa; else -> En
    }
}
