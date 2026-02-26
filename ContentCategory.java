package com.taamsha.model.enums;

/**
 * Content categories aligned to the four user roles.
 * Each category maps to a specific Telugu-language knowledge domain.
 */
public enum ContentCategory {

    // ── Farmer (రైతులు) categories ──────────────────────────
    CROP_TECHNOLOGY,      // ఆధునిక పంట సాంకేతికత
    SOIL_HEALTH,          // నేల ఆరోగ్యం
    WEATHER_ADVISORY,     // వాతావరణ సూచనలు
    GOVERNMENT_SCHEMES,   // ప్రభుత్వ పథకాలు
    MARKET_PRICES,        // మార్కెట్ ధరలు

    // ── Student (విద్యార్థులు) categories ───────────────────
    TECH_COURSES,         // టెక్ కోర్సులు
    SOFTWARE_ROADMAP,     // సాఫ్ట్‌వేర్ రోడ్‌మ్యాప్
    SCHOLARSHIPS,         // స్కాలర్‌షిప్‌లు
    GLOBAL_KNOWLEDGE,     // ప్రపంచ విజ్ఞానం

    // ── Children (పిల్లలు) categories ───────────────────────
    TELUGU_ALPHABET,      // తెలుగు అక్షరమాల
    ENGLISH_ALPHABET,     // ఆంగ్లం అక్షరమాల
    MATHEMATICS,          // గణితం
    INTERACTIVE_STORIES,  // కథలు

    // ── Youth (యువత) categories ─────────────────────────────
    COMPETITIVE_EXAMS,    // పోటీ పరీక్షలు
    CAREER_GUIDANCE,      // కెరీర్ గైడెన్స్
    CURRENT_AFFAIRS,      // తాజా వార్తలు
    SKILL_DEVELOPMENT,    // నైపుణ్య అభివృద్ధి

    // ── General ─────────────────────────────────────────────
    VILLAGE_HISTORY,      // గ్రామ చరిత్ర
    ANNOUNCEMENTS         // ప్రకటనలు
}
