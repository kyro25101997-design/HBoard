package com.hboard.engine.myanmar

/** Linguistic spelling/candidate layer; never mixed into encoding normalization. */
interface MyanmarDictionaryProvider {
    data class Candidate(val text: String, val score: Double)
    fun rankCandidates(unicodeText: String): List<Candidate>
}
