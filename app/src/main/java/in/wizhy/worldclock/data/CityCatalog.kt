package `in`.wizhy.worldclock.data

/**
 * Clean, extensible offline catalog of major world cities mapped to canonical IANA Time Zone IDs.
 * Covers all continents, DST-observing regions, Southern Hemisphere DST, non-DST zones,
 * half-hour offsets, 45-minute offsets, International Date Line zones, and UTC.
 */
object CityCatalog {

  val allCities: List<City> = listOf(
    // --- UTC ---
    City("utc", "UTC", "Coordinated Universal Time", "UTC", "UTC", WorldRegion.UTC, listOf("gmt", "zulu", "greenwich")),

    // --- Asia ---
    City("new_delhi", "New Delhi", "India", "IN", "Asia/Kolkata", WorldRegion.ASIA, listOf("delhi", "india", "ist")),
    City("mumbai", "Mumbai", "India", "IN", "Asia/Kolkata", WorldRegion.ASIA, listOf("bombay", "india")),
    City("bengaluru", "Bengaluru", "India", "IN", "Asia/Kolkata", WorldRegion.ASIA, listOf("bangalore", "india")),
    City("kolkata", "Kolkata", "India", "IN", "Asia/Kolkata", WorldRegion.ASIA, listOf("calcutta", "india")),
    City("chennai", "Chennai", "India", "IN", "Asia/Kolkata", WorldRegion.ASIA, listOf("madras", "india")),
    City("hyderabad", "Hyderabad", "India", "IN", "Asia/Kolkata", WorldRegion.ASIA, listOf("india")),
    City("tokyo", "Tokyo", "Japan", "JP", "Asia/Tokyo", WorldRegion.ASIA, listOf("jst", "osaka")),
    City("seoul", "Seoul", "South Korea", "KR", "Asia/Seoul", WorldRegion.ASIA, listOf("kst", "korea")),
    City("singapore", "Singapore", "Singapore", "SG", "Asia/Singapore", WorldRegion.ASIA, listOf("sgt")),
    City("hong_kong", "Hong Kong", "Hong Kong", "HK", "Asia/Hong_Kong", WorldRegion.ASIA, listOf("hkt")),
    City("shanghai", "Shanghai", "China", "CN", "Asia/Shanghai", WorldRegion.ASIA, listOf("beijing", "cst", "shenzhen")),
    City("beijing", "Beijing", "China", "CN", "Asia/Shanghai", WorldRegion.ASIA, listOf("peking", "china")),
    City("taipei", "Taipei", "Taiwan", "TW", "Asia/Taipei", WorldRegion.ASIA),
    City("bangkok", "Bangkok", "Thailand", "TH", "Asia/Bangkok", WorldRegion.ASIA),
    City("jakarta", "Jakarta", "Indonesia", "ID", "Asia/Jakarta", WorldRegion.ASIA),
    City("bali", "Denpasar (Bali)", "Indonesia", "ID", "Asia/Makassar", WorldRegion.ASIA, listOf("bali")),
    City("kuala_lumpur", "Kuala Lumpur", "Malaysia", "MY", "Asia/Kuala_Lumpur", WorldRegion.ASIA, listOf("kl")),
    City("manila", "Manila", "Philippines", "PH", "Asia/Manila", WorldRegion.ASIA),
    City("ho_chi_minh", "Ho Chi Minh City", "Vietnam", "VN", "Asia/Ho_Chi_Minh", WorldRegion.ASIA, listOf("saigon", "hanoi")),
    City("dhaka", "Dhaka", "Bangladesh", "BD", "Asia/Dhaka", WorldRegion.ASIA),
    City("karachi", "Karachi", "Pakistan", "PK", "Asia/Karachi", WorldRegion.ASIA, listOf("islamabad", "lahore")),
    City("colombo", "Colombo", "Sri Lanka", "LK", "Asia/Colombo", WorldRegion.ASIA),
    City("kathmandu", "Kathmandu", "Nepal", "NP", "Asia/Kathmandu", WorldRegion.ASIA, listOf("nepal")), // UTC+05:45
    City("yangon", "Yangon", "Myanmar", "MM", "Asia/Yangon", WorldRegion.ASIA, listOf("rangoon")), // UTC+06:30
    City("kabul", "Kabul", "Afghanistan", "AF", "Asia/Kabul", WorldRegion.ASIA), // UTC+04:30
    City("almaty", "Almaty", "Kazakhstan", "KZ", "Asia/Almaty", WorldRegion.ASIA),
    City("tashkent", "Tashkent", "Uzbekistan", "UZ", "Asia/Tashkent", WorldRegion.ASIA),

    // --- Middle East ---
    City("dubai", "Dubai", "United Arab Emirates", "AE", "Asia/Dubai", WorldRegion.MIDDLE_EAST, listOf("uae", "abu dhabi", "gst")),
    City("riyadh", "Riyadh", "Saudi Arabia", "SA", "Asia/Riyadh", WorldRegion.MIDDLE_EAST, listOf("jeddah")),
    City("doha", "Doha", "Qatar", "QA", "Asia/Qatar", WorldRegion.MIDDLE_EAST),
    City("kuwait_city", "Kuwait City", "Kuwait", "KW", "Asia/Kuwait", WorldRegion.MIDDLE_EAST),
    City("muscat", "Muscat", "Oman", "OM", "Asia/Muscat", WorldRegion.MIDDLE_EAST),
    City("tehran", "Tehran", "Iran", "IR", "Asia/Tehran", WorldRegion.MIDDLE_EAST), // UTC+03:30
    City("jerusalem", "Jerusalem", "Israel", "IL", "Asia/Jerusalem", WorldRegion.MIDDLE_EAST, listOf("tel aviv")),
    City("amman", "Amman", "Jordan", "JO", "Asia/Amman", WorldRegion.MIDDLE_EAST),
    City("beirut", "Beirut", "Lebanon", "LB", "Asia/Beirut", WorldRegion.MIDDLE_EAST),

    // --- Europe ---
    City("london", "London", "United Kingdom", "GB", "Europe/London", WorldRegion.EUROPE, listOf("uk", "england", "britain", "gmt", "bst")),
    City("paris", "Paris", "France", "FR", "Europe/Paris", WorldRegion.EUROPE, listOf("cet", "cest")),
    City("berlin", "Berlin", "Germany", "DE", "Europe/Berlin", WorldRegion.EUROPE, listOf("munich", "frankfurt")),
    City("madrid", "Madrid", "Spain", "ES", "Europe/Madrid", WorldRegion.EUROPE, listOf("barcelona")),
    City("rome", "Rome", "Italy", "IT", "Europe/Rome", WorldRegion.EUROPE, listOf("milan")),
    City("amsterdam", "Amsterdam", "Netherlands", "NL", "Europe/Amsterdam", WorldRegion.EUROPE, listOf("holland")),
    City("brussels", "Brussels", "Belgium", "BE", "Europe/Brussels", WorldRegion.EUROPE),
    City("zurich", "Zurich", "Switzerland", "CH", "Europe/Zurich", WorldRegion.EUROPE, listOf("geneva")),
    City("vienna", "Vienna", "Austria", "AT", "Europe/Vienna", WorldRegion.EUROPE),
    City("stockholm", "Stockholm", "Sweden", "SE", "Europe/Stockholm", WorldRegion.EUROPE),
    City("oslo", "Oslo", "Norway", "NO", "Europe/Oslo", WorldRegion.EUROPE),
    City("copenhagen", "Copenhagen", "Denmark", "DK", "Europe/Copenhagen", WorldRegion.EUROPE),
    City("helsinki", "Helsinki", "Finland", "FI", "Europe/Helsinki", WorldRegion.EUROPE),
    City("dublin", "Dublin", "Ireland", "IE", "Europe/Dublin", WorldRegion.EUROPE),
    City("lisbon", "Lisbon", "Portugal", "PT", "Europe/Lisbon", WorldRegion.EUROPE),
    City("warsaw", "Warsaw", "Poland", "PL", "Europe/Warsaw", WorldRegion.EUROPE),
    City("prague", "Prague", "Czechia", "CZ", "Europe/Prague", WorldRegion.EUROPE, listOf("czech republic")),
    City("budapest", "Budapest", "Hungary", "HU", "Europe/Budapest", WorldRegion.EUROPE),
    City("athens", "Athens", "Greece", "GR", "Europe/Athens", WorldRegion.EUROPE),
    City("bucharest", "Bucharest", "Romania", "RO", "Europe/Bucharest", WorldRegion.EUROPE),
    City("kyiv", "Kyiv", "Ukraine", "UA", "Europe/Kyiv", WorldRegion.EUROPE, listOf("kiev")),
    City("istanbul", "Istanbul", "Turkey", "TR", "Europe/Istanbul", WorldRegion.EUROPE, listOf("turkiye", "ankara")),
    City("moscow", "Moscow", "Russia", "RU", "Europe/Moscow", WorldRegion.EUROPE),
    City("reykjavik", "Reykjavik", "Iceland", "IS", "Atlantic/Reykjavik", WorldRegion.EUROPE),

    // --- Americas ---
    City("new_york", "New York", "United States", "US", "America/New_York", WorldRegion.AMERICAS, listOf("nyc", "usa", "est", "edt", "boston", "miami", "washington")),
    City("los_angeles", "Los Angeles", "United States", "US", "America/Los_Angeles", WorldRegion.AMERICAS, listOf("la", "usa", "pst", "pdt", "san francisco", "seattle")),
    City("san_francisco", "San Francisco", "United States", "US", "America/Los_Angeles", WorldRegion.AMERICAS, listOf("sf", "usa", "california")),
    City("chicago", "Chicago", "United States", "US", "America/Chicago", WorldRegion.AMERICAS, listOf("usa", "cst", "cdt", "dallas", "houston")),
    City("new_orleans", "New Orleans", "United States", "US", "America/Chicago", WorldRegion.AMERICAS, listOf("usa", "louisiana")),
    City("denver", "Denver", "United States", "US", "America/Denver", WorldRegion.AMERICAS, listOf("usa", "mst", "mdt")),
    City("phoenix", "Phoenix", "United States", "US", "America/Phoenix", WorldRegion.AMERICAS, listOf("usa", "arizona")), // No DST
    City("anchorage", "Anchorage", "United States", "US", "America/Anchorage", WorldRegion.AMERICAS, listOf("alaska", "usa")),
    City("honolulu", "Honolulu", "United States", "US", "Pacific/Honolulu", WorldRegion.AMERICAS, listOf("hawaii", "usa", "hst")), // No DST
    City("toronto", "Toronto", "Canada", "CA", "America/Toronto", WorldRegion.AMERICAS, listOf("montreal", "ottawa")),
    City("vancouver", "Vancouver", "Canada", "CA", "America/Vancouver", WorldRegion.AMERICAS),
    City("calgary", "Calgary", "Canada", "CA", "America/Edmonton", WorldRegion.AMERICAS, listOf("edmonton")),
    City("halifax", "Halifax", "Canada", "CA", "America/Halifax", WorldRegion.AMERICAS),
    City("st_johns", "St. John's", "Canada", "CA", "America/St_Johns", WorldRegion.AMERICAS, listOf("newfoundland")), // UTC-03:30 / -02:30
    City("mexico_city", "Mexico City", "Mexico", "MX", "America/Mexico_City", WorldRegion.AMERICAS),
    City("bogota", "Bogotá", "Colombia", "CO", "America/Bogota", WorldRegion.AMERICAS, listOf("bogota")),
    City("lima", "Lima", "Peru", "PE", "America/Lima", WorldRegion.AMERICAS),
    City("santiago", "Santiago", "Chile", "CL", "America/Santiago", WorldRegion.AMERICAS), // Southern Hemisphere DST
    City("buenos_aires", "Buenos Aires", "Argentina", "AR", "America/Argentina/Buenos_Aires", WorldRegion.AMERICAS),
    City("sao_paulo", "São Paulo", "Brazil", "BR", "America/Sao_Paulo", WorldRegion.AMERICAS, listOf("sao paulo", "rio de janeiro", "brasilia")),
    City("caracas", "Caracas", "Venezuela", "VE", "America/Caracas", WorldRegion.AMERICAS),
    City("panama_city", "Panama City", "Panama", "PA", "America/Panama", WorldRegion.AMERICAS),
    City("san_juan", "San Juan", "Puerto Rico", "PR", "America/Puerto_Rico", WorldRegion.AMERICAS),

    // --- Africa ---
    City("cairo", "Cairo", "Egypt", "EG", "Africa/Cairo", WorldRegion.AFRICA),
    City("johannesburg", "Johannesburg", "South Africa", "ZA", "Africa/Johannesburg", WorldRegion.AFRICA, listOf("cape town")),
    City("lagos", "Lagos", "Nigeria", "NG", "Africa/Lagos", WorldRegion.AFRICA),
    City("nairobi", "Nairobi", "Kenya", "KE", "Africa/Nairobi", WorldRegion.AFRICA),
    City("casablanca", "Casablanca", "Morocco", "MA", "Africa/Casablanca", WorldRegion.AFRICA),
    City("accra", "Accra", "Ghana", "GH", "Africa/Accra", WorldRegion.AFRICA),
    City("addis_ababa", "Addis Ababa", "Ethiopia", "ET", "Africa/Addis_Ababa", WorldRegion.AFRICA),
    City("algiers", "Algiers", "Algeria", "DZ", "Africa/Algiers", WorldRegion.AFRICA),

    // --- Oceania & Pacific (Southern Hemisphere DST & International Date Line) ---
    City("sydney", "Sydney", "Australia", "AU", "Australia/Sydney", WorldRegion.OCEANIA, listOf("aest", "aedt")),
    City("melbourne", "Melbourne", "Australia", "AU", "Australia/Melbourne", WorldRegion.OCEANIA),
    City("brisbane", "Brisbane", "Australia", "AU", "Australia/Brisbane", WorldRegion.OCEANIA), // No DST
    City("adelaide", "Adelaide", "Australia", "AU", "Australia/Adelaide", WorldRegion.OCEANIA), // UTC+09:30 / +10:30
    City("darwin", "Darwin", "Australia", "AU", "Australia/Darwin", WorldRegion.OCEANIA), // UTC+09:30 no DST
    City("perth", "Perth", "Australia", "AU", "Australia/Perth", WorldRegion.OCEANIA),
    City("auckland", "Auckland", "New Zealand", "NZ", "Pacific/Auckland", WorldRegion.OCEANIA, listOf("wellington", "nzst", "nzdt")),
    City("chatham_islands", "Chatham Islands", "New Zealand", "NZ", "Pacific/Chatham", WorldRegion.OCEANIA), // UTC+12:45 / +13:45
    City("fiji", "Suva", "Fiji", "FJ", "Pacific/Fiji", WorldRegion.OCEANIA, listOf("fiji")),
    City("apia", "Apia", "Samoa", "WS", "Pacific/Apia", WorldRegion.OCEANIA, listOf("samoa")), // UTC+13:00
    City("pago_pago", "Pago Pago", "American Samoa", "AS", "Pacific/Pago_Pago", WorldRegion.OCEANIA), // UTC-11:00
    City("kiritimati", "Kiritimati", "Kiribati", "KI", "Pacific/Kiritimati", WorldRegion.OCEANIA, listOf("christmas island")), // UTC+14:00
  )
}
