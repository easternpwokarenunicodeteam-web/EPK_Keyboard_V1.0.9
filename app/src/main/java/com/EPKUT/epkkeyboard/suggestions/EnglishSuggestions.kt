package com.EPKUT.epkkeyboard.suggestions

/**
 * Suggestions provider for English language layout.
 */
object EnglishSuggestions {

    val DEFAULT_TOP_SUGGESTIONS = listOf("I", "the", "you", "to", "and", "a", "in", "is", "it", "that")

    private fun chunk1(): List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I",
        "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "help", "here", "hi", "hey", "home", "hope", "house"
    )

    private fun chunk2(): List<String> = listOf(
        "ask", "answer", "allow", "add", "appear", "agree", "accept", "apply", "arrange",
        "arrive", "become", "begin", "believe", "bring", "build", "buy", "call", "catch", "change",
        "choose", "clean", "close", "come", "continue", "create", "cut", "decide", "describe", "die",
        "discover", "draw", "drink", "drive", "eat", "explain", "fall", "feel", "fill", "find",
        "finish", "fly", "follow", "forget", "get", "give", "go", "grow", "happen", "have",
        "hear", "help", "hold", "hope", "imagine", "include", "increase", "keep", "kill", "know",
        "laugh", "lead", "learn", "leave", "let", "like", "listen", "live", "look", "love",
        "make", "mean", "meet", "move", "need", "offer", "open", "pay", "play", "provide",
        "put", "reach", "read", "receive", "remember", "return", "run", "say", "see", "seem",
        "sell", "send", "set", "show", "sit", "speak", "spend", "stand", "start", "stay",
        "stop", "suggest", "take", "talk", "teach", "tell", "think", "understand", "use", "visit",
        "wait", "walk", "want", "watch", "win", "work", "write"
    )

    private fun chunk3(): List<String> = listOf(
        "area", "book", "business", "case", "child", "company", "country", "day", "door", "eye",
        "fact", "family", "father", "friend", "group", "hand", "head", "home", "house", "idea",
        "information", "job", "life", "line", "man", "money", "month", "mother", "name", "night",
        "number", "part", "party", "person", "place", "point", "problem", "program", "question", "room",
        "school", "state", "story", "student", "study", "system", "thing", "time", "water", "way",
        "week", "woman", "word", "work", "world", "year", "air", "animal", "art", "bank",
        "body", "boy", "brother", "car", "city", "class", "computer", "doctor", "earth", "education",
        "end", "food", "game", "girl", "god", "government", "guy", "health", "history", "hospital",
        "hour", "image", "internet", "kind", "king", "land", "law", "letter", "light", "love",
        "market", "message", "mind", "minute", "moment", "music", "office", "paper", "phone", "picture"
    )

    private fun chunk4(): List<String> = listOf(
        "able", "bad", "best", "better", "big", "black", "blue", "certain", "clear", "close",
        "cold", "common", "different", "early", "easy", "economic", "free", "full", "good", "great",
        "green", "happy", "hard", "high", "human", "important", "large", "last", "late", "left",
        "like", "little", "local", "long", "low", "major", "new", "next", "nice", "old",
        "only", "open", "other", "own", "particular", "personal", "physical", "possible", "public", "real",
        "red", "right", "same", "second", "short", "simple", "small", "social", "special", "strong",
        "sure", "true", "white", "whole", "young", "beautiful", "bright", "busy", "clean", "cool",
        "dark", "deep", "difficult", "dry", "fine", "flat", "foreign", "fresh", "heavy", "hot",
        "huge", "kind", "light", "main", "natural", "near", "nice", "normal", "poor", "quick",
        "ready", "safe", "similar", "single", "soft", "sweet", "tall", "warm", "wrong"
    )

    private fun chunk5(): List<String> = listOf(
        "about", "above", "across", "after", "again", "against", "almost", "alone", "along", "already",
        "also", "always", "among", "around", "away", "before", "behind", "below", "beneath", "beside",
        "between", "beyond", "both", "during", "early", "else", "enough", "especially", "even", "ever",
        "everywhere", "far", "fast", "finally", "hard", "here", "however", "instead", "just", "late", "later",
        "maybe", "more", "most", "much", "near", "nearly", "never", "often", "once",
        "outside", "perhaps", "quite", "rather", "really", "recently", "since", "so", "sometimes", "soon",
        "still", "then", "there", "together", "too", "usually", "very", "well", "where", "why"
    )

    private fun chunk6(): List<String> = listOf(
        "can't", "don't", "doesn't", "didn't", "won't", "wouldn't", "couldn't", "shouldn't",
        "isn't", "aren't", "wasn't", "weren't", "hasn't", "haven't", "hadn't", "it's",
        "I'm", "I'll", "I've", "I'd", "you're", "you'll", "you've", "you'd",
        "he's", "he'll", "he'd", "she's", "she'll", "she'd", "we're", "we'll", "we've", "we'd",
        "they're", "they'll", "they've", "they'd", "that's", "what's", "there's", "who's", "let's",
        "hello", "hi", "hey", "yes", "no", "okay", "thanks", "please", "sorry", "welcome",
        "goodbye", "bye", "congratulations", "awesome", "great", "sure", "maybe", "exactly",
        "definitely", "probably", "actually", "basically", "seriously", "obviously", "absolutely"
    )

    private fun chunk7(): List<String> = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday",
        "January", "February", "March", "April", "May", "June", "July", "August",
        "September", "October", "November", "December",
        "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty",
        "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety", "hundred", "thousand", "million",
        "today", "tomorrow", "yesterday", "morning", "afternoon", "evening", "night", "tonight"
    )

    private fun chunk8(): List<String> = listOf(
        "account", "address", "always", "amount", "answer", "anything", "application", "attitude", "available", "average",
        "background", "balance", "beautiful", "beginning", "brother", "building", "business", "camera", "careful", "center",
        "certain", "chance", "change", "charge", "church", "clothes", "coffee", "college", "company", "condition",
        "connection", "contact", "content", "continue", "control", "conversation", "corner", "country", "course", "culture",
        "customer", "daughter", "decision", "description", "details", "development", "difference", "direction", "distance", "district",
        "doctor", "education", "effect", "effort", "election", "electric", "energy", "engine", "enough", "environment",
        "equipment", "escape", "evening", "event", "everyone", "everything", "evidence", "example", "exercise", "experience"
    )

    private fun chunk9(): List<String> = listOf(
        "family", "feature", "feeling", "figure", "finger", "flight", "flower", "follow", "forget", "freedom",
        "friend", "future", "garden", "general", "generation", "glance", "ground", "growth", "handle", "happen",
        "health", "history", "hospital", "hotel", "husband", "importance", "industry", "inside", "instead", "interest",
        "island", "journey", "kitchen", "knowledge", "language", "leader", "lesson", "letter", "library", "listen",
        "location", "machine", "magazine", "management", "manager", "manner", "market", "material", "meaning", "measure",
        "medicine", "meeting", "member", "memory", "message", "method", "middle", "million", "minute", "mission"
    )

    private fun chunk10(): List<String> = listOf(
        "moment", "morning", "mountain", "movement", "national", "natural", "nature", "neighbor", "network", "newspaper",
        "nothing", "number", "object", "officer", "operation", "opinion", "opportunity", "outside", "package", "parent",
        "partner", "patient", "pattern", "payment", "period", "permission", "person", "picture", "player", "police",
        "position", "possible", "power", "practice", "president", "pressure", "problem", "process", "product", "program",
        "project", "property", "purpose", "quality", "question", "reading", "reality", "reason", "receipt", "received",
        "record", "relationship", "remember", "report", "request", "research", "resource", "respect", "response", "result",
        "return", "running", "safety", "science", "section", "security", "sentence", "service", "setting", "shoulder",
        "situation", "society", "solution", "someone", "something", "sometimes", "station", "strategy", "street", "strength",
        "student", "success", "suggestion", "summary", "support", "surface", "system", "teacher", "technology", "telephone",
        "television", "temperature", "training", "treatment", "trouble", "understanding", "university", "vehicle", "village", "wedding"
    )

    val COMMON_ENGLISH_WORDS: List<String> by lazy {
        (chunk1() + chunk2() + chunk3() + chunk4() + chunk5() + chunk6() + chunk7() + chunk8() + chunk9() + chunk10()).distinct()
    }

    private val customSuggestions = mutableListOf<String>()

    fun clearCustomSuggestions() {
        customSuggestions.clear()
    }

    /**
     * Dynamically adds a new text suggestion to the custom list.
     */
    fun addCustomSuggestion(word: String) {
        val trimmed = word.trim()
        if (trimmed.isNotEmpty() && !customSuggestions.contains(trimmed) && !COMMON_ENGLISH_WORDS.contains(trimmed)) {
            customSuggestions.add(0, trimmed)
        }
    }

    /**
     * Formats the suggestion case based on the user's input prefix case.
     */
    fun formatSuggestionCase(word: String, inputPrefix: String): String {
        if (inputPrefix.isEmpty()) return word
        val isAllUpper = (inputPrefix.length > 1) && inputPrefix.all { it.isUpperCase() }
        if (isAllUpper) {
            return word.uppercase()
        }
        val isFirstUpper = inputPrefix.first().isUpperCase()
        if (isFirstUpper) {
            if (word.first().isLowerCase()) {
                return word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            return word
        }
        return word
    }

    private val precomputedEnglishWords: List<Pair<String, String>> by lazy {
        COMMON_ENGLISH_WORDS.map { word ->
            word to word.lowercase()
        }
    }

    /**
     * Get suggestions based on the current word prefix typed by the user.
     * If [inputPrefix] is empty, returns default top suggestions.
     * If [inputPrefix] is not empty, returns matching suggestions filtered by prefix or containment.
     */
    fun getSuggestionsForInput(inputPrefix: String): List<String> {
        val trimmed = inputPrefix.trim()
        if (trimmed.isEmpty()) {
            return DEFAULT_TOP_SUGGESTIONS
        }

        val lowerPrefix = trimmed.lowercase()
        val prefixMatches = ArrayList<String>(10)
        val containsMatches = ArrayList<String>(10)

        for (custom in customSuggestions) {
            val lowerCustom = custom.lowercase()
            if (lowerCustom.startsWith(lowerPrefix)) {
                if (!prefixMatches.contains(custom)) prefixMatches.add(custom)
            } else if (lowerCustom.contains(lowerPrefix)) {
                if (!containsMatches.contains(custom)) containsMatches.add(custom)
            }
        }

        val precomputed = precomputedEnglishWords
        val size = precomputed.size
        for (i in 0 until size) {
            val item = precomputed[i]
            val lowerWord = item.second
            if (lowerWord.startsWith(lowerPrefix)) {
                if (!prefixMatches.contains(item.first)) {
                    prefixMatches.add(item.first)
                }
            } else if (lowerWord.contains(lowerPrefix)) {
                if (containsMatches.size < 10 && !containsMatches.contains(item.first) && !prefixMatches.contains(item.first)) {
                    containsMatches.add(item.first)
                }
            }
            if (prefixMatches.size >= 10) break
        }

        val combined = ArrayList<String>(10)
        combined.addAll(prefixMatches)
        for (word in containsMatches) {
            if (combined.size >= 10) break
            if (!combined.contains(word)) {
                combined.add(word)
            }
        }

        val results = if (combined.isNotEmpty()) {
            combined
        } else {
            DEFAULT_TOP_SUGGESTIONS.take(6)
        }

        return results.map { word -> formatSuggestionCase(word, trimmed) }
    }
}
