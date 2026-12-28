package com.trillai.trillestradio.data.repository

import com.trillai.trillestradio.data.model.ScannerFeed

/**
 * Cleveland / Bradley County map bounds & constants.
 * Fresh installs deliberately start with 0 preloaded streams (manual HLS entry only).
 */
object LocalAgenciesData {

    const val CLEVELAND_PD_ID = "cleveland_tn_broadcastify_9119"

    const val BRADLEY_CENTER_LAT = 35.1606
    const val BRADLEY_CENTER_LON = -84.8750

    // Bounding box (left, top, right, bottom) for OSM Nominatim bias around Bradley County, TN.
    const val BRADLEY_VIEWBOX = "-85.08,35.34,-84.62,34.98"

    /** Start with a blank server list (manual HLS add only). */
    fun seededAgencies(): List<ScannerFeed> = emptyList()
}
