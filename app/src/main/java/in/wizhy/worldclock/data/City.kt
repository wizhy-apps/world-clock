package `in`.wizhy.worldclock.data

enum class WorldRegion(val label: String) {
  AMERICAS("Americas"),
  EUROPE("Europe"),
  ASIA("Asia"),
  MIDDLE_EAST("Middle East"),
  AFRICA("Africa"),
  OCEANIA("Oceania"),
  UTC("UTC"),
}

data class City(
  val id: String,
  val name: String,
  val country: String,
  val countryCode: String,
  val timeZoneId: String,
  val region: WorldRegion = WorldRegion.UTC,
  val searchAliases: List<String> = emptyList(),
) {
  val flagEmoji: String
    get() = countryCodeToFlagEmoji(countryCode)
}

fun countryCodeToFlagEmoji(countryCode: String): String {
  val normalized = countryCode.trim().uppercase()
  if (normalized.length != 2 || !normalized.all { it in 'A'..'Z' }) {
    return "\uD83C\uDF10" // Globe emoji for UTC / non-ISO codes
  }
  val first = Character.toChars(0x1F1E6 + (normalized[0] - 'A'))
  val second = Character.toChars(0x1F1E6 + (normalized[1] - 'A'))
  return String(first) + String(second)
}
