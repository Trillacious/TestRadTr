package com.trillai.trillestradio.stt

import java.util.Locale

enum class IncidentMentionCategory(val key: String, val label: String) {
    CRIME("crime", "Crime"),
    WEAPON("weapon", "Weapon"),
    EMERGENCY("emergency", "Emergency"),
    DISTURBANCE("disturbance", "Disturbance"),
    CUSTODY("custody", "Custody"),
    TRAFFIC("traffic", "Traffic"),
    CHASE("chase", "Chase"),
    THREAT("threat", "Threat"),
    DEAD("dead", "Fatal / DOA"),
}

data class IncidentMention(
    val id: String,
    val transcriptId: String,
    val timestampMs: Long,
    val feedName: String,
    val text: String,
    val categories: List<IncidentMentionCategory>,
    val matchedTerms: List<String>,
    val locationLabel: String = "",
)

/**
 * Classifies live scanner transcripts into incident mention categories for the
 * searchable Incident Mention Log. Always labeled as "Not a verified crime report".
 */
object IncidentMentionClassifier {

    const val DISCLAIMER = "Not a verified crime report"

    private val categoryRules: Map<IncidentMentionCategory, List<String>> = linkedMapOf(
        IncidentMentionCategory.DEAD to listOf(
            "doa", "dead", "deceased", "fatality", "fatal", "coroner", "body found", "unresponsive", "cardiac arrest", "cpr in progress",
        ),
        IncidentMentionCategory.WEAPON to listOf(
            "gun", "firearm", "pistol", "rifle", "shotgun", "shots fired", "shooting", "gsw", "stabbing", "knife", "machete", "armed", "weapon",
        ),
        IncidentMentionCategory.THREAT to listOf(
            "threat", "threatened", "bomb", "hostage", "barricaded", "active shooter", "lockdown", "suicide", "self harm",
        ),
        IncidentMentionCategory.CHASE to listOf(
            "pursuit", "chase", "fleeing", "running", "foot pursuit", "bailed out", "spike strips", "pit maneuver", "high speed", "evading",
        ),
        IncidentMentionCategory.CRIME to listOf(
            "robbery", "burglary", "breaking and entering", "theft", "stolen", "shoplifting", "larceny", "vandalism", "assault", "battery", "fraud", "trespassing", "211", "459", "484",
        ),
        IncidentMentionCategory.CUSTODY to listOf(
            "in custody", "arrest", "arrested", "detained", "handcuffs", "warrant", "transporting", "jail", "booked", "10-15", "10-29", "10-95",
        ),
        IncidentMentionCategory.DISTURBANCE to listOf(
            "disturbance", "domestic", "fight", "fighting", "argument", "screaming", "disorderly", "altercation", "intoxicated", "drunk", "415", "harassment", "noise complaint",
        ),
        IncidentMentionCategory.TRAFFIC to listOf(
            "traffic", "accident", "crash", "wreck", "mva", "10-50", "collision", "rollover", "hit and run", "dui", "reckless", "road blocked", "lane blocked", "traffic stop",
        ),
        IncidentMentionCategory.EMERGENCY to listOf(
            "10-33", "10-99", "11-99", "code 3", "signal 100", "officer needs help", "officer down", "structure fire", "house fire", "brush fire", "smoke", "ems", "overdose", "narcan", "seizure", "emergency",
        ),
    )

    fun classify(text: String): Pair<List<IncidentMentionCategory>, List<String>> {
        if (text.isBlank()) return emptyList<IncidentMentionCategory>() to emptyList()
        val lower = text.lowercase(Locale.US)
        val matchedCategories = mutableListOf<IncidentMentionCategory>()
        val matchedTerms = linkedSetOf<String>()

        categoryRules.forEach { (category, terms) ->
            var hit = false
            terms.forEach { term ->
                val regex = Regex("\\b${Regex.escape(term)}\\b", RegexOption.IGNORE_CASE)
                if (regex.containsMatchIn(lower)) {
                    hit = true
                    matchedTerms.add(term)
                }
            }
            if (hit) matchedCategories.add(category)
        }
        return matchedCategories to matchedTerms.toList()
    }
}
