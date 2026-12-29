package org.apwlabs.krypton.share

import org.apwlabs.krypton.autofill.HostMatch

object SharedText {
    class Parsed(val url: String?, val title: String, val notes: String)

    private val address = Regex(pattern = """(?i)\b(?:https?://|www\.)[^\s<>"']+""")
    private val trackers = setOf(
        "utm_source",
        "utm_medium",
        "utm_campaign",
        "utm_term",
        "utm_content",
        "fbclid",
        "gclid",
        "igsh",
        "igshid"
    )
    private val trailing = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '"', '\'')

    fun parse(subject: String?, text: String?): Parsed {
        val body = text.orEmpty().take(n = 4000)
        val match = address.find(input = body)
        val url = match?.value?.trimEnd(
            chars =
                *trailing
        )?.let { if ("://" in it) it else "https://$it" }
            ?.let(block = ::clean)
        val rest =
            (if (match != null) body.removeRange(match.range) else body).replace(
                Regex(pattern = "\\s+"),
                replacement = " "
            )
                .trim().take(n = 500)
        val subjectText = subject?.trim()?.takeIf { it.isNotEmpty() }?.take(n = 100)
        val fromRest = subjectText == null && rest.isNotEmpty() && rest.length <= 100
        val title =
            subjectText ?: (if (fromRest) rest else null)
            ?: url?.let { HostMatch.normalize(it) }
            ?: "Shared link"
        val notes = if (fromRest || rest == title) "" else rest
        return Parsed(url, title, notes)
    }

    fun fromTyped(input: String): Parsed {
        val text = input.trim()
        val direct = parse(subject = null, text)
        return if (direct.url == null && ' ' !in text && HostMatch.normalize(text) != null) parse(
            subject = null, text = "https://$text"
        ) else direct
    }

    fun clean(url: String): String {
        val hash = url.indexOf(char = '#')
        val fragment = if (hash >= 0) url.substring(startIndex = hash) else ""
        val withoutFragment = if (hash >= 0) url.substring(0, hash) else url
        val q = withoutFragment.indexOf(char = '?')
        if (q < 0) return url
        val kept = withoutFragment.substring(startIndex = q + 1).split('&')
            .filter {
                it.isNotEmpty() && it.substringBefore(delimiter = '=').lowercase() !in trackers
            }
        return withoutFragment.substring(
            0, q
        ) + (if (kept.isEmpty()) "" else "?" + kept.joinToString(separator = "&")) + fragment
    }
}