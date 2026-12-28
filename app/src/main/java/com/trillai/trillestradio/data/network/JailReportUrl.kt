package com.trillai.trillestradio.data.network

import java.util.Locale

/** Builds dated CDN URLs for the Bradley County Just Busted arrest PDF. */
object JailReportUrl {
    const val DIRECTORY =
        "https://file-cdn.chattanoogan.com/old/Breaking-News/bradleycounty/"

    /** Primary URL format: arrestsM.DD.YY.pdf (unpadded month, padded day, 2-digit year). */
    fun forDate(year: Int, month: Int, day: Int): String {
        require(year in 2000..9999) { "Invalid report year" }
        require(month in 1..12) { "Invalid report month" }
        require(day in 1..31) { "Invalid report day" }
        return "${DIRECTORY}arrests$month.${day.toString().padStart(2, '0')}." +
            "${(year % 100).toString().padStart(2, '0')}.pdf"
    }

    /**
     * Ordered candidate URLs for a given date to handle month/day zero-padding differences
     * on the Chattanoogan CDN (e.g. M.DD.YY, MM.DD.YY, M.D.YY, MM.D.YY).
     */
    fun candidatesForDate(year: Int, month: Int, day: Int): List<String> {
        require(year in 2000..9999) { "Invalid report year" }
        require(month in 1..12) { "Invalid report month" }
        require(day in 1..31) { "Invalid report day" }
        val yy = (year % 100).toString().padStart(2, '0')
        val m = month.toString()
        val mm = month.toString().padStart(2, '0')
        val d = day.toString()
        val dd = day.toString().padStart(2, '0')
        return linkedSetOf(
            "${DIRECTORY}arrests$m.$dd.$yy.pdf",
            "${DIRECTORY}arrests$mm.$dd.$yy.pdf",
            "${DIRECTORY}arrests$m.$d.$yy.pdf",
            "${DIRECTORY}arrests$mm.$d.$yy.pdf",
        ).toList()
    }

    fun dateKey(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun filenameFromUrl(url: String): String =
        url.substringAfterLast('/').ifBlank { url }
}
