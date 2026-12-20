package `in`.wizhy.worldclock.data

import `in`.wizhy.worldclock.util.CityTimeResult
import `in`.wizhy.worldclock.util.TimeZoneUtils
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class CityRepository(
  baseCatalog: List<City> = CityCatalog.allCities,
  includeAllIanaZones: Boolean = true,
) {

  private val catalog: List<City> = if (includeAllIanaZones) {
    buildExpandedCatalog(baseCatalog)
  } else {
    baseCatalog
  }

  private val citiesById: Map<String, City> = catalog.associateBy { it.id }

  private val popularCityIds: List<String> = listOf(
    "new_york",
    "london",
    "tokyo",
    "new_delhi",
    "dubai",
    "singapore",
    "sydney",
    "paris",
    "los_angeles",
    "toronto",
    "hong_kong",
    "utc",
  )

  fun getAllCities(): List<City> = catalog

  fun getPopularCities(): List<City> = popularCityIds.mapNotNull { citiesById[it] }

  fun getCityById(id: String): City? = citiesById[id]

  fun findCityByTimeZoneId(timeZoneId: String): City? {
    val exact = catalog.firstOrNull { it.timeZoneId.equals(timeZoneId, ignoreCase = true) }
    if (exact != null) return exact
    return try {
      val canonical = ZoneId.of(timeZoneId).normalized().id
      catalog.firstOrNull { it.timeZoneId.equals(canonical, ignoreCase = true) }
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Resolves an unlimited ordered list of persisted city IDs (combining built-in catalog cities,
   * expanded IANA zone cities, and user-created custom cities) while silently ignoring any
   * invalid/corrupted entries. Deduplicates strictly by city ID so users can add multiple cities
   * even if they share the same IANA time zone.
   */
  fun resolveSavedCities(
    savedIds: List<String>,
    customCities: List<City> = emptyList(),
  ): List<City> {
    val customById = customCities.associateBy { it.id }
    val seenIds = mutableSetOf<String>()
    val result = mutableListOf<City>()
    for (raw in savedIds) {
      val trimmed = raw.trim()
      if (trimmed.isEmpty()) continue
      val city = customById[trimmed] ?: getCityById(trimmed) ?: findCityByTimeZoneId(trimmed) ?: continue
      if (seenIds.add(city.id)) {
        result.add(city)
      }
    }
    return result
  }

  fun resolveRecentCities(
    recentIds: List<String>,
    customCities: List<City> = emptyList(),
  ): List<City> = resolveSavedCities(recentIds, customCities)

  /**
   * Fast, case-insensitive, diacritic-insensitive relevance-ranked search across:
   * - City name
   * - Country name
   * - Search aliases
   * - IANA time-zone ID (e.g. America/New_York, Asia/Kolkata)
   * - Live time-zone abbreviation (e.g. EST, EDT, GMT, BST, IST, JST)
   * - UTC offset (e.g. UTC+05:30, +5:30, -5, UTC-05:00)
   */
  fun searchCities(
    query: String,
    regionFilter: WorldRegion? = null,
    instant: Instant = Instant.now(),
  ): List<City> {
    val base = if (regionFilter != null) {
      catalog.filter { it.region == regionFilter }
    } else {
      catalog
    }

    val normalizedQuery = normalizeForSearch(query)
    if (normalizedQuery.isEmpty()) {
      return base
    }

    val normalizedOffsetQuery = normalizeOffsetQuery(query)
    val zoneMetadataCache = HashMap<String, Pair<String, List<String>>>()

    return base
      .mapNotNull { city ->
        val score = relevanceScore(
          city = city,
          query = normalizedQuery,
          offsetQuery = normalizedOffsetQuery,
          instant = instant,
          zoneMetadataCache = zoneMetadataCache,
        )
        if (score > 0) city to score else null
      }
      .sortedWith(
        compareByDescending<Pair<City, Int>> { it.second }
          .thenByDescending { popularCityRank(it.first.id) }
          .thenBy { it.first.name.lowercase() }
      )
      .map { it.first }
  }

  private fun popularCityRank(cityId: String): Int {
    val idx = popularCityIds.indexOf(cityId)
    return if (idx >= 0) popularCityIds.size - idx else 0
  }

  private fun relevanceScore(
    city: City,
    query: String,
    offsetQuery: String?,
    instant: Instant,
    zoneMetadataCache: MutableMap<String, Pair<String, List<String>>>,
  ): Int {
    val name = normalizeForSearch(city.name)
    val country = normalizeForSearch(city.country)
    val countryCode = city.countryCode.trim().lowercase(Locale.US)
    val zoneRaw = city.timeZoneId.lowercase(Locale.US)
    val zoneReadable = normalizeForSearch(city.timeZoneId.replace('_', ' ').replace('/', ' '))
    val aliases = city.searchAliases.map { normalizeForSearch(it) }

    val textScore = when {
      name == query -> 1000
      name.startsWith(query) -> 850
      name.split(" ").any { it.startsWith(query) } -> 750
      country == query -> 650
      countryCode.isNotEmpty() && countryCode == query -> 630
      country.startsWith(query) -> 600
      country.split(" ").any { it.startsWith(query) } -> 520
      aliases.any { it == query } -> 500
      aliases.any { it.startsWith(query) } -> 450
      name.contains(query) -> 400
      country.contains(query) -> 300
      aliases.any { it.contains(query) } -> 250
      zoneRaw == query || zoneReadable == query -> 480
      zoneRaw.contains(query) || zoneReadable.contains(query) -> 220
      else -> 0
    }
    if (textScore >= 450) return textScore

    val (abbrLower, offsetTokens) = zoneMetadataCache.getOrPut(city.timeZoneId) {
      computeZoneSearchTokens(city.timeZoneId, instant)
    }

    val zoneScore = when {
      abbrLower.isNotEmpty() && abbrLower == query -> 460
      abbrLower.isNotEmpty() && abbrLower.startsWith(query) -> 340
      offsetQuery != null && offsetTokens.any { it == offsetQuery } -> 430
      offsetQuery != null && offsetTokens.any { it.startsWith(offsetQuery) } -> 310
      else -> 0
    }

    return maxOf(textScore, zoneScore)
  }

  private fun computeZoneSearchTokens(
    timeZoneId: String,
    instant: Instant,
  ): Pair<String, List<String>> {
    val result = TimeZoneUtils.computeCityTime(
      timeZoneId = timeZoneId,
      instant = instant,
      use24Hour = true,
      localZoneId = ZoneId.of("UTC"),
      locale = Locale.US,
    )
    if (result !is CityTimeResult.Valid) {
      return "" to emptyList()
    }
    val abbr = result.timeZoneAbbreviation.lowercase(Locale.US)
    val totalSeconds = result.zonedDateTime.offset.totalSeconds
    val sign = if (totalSeconds >= 0) "+" else "-"
    val absSeconds = kotlin.math.abs(totalSeconds)
    val hours = absSeconds / 3600
    val minutes = (absSeconds % 3600) / 60

    val padded = String.format(Locale.US, "%s%02d:%02d", sign, hours, minutes)
    val compact = if (minutes == 0) {
      "$sign$hours"
    } else {
      String.format(Locale.US, "%s%d:%02d", sign, hours, minutes)
    }
    val tokens = buildList {
      add(padded)
      add(compact)
      add("utc$padded")
      add("utc$compact")
      add("gmt$padded")
      add("gmt$compact")
      if (totalSeconds == 0) {
        add("0")
        add("+0")
        add("-0")
        add("utc0")
        add("gmt0")
      }
    }
    return abbr to tokens
  }

  private fun buildExpandedCatalog(baseCatalog: List<City>): List<City> {
    val existingZoneKeys = baseCatalog.map { normalizeZoneKey(it.timeZoneId) }.toHashSet()
    val existingIds = baseCatalog.map { it.id }.toHashSet()
    val extras = mutableListOf<City>()

    for (zoneId in TimeZoneUtils.getAvailableCanonicalZoneIds()) {
      if (zoneId == "UTC") continue
      val key = normalizeZoneKey(zoneId)
      if (!existingZoneKeys.add(key)) continue

      val parts = zoneId.split("/")
      if (parts.size < 2) continue
      val area = parts.first()
      val cityLabel = parts.last().replace('_', ' ')
      if (cityLabel.isBlank()) continue

      val sanitizedId = "iana_" + zoneId.lowercase().replace(NON_ALNUM_REGEX, "_")
      if (!existingIds.add(sanitizedId)) continue

      val region = when (area) {
        "America" -> WorldRegion.AMERICAS
        "Europe", "Atlantic" -> WorldRegion.EUROPE
        "Asia" -> WorldRegion.ASIA
        "Africa" -> WorldRegion.AFRICA
        "Australia", "Pacific" -> WorldRegion.OCEANIA
        else -> WorldRegion.UTC
      }
      val areaLabel = when {
        parts.size >= 3 -> "${parts[1].replace('_', ' ')}, $area"
        else -> area
      }

      extras.add(
        City(
          id = sanitizedId,
          name = cityLabel,
          country = areaLabel,
          countryCode = "",
          timeZoneId = zoneId,
          region = region,
          searchAliases = listOf(area.lowercase(), zoneId.lowercase()),
        ),
      )
    }

    return baseCatalog + extras.sortedBy { it.name.lowercase() }
  }

  companion object {
    fun normalizeForSearch(input: String): String {
      val trimmed = input.trim().lowercase()
      if (trimmed.isEmpty()) return ""
      val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
      return DIACRITICS_REGEX.replace(decomposed, "")
    }

    fun normalizeOffsetQuery(input: String): String? {
      val cleaned = input.trim()
        .lowercase(Locale.US)
        .replace('\u2212', '-')
        .replace(" ", "")
      if (cleaned.isEmpty()) return null
      val looksLikeOffset = cleaned.startsWith("+") ||
        cleaned.startsWith("-") ||
        cleaned.startsWith("utc+") ||
        cleaned.startsWith("utc-") ||
        cleaned.startsWith("gmt+") ||
        cleaned.startsWith("gmt-") ||
        cleaned == "utc0" ||
        cleaned == "gmt0"
      return if (looksLikeOffset) cleaned else null
    }

    fun normalizeZoneKey(timeZoneId: String): String = timeZoneId.trim().lowercase()

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
  }
}
