package com.trillai.trillestradio.data.repository

/**
 * Toggleable curated public places & major businesses in Cleveland / Bradley County, TN.
 */
data class ClevelandPublicPlace(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val keywords: List<String>,
)

object ClevelandPublicPlaces {
    const val DEFAULT_CENTER_LAT = 35.1606
    const val DEFAULT_CENTER_LON = -84.8750
    const val DEFAULT_ZOOM = 13.0

    val allPlaces: List<ClevelandPublicPlace> = listOf(
        ClevelandPublicPlace(
            id = "place_city_hall",
            name = "Cleveland City Hall",
            category = "Civic",
            address = "190 Church St NE, Cleveland, TN 37311",
            latitude = 35.1608,
            longitude = -84.8746,
            keywords = listOf("cleveland city hall", "city hall", "190 church"),
        ),
        ClevelandPublicPlace(
            id = "place_courthouse",
            name = "Bradley County Courthouse",
            category = "Civic",
            address = "155 N Ocoee St, Cleveland, TN 37311",
            latitude = 35.1606,
            longitude = -84.8765,
            keywords = listOf("bradley county courthouse", "cleveland courthouse", "courthouse", "155 n ocoee", "155 broad"),
        ),
        ClevelandPublicPlace(
            id = "place_cpd",
            name = "Cleveland City Police Department",
            category = "Safety",
            address = "100 Church St NE, Cleveland, TN 37311",
            latitude = 35.15949,
            longitude = -84.87428,
            keywords = listOf("cleveland city police", "cleveland police", "cleveland pd", "police department", "100 church"),
        ),
        ClevelandPublicPlace(
            id = "place_sheriff",
            name = "Bradley County Sheriff's Office",
            category = "Safety",
            address = "2290 Blythe Ave SE, Cleveland, TN 37311",
            latitude = 35.13334,
            longitude = -84.88323,
            keywords = listOf("bradley county sheriff", "bradley sheriff", "sheriff's office", "sheriffs office", "2290 blythe"),
        ),
        ClevelandPublicPlace(
            id = "place_cscc",
            name = "Cleveland State Community College",
            category = "School",
            address = "3535 Adkisson Dr NW, Cleveland, TN 37312",
            latitude = 35.1972,
            longitude = -84.8926,
            keywords = listOf("cleveland state community college", "cleveland state", "cscc", "adkisson drive", "3535 adkisson"),
        ),
        ClevelandPublicPlace(
            id = "place_walmart_paul_huff",
            name = "Walmart Supercenter",
            category = "Business",
            address = "4495 Keith St NW, Cleveland, TN 37312",
            latitude = 35.2055,
            longitude = -84.8866,
            keywords = listOf("walmart supercenter", "walmart", "wal-mart", "4495 keith"),
        ),
        ClevelandPublicPlace(
            id = "place_home_depot",
            name = "The Home Depot",
            category = "Business",
            address = "4335 Keith St NW, Cleveland, TN 37312",
            latitude = 35.2028,
            longitude = -84.8842,
            keywords = listOf("the home depot", "home depot", "4335 keith"),
        ),
        ClevelandPublicPlace(
            id = "place_lowes",
            name = "Lowe's",
            category = "Business",
            address = "4250 Keith St NW, Cleveland, TN 37312",
            latitude = 35.2016,
            longitude = -84.8884,
            keywords = listOf("lowe's", "lowes", "4250 keith"),
        ),
        ClevelandPublicPlace(
            id = "place_tennova",
            name = "Tennova Healthcare Cleveland",
            category = "Medical",
            address = "2305 Chambliss Ave NW, Cleveland, TN 37311",
            latitude = 35.1795,
            longitude = -84.8780,
            keywords = listOf("tennova healthcare", "tennova", "bradley medical", "chambliss ave", "westside dr"),
        ),
        ClevelandPublicPlace(
            id = "place_lee_u",
            name = "Lee University",
            category = "School",
            address = "1120 N Ocoee St, Cleveland, TN 37311",
            latitude = 35.1645,
            longitude = -84.8712,
            keywords = listOf("lee university", "lee u", "1120 n ocoee"),
        ),
        ClevelandPublicPlace(
            id = "place_target",
            name = "Target Cleveland",
            category = "Business",
            address = "4570 Frontage Rd NW, Cleveland, TN 37312",
            latitude = 35.2068,
            longitude = -84.8920,
            keywords = listOf("target", "frontage rd", "frontage road"),
        ),
    )

    fun toGeoJson(): String {
        val features = allPlaces.joinToString(",") { p ->
            val safeName = p.name.replace("\"", "\\\"")
            val safeAddr = p.address.replace("\"", "\\\"")
            val safeCat = p.category.replace("\"", "\\\"")
            """{"type":"Feature","properties":{"id":"${p.id}","name":"$safeName","address":"$safeAddr","category":"$safeCat"},"geometry":{"type":"Point","coordinates":[${p.longitude},${p.latitude}]}}"""
        }
        return """{"type":"FeatureCollection","features":[$features]}"""
    }
}
