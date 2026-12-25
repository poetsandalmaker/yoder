package com.yoder.update

import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * A release label is `alpha-YYYY.MM.DD.HHMM` in Denver, and the code it implies is the number of
 * minutes since 2026-01-01 00:00 there. The tag is the only thing a release publishes, so the
 * updater derives the code from it rather than trusting a number in the JSON.
 *
 * The zone is the whole point: the machine that builds is UTC, and the fall-back hour makes a
 * label repeat while the code keeps climbing.
 */
object UpdateVersion {
    const val PREFIX = "alpha-"

    private val ZONE: ZoneId = ZoneId.of("America/Denver")
    private val BASE: Long =
        LocalDateTime.of(2026, 1, 1, 0, 0).atZone(ZONE).toInstant().toEpochMilli()
    private val LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd.HHmm")

    /** null when the tag is not one of ours: a release we cannot read is never an update */
    fun codeOf(tag: String): Int? {
        if (!tag.startsWith(PREFIX)) return null
        val minutes = try {
            val at = LocalDateTime.parse(tag.removePrefix(PREFIX), LABEL).atZone(ZONE)
            Duration.ofMillis(at.toInstant().toEpochMilli() - BASE).toMinutes()
        } catch (_: DateTimeParseException) {
            return null
        }
        if (minutes <= 0L || minutes > Int.MAX_VALUE) return null
        return minutes.toInt()
    }

    /** minutes as the label the release would carry, for showing a code back as a version */
    fun labelOf(code: Int): String =
        LocalDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(BASE + code * 60_000L),
            ZONE,
        ).format(LABEL)
}
