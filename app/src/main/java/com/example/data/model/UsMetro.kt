package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class NewsFeedSource(
    val id: String,
    val name: String,
    val shortCode: String,
    val url: String,
    val category: NewsCategory,
    val isHyperlocal: Boolean = false
)

@Immutable
data class UsMetro(
    val id: String,
    val city: String,
    val stateCode: String,
    val stateName: String,
    val zipCodes: List<String>,
    val primaryZip: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val neighborhoodTagline: String,
    val localFeeds: List<NewsFeedSource>
) {
    val displayName: String get() = "$city, $stateCode"
}

object UsMetroCatalog {

    val nationalFeeds: List<NewsFeedSource> = listOf(
        NewsFeedSource(
            id = "npr_us",
            name = "NPR U.S. Desk",
            shortCode = "NPR",
            url = "https://feeds.npr.org/1003/rss.xml",
            category = NewsCategory.US_NEWS
        ),
        NewsFeedSource(
            id = "npr_politics",
            name = "NPR Politics",
            shortCode = "NPR",
            url = "https://feeds.npr.org/1014/rss.xml",
            category = NewsCategory.POLITICS
        ),
        NewsFeedSource(
            id = "npr_business",
            name = "NPR Economy",
            shortCode = "NPR",
            url = "https://feeds.npr.org/1006/rss.xml",
            category = NewsCategory.BUSINESS
        ),
        NewsFeedSource(
            id = "npr_tech",
            name = "NPR Technology",
            shortCode = "NPR",
            url = "https://feeds.npr.org/1019/rss.xml",
            category = NewsCategory.TECH
        ),
        NewsFeedSource(
            id = "espn_sports",
            name = "ESPN",
            shortCode = "ESPN",
            url = "https://www.espn.com/espn/rss/news",
            category = NewsCategory.SPORTS
        ),
        NewsFeedSource(
            id = "npr_health",
            name = "NPR Science & Health",
            shortCode = "NPR",
            url = "https://feeds.npr.org/1007/rss.xml",
            category = NewsCategory.HEALTH
        )
    )

    val metros: List<UsMetro> = listOf(
        UsMetro(
            id = "nyc",
            city = "New York",
            stateCode = "NY",
            stateName = "New York",
            zipCodes = listOf("10001", "10011", "10019", "11201", "11101", "10451"),
            primaryZip = "10001",
            latitude = 40.7128,
            longitude = -74.0060,
            timeZoneId = "America/New_York",
            neighborhoodTagline = "Five Boroughs • Transit • City Hall",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "nyc_gothamist",
                    name = "Gothamist",
                    shortCode = "WNYC",
                    url = "https://gothamist.com/feed",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "nyc_thecity",
                    name = "THE CITY",
                    shortCode = "NYC",
                    url = "https://www.thecity.nyc/feed/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "la",
            city = "Los Angeles",
            stateCode = "CA",
            stateName = "California",
            zipCodes = listOf("90001", "90012", "90210", "90401", "91101"),
            primaryZip = "90012",
            latitude = 34.0522,
            longitude = -118.2437,
            timeZoneId = "America/Los_Angeles",
            neighborhoodTagline = "SoCal • Metro & Freeways • County Watch",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "la_laist",
                    name = "LAist 89.3",
                    shortCode = "LAIST",
                    url = "https://laist.com/index.atom",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "la_latimes",
                    name = "LA Times California",
                    shortCode = "LAT",
                    url = "https://www.latimes.com/california/rss2.0.xml",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "sf",
            city = "San Francisco",
            stateCode = "CA",
            stateName = "California",
            zipCodes = listOf("94103", "94107", "94110", "94612", "94301", "95113"),
            primaryZip = "94103",
            latitude = 37.7749,
            longitude = -122.4194,
            timeZoneId = "America/Los_Angeles",
            neighborhoodTagline = "Bay Area • BART • Civic & Housing",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "sf_kqed",
                    name = "KQED Bay Area",
                    shortCode = "KQED",
                    url = "https://www.kqed.org/news/feed",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "sf_missionlocal",
                    name = "Mission Local",
                    shortCode = "MLSF",
                    url = "https://missionlocal.org/feed/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "chi",
            city = "Chicago",
            stateCode = "IL",
            stateName = "Illinois",
            zipCodes = listOf("60601", "60611", "60614", "60647", "60657"),
            primaryZip = "60601",
            latitude = 41.8781,
            longitude = -87.6298,
            timeZoneId = "America/Chicago",
            neighborhoodTagline = "Chicagoland • 77 Neighborhoods • CTA",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "chi_blockclub",
                    name = "Block Club Chicago",
                    shortCode = "BCC",
                    url = "https://blockclubchicago.org/feed/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "chi_wttw",
                    name = "WTTW News",
                    shortCode = "WTTW",
                    url = "https://news.wttw.com/rss.xml",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "atx",
            city = "Austin",
            stateCode = "TX",
            stateName = "Texas",
            zipCodes = listOf("78701", "78704", "78705", "78745", "78758"),
            primaryZip = "78701",
            latitude = 30.2672,
            longitude = -97.7431,
            timeZoneId = "America/Chicago",
            neighborhoodTagline = "Central Texas • Capitol • Growth & Grid",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "atx_kut",
                    name = "KUT 90.5 Austin",
                    shortCode = "KUT",
                    url = "https://www.kut.org/kut-news.rss",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "atx_tribune",
                    name = "Texas Tribune",
                    shortCode = "TXTR",
                    url = "https://feeds.texastribune.org/feeds/main/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "sea",
            city = "Seattle",
            stateCode = "WA",
            stateName = "Washington",
            zipCodes = listOf("98101", "98109", "98115", "98004", "98402"),
            primaryZip = "98101",
            latitude = 47.6062,
            longitude = -122.3321,
            timeZoneId = "America/Los_Angeles",
            neighborhoodTagline = "Puget Sound • Ferries • PNW Civic",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "sea_kuow",
                    name = "KUOW 94.9",
                    shortCode = "KUOW",
                    url = "https://www.kuow.org/rss.xml",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "sea_cascade",
                    name = "Cascade PBS",
                    shortCode = "CPBS",
                    url = "https://www.cascadepbs.org/feeds/all",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "bos",
            city = "Boston",
            stateCode = "MA",
            stateName = "Massachusetts",
            zipCodes = listOf("02108", "02116", "02138", "02139", "02127"),
            primaryZip = "02108",
            latitude = 42.3601,
            longitude = -71.0589,
            timeZoneId = "America/New_York",
            neighborhoodTagline = "Greater Boston • MBTA • Beacon Hill",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "bos_wbur",
                    name = "WBUR 90.9",
                    shortCode = "WBUR",
                    url = "https://www.wbur.org/feeds/news",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "bos_uhub",
                    name = "Universal Hub",
                    shortCode = "UHUB",
                    url = "https://www.universalhub.com/rss.xml",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "mia",
            city = "Miami",
            stateCode = "FL",
            stateName = "Florida",
            zipCodes = listOf("33101", "33131", "33139", "33301", "33401"),
            primaryZip = "33131",
            latitude = 25.7617,
            longitude = -80.1918,
            timeZoneId = "America/New_York",
            neighborhoodTagline = "South Florida • Tropics • Dade & Broward",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "mia_wlrn",
                    name = "WLRN 91.3",
                    shortCode = "WLRN",
                    url = "https://www.wlrn.org/rss.xml",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "mia_newtimes",
                    name = "Miami New Times",
                    shortCode = "MNT",
                    url = "https://www.miaminewtimes.com/miami/Rss.xml",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "dc",
            city = "Washington",
            stateCode = "DC",
            stateName = "District of Columbia",
            zipCodes = listOf("20001", "20005", "20009", "22201", "20910"),
            primaryZip = "20001",
            latitude = 38.9072,
            longitude = -77.0369,
            timeZoneId = "America/New_York",
            neighborhoodTagline = "DMV • Metro Rail • Federal & Local",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "dc_wamu",
                    name = "WAMU 88.5",
                    shortCode = "WAMU",
                    url = "https://wamu.org/feed/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "dc_pbs",
                    name = "PBS NewsHour",
                    shortCode = "PBS",
                    url = "https://www.pbs.org/newshour/feeds/rss/headlines",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        ),
        UsMetro(
            id = "den",
            city = "Denver",
            stateCode = "CO",
            stateName = "Colorado",
            zipCodes = listOf("80202", "80205", "80206", "80302", "80903"),
            primaryZip = "80202",
            latitude = 39.7392,
            longitude = -104.9903,
            timeZoneId = "America/Denver",
            neighborhoodTagline = "Front Range • Mile High • Mountain West",
            localFeeds = listOf(
                NewsFeedSource(
                    id = "den_cpr",
                    name = "CPR News",
                    shortCode = "CPR",
                    url = "https://www.cpr.org/feed/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                ),
                NewsFeedSource(
                    id = "den_denverite",
                    name = "Denverite",
                    shortCode = "DENV",
                    url = "https://denverite.com/feed/",
                    category = NewsCategory.LOCAL,
                    isHyperlocal = true
                )
            )
        )
    )

    fun findById(id: String): UsMetro =
        metros.firstOrNull { it.id == id } ?: metros.first()

    fun search(query: String): List<UsMetro> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return metros
        val lower = trimmed.lowercase()
        return metros.filter { metro ->
            metro.city.lowercase().contains(lower) ||
                metro.stateCode.lowercase().contains(lower) ||
                metro.stateName.lowercase().contains(lower) ||
                metro.zipCodes.any { it.startsWith(lower) }
        }
    }
}
