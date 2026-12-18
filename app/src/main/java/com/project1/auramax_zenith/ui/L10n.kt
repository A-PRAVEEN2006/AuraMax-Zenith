package com.project1.auramax_zenith.ui

import com.project1.auramax_zenith.viewmodel.Language

object L10n {
    fun get(key: String, lang: Language): String {
        return when (lang) {
            Language.EN -> english[key] ?: key
            Language.HI -> hindi[key] ?: english[key] ?: key
            Language.BN -> bengali[key] ?: english[key] ?: key
            Language.MR -> marathi[key] ?: english[key] ?: key
            Language.TE -> telugu[key] ?: english[key] ?: key
            Language.TA -> tamil[key] ?: english[key] ?: key
        }
    }

    private val english = mapOf(
        "scan" to "SCAN",
        "transform" to "TRANSFORM",
        "jawline" to "JAWLINE",
        "cheekbones" to "CHEEKBONES",
        "masculinity" to "MASCULINITY",
        "beauty" to "BEAUTY",
        "potential" to "POTENTIAL",
        "skin_quality" to "SKIN QUALITY",
        "hair_quality" to "HAIR QUALITY",
        "overall" to "OVERALL",
        "camera_btn" to "CAMERA",
        "upload_btn" to "UPLOAD",
        "history" to "ARCHIVES",
        "results" to "RESULTS",
        "select_gender" to "SELECT GENDER",
        "male" to "MALE",
        "female" to "FEMALE",
        "gender_msg" to "Tailoring analysis for your unique features...",
        "position_front" to "Position Front Face",
        "position_side" to "Position Side Profile",
        "look_straight" to "Look straight at the camera",
        "turn_90" to "Turn your head 90 degrees",
        "scan_loading" to "ANALYZING FACIAL STRUCTURE",
        "transform_title" to "Transform Yourself",
        "transform_subtitle" to "See what you'd look like with a new hairstyle",
        "recent_scans" to "Recent Scans",
        "no_recent" to "No recent scans. Start your first analysis!",
        "settings" to "Settings",
        "select_lang" to "Select Language",
        "share_res" to "SHARE RESULT",
        "scan_again" to "SCAN AGAIN",
        "share_text" to "I scored %.1f/10 (%s) on AuraMax-Zenith! 👁️🔥 Can you beat my jawline and symmetry?",
        "scan_button_front" to "TAKE FRONT PHOTO",
        "scan_button_side" to "TAKE SIDE PHOTO",
        "tier_god" to "GOD TIER",
        "tier_high" to "HIGH TIER",
        "tier_mid" to "MID TIER",
        "tier_average" to "AVERAGE",
        "tier_poor" to "NEEDS WORK",
        "exit_title" to "Exit AuraMax?",
        "exit_msg" to "Are you sure you want to stop? Unsaved scans will be lost.",
        "exit_confirm" to "EXIT",
        "exit_cancel" to "CANCEL",
        "rank_prefix" to "RANK",
        "top_percent" to "TOP %.0f%%",
        "share_card" to "SHARE AS CARD",
        "captured_msg" to "Card captured! Select an app to share.",
        "tab_metrics" to "METRICS",
        "tab_insights" to "INSIGHTS",
        "tab_card" to "RANK CARD"
    )

    private val hindi = mapOf(
        "scan" to "स्कैन",
        "transform" to "बदलें",
        "jawline" to "जबड़ा",
        "cheekbones" to "गाल की हड्डियाँ",
        "masculinity" to "पौरुष",
        "beauty" to "सौंदर्य",
        "potential" to "क्षमता",
        "skin_quality" to "त्वचा की गुणवत्ता",
        "hair_quality" to "बालों की गुणवत्ता",
        "overall" to "कुल स्कोर",
        "camera_btn" to "कैमरा",
        "upload_btn" to "अपलोड",
        "history" to "इतिहास",
        "results" to "परिणाम",
        "select_gender" to "लिंग चुनें",
        "male" to "पुरूष",
        "female" to "महिला",
        "gender_msg" to "विशेष विश्लेषण...",
        "position_front" to "सामने की ओर चेहरा रखें",
        "position_side" to "साइड प्रोफाइल रखें",
        "look_straight" to "सीधे कैमरे में देखें",
        "turn_90" to "अपने सिर को 90 डिग्री घुमाएं",
        "scan_loading" to "चेहरे की बनावट का विश्लेषण",
        "transform_title" to "खुद को बदलें",
        "transform_subtitle" to "देखें कि आप नए हेयरस्टाइल में कैसे दिखेंगे",
        "recent_scans" to "हाल के स्कैन",
        "no_recent" to "कोई हालिया स्कैन नहीं। अपना पहला विश्लेषण शुरू करें!",
        "settings" to "सेटिंग्स",
        "select_lang" to "भाषा चुनें",
        "share_res" to "परिणाम साझा करें",
        "scan_again" to "फिर से स्कैन करें",
        "share_text" to "मैंने AuraMax-Zenith पर %.1f/10 (%s) प्राप्त किया! 👁️🔥 क्या आप मुझे हरा सकते हैं?",
        "scan_button_front" to "सामने की फोटो लें",
        "scan_button_side" to "साइड की फोटो लें",
        "tier_god" to "अतुल्य",
        "tier_high" to "उच्च श्रेणी",
        "tier_mid" to "मध्यम श्रेणी",
        "tier_average" to "औसत",
        "tier_poor" to "सुधार की आवश्यकता",
        "exit_title" to "AuraMax से बाहर निकलें?",
        "exit_msg" to "क्या आप वाकई रुकना चाहते हैं? न सहेजे गए स्कैन खो जाएंगे।",
        "exit_confirm" to "बाहर निकलें",
        "exit_cancel" to "रद्द करें",
        "rank_prefix" to "रैंक",
        "top_percent" to "टॉप %.0f%%",
        "share_card" to "कार्ड के रूप में साझा करें",
        "captured_msg" to "कार्ड कैप्चर किया गया! साझा करने के लिए एक ऐप चुनें।",
        "tab_metrics" to "मापदंड",
        "tab_insights" to "सुझाव",
        "tab_card" to "रैंक कार्ड"
    )

    private val bengali = mapOf(
        "scan" to "স্ক্যান",
        "transform" to "রূপান্তর",
        "camera_btn" to "ক্যামেরা",
        "upload_btn" to "আপলোড",
        "history" to "ইতিহাস",
        "results" to "ফলাফল",
        "select_lang" to "ভাষা নির্বাচন করুন"
    )

    private val marathi = mapOf(
        "scan" to "स्कॅन",
        "transform" to "रूपांतर",
        "camera_btn" to "कॅमेरा",
        "upload_btn" to "अपलोड",
        "history" to "इतिहास",
        "results" to "निकाल",
        "select_lang" to "भाषा निवडा"
    )

    private val telugu = mapOf(
        "scan" to "స్కాన్",
        "transform" to "మార్చు",
        "camera_btn" to "కెమెరా",
        "upload_btn" to "అప్‌లోడ్",
        "history" to "చరిత్ర",
        "results" to "ఫలితాలు",
        "select_lang" to "భాషను ఎంచుకోండి"
    )

    private val tamil = mapOf(
        "scan" to "ஸ்கேன்",
        "transform" to "உருமாற்று",
        "jawline" to "தாடை",
        "camera_btn" to "கேமரா",
        "upload_btn" to "பதிவேற்றவும்",
        "history" to "வரலாறு",
        "results" to "முடிவுகள்",
        "position_front" to "முன்பக்க முகம்",
        "position_side" to "பக்கவாட்டு தோற்றம்",
        "look_straight" to "நேராகப் பார்க்கவும்",
        "turn_90" to "90 டிகிரி திரும்புங்கள்",
        "scan_loading" to "முக அமைப்பு ஆய்வு",
        "transform_title" to "உங்களை மாற்றிக்கொள்ளுங்கள்",
        "transform_subtitle" to "புதிய சிகை அலங்காரம்",
        "recent_scans" to "சமீபத்திய ஸ்கேன்கள்",
        "no_recent" to "ஸ்கேன்கள் எதுவும் இல்லை. தொடங்கவும்!",
        "settings" to "அமைப்புகள்",
        "select_lang" to "மொழியைத் தேர்ந்தெடுக்கவும்",
        "share_res" to "முடிவைப் பகிரவும்",
        "scan_again" to "மீண்டும் ஸ்கேன் செய்க",
        "share_text" to "நான் AuraMax-Zenith இல் %.1f/10 (%s) பெற்றுள்ளேன்! 👁️🔥",
        "scan_button_front" to "முன்பக்க புகைப்படம் எடு",
        "scan_button_side" to "பக்கவாட்டு புகைப்படம் எடு",
        "tier_god" to "இறை நிலை",
        "tier_high" to "உயர் நிலை",
        "tier_mid" to "இடை நிலை",
        "tier_average" to "சராசரி",
        "tier_poor" to "முன்னேற்றம் தேவை",
        "exit_title" to "வெளியேறவா?",
        "exit_msg" to "நீங்கள் வெளியேற விரும்புகிறீர்களா? ஸ்கேன்கள் சேமிக்கப்படாது.",
        "exit_confirm" to "வெளியேறு",
        "exit_cancel" to "ரத்துசெய்",
        "rank_prefix" to "தரவரிசை",
        "top_percent" to "முதல் %.0f%%",
        "share_card" to "கார்டாகப் பகிரவும்",
        "captured_msg" to "கார்டு உருவாக்கப்பட்டது! பகிர ஒரு செயலியைத் தேர்ந்தெடுக்கவும்."
    )
}
