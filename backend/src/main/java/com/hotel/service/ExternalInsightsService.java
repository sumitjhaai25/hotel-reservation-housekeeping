package com.hotel.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.hotel.config.ExternalApiProperties;
import com.hotel.dto.ExternalApiDtos.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExternalInsightsService {

    private static final Logger log = LoggerFactory.getLogger(ExternalInsightsService.class);
    private static final Duration WEATHER_TTL = Duration.ofMinutes(15);
    private static final Duration HOLIDAYS_TTL = Duration.ofHours(24);
    private static final Duration CURRENCY_TTL = Duration.ofHours(6);

    private final RestClient restClient;
    private final ExternalApiProperties props;

    private final Map<String, CacheEntry<WeatherResponse>> weatherCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<HolidaysResponse>> holidaysCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<CurrencyRatesResponse>> currencyCache = new ConcurrentHashMap<>();

    public ExternalInsightsService(RestClient externalRestClient, ExternalApiProperties props) {
        this.restClient = externalRestClient;
        this.props = props;
    }

    public WeatherResponse getWeather(Double lat, Double lon, String city) {
        double resolvedLat = lat != null ? lat : props.getHotelLatitude();
        double resolvedLon = lon != null ? lon : props.getHotelLongitude();
        String resolvedCity = (city != null && !city.isBlank()) ? city.trim() : props.getHotelCity();
        String cacheKey = resolvedLat + "," + resolvedLon + "," + resolvedCity.toLowerCase(Locale.ROOT);

        CacheEntry<WeatherResponse> cached = weatherCache.get(cacheKey);
        if (cached != null && !cached.isExpired(WEATHER_TTL)) {
            return cached.value();
        }

        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(props.getWeatherBaseUrl() + "/v1/forecast")
                    .queryParam("latitude", resolvedLat)
                    .queryParam("longitude", resolvedLon)
                    .queryParam("current", "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")
                    .queryParam("daily", "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max")
                    .queryParam("timezone", "auto")
                    .queryParam("forecast_days", 4)
                    .build()
                    .toUri();

            JsonNode root = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            if (root == null || !root.has("current")) {
                return unavailableWeather(resolvedCity, resolvedLat, resolvedLon, "Weather provider returned empty data.");
            }

            JsonNode current = root.path("current");
            int currentCode = current.path("weather_code").asInt(-1);

            List<DailyForecast> forecasts = new ArrayList<>();
            JsonNode daily = root.path("daily");
            JsonNode dates = daily.path("time");
            if (dates.isArray()) {
                for (int i = 0; i < dates.size() && i < 4; i++) {
                    int code = daily.path("weather_code").path(i).asInt(-1);
                    forecasts.add(new DailyForecast(
                            dates.path(i).asText(),
                            nullableDouble(daily.path("temperature_2m_max").path(i)),
                            nullableDouble(daily.path("temperature_2m_min").path(i)),
                            nullableInt(daily.path("precipitation_probability_max").path(i)),
                            code,
                            mapWeatherCode(code)
                    ));
                }
            }

            WeatherResponse response = new WeatherResponse(
                    true,
                    resolvedCity,
                    resolvedLat,
                    resolvedLon,
                    nullableDouble(current.path("temperature_2m")),
                    nullableDouble(current.path("apparent_temperature")),
                    nullableInt(current.path("relative_humidity_2m")),
                    nullableDouble(current.path("wind_speed_10m")),
                    currentCode,
                    mapWeatherCode(currentCode),
                    current.path("time").asText(Instant.now().toString()),
                    forecasts,
                    null
            );
            weatherCache.put(cacheKey, new CacheEntry<>(response, Instant.now()));
            return response;
        } catch (Exception ex) {
            log.warn("Failed to fetch weather from Open-Meteo: {}", ex.getMessage());
            return unavailableWeather(resolvedCity, resolvedLat, resolvedLon, "Weather data temporarily unavailable.");
        }
    }

    public HolidaysResponse getHolidays(Integer year, String countryCode, boolean upcomingOnly) {
        int resolvedYear = year != null ? year : LocalDate.now().getYear();
        String resolvedCountry = (countryCode != null && !countryCode.isBlank())
                ? countryCode.trim().toUpperCase(Locale.ROOT)
                : props.getCountryCode().toUpperCase(Locale.ROOT);
        String cacheKey = resolvedYear + "-" + resolvedCountry;

        HolidaysResponse fullList;
        CacheEntry<HolidaysResponse> cached = holidaysCache.get(cacheKey);
        if (cached != null && !cached.isExpired(HOLIDAYS_TTL)) {
            fullList = cached.value();
        } else {
            fullList = fetchHolidaysFromApi(resolvedYear, resolvedCountry);
            if (fullList.available()) {
                holidaysCache.put(cacheKey, new CacheEntry<>(fullList, Instant.now()));
            }
        }

        if (!fullList.available() || !upcomingOnly) {
            return new HolidaysResponse(
                    fullList.available(),
                    resolvedYear,
                    resolvedCountry,
                    upcomingOnly,
                    fullList.holidays(),
                    fullList.errorMessage()
            );
        }

        LocalDate today = LocalDate.now();
        List<HolidayItem> upcoming = fullList.holidays().stream()
                .filter(h -> {
                    try {
                        return !LocalDate.parse(h.date()).isBefore(today);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .toList();

        return new HolidaysResponse(true, resolvedYear, resolvedCountry, true, upcoming, null);
    }

    private HolidaysResponse fetchHolidaysFromApi(int year, String countryCode) {
        try {
            String url = props.getHolidaysBaseUrl() + "/api/v3/PublicHolidays/" + year + "/" + countryCode;
            JsonNode root = restClient.get().uri(url).retrieve().body(JsonNode.class);
            if (root == null || !root.isArray()) {
                return new HolidaysResponse(false, year, countryCode, false, List.of(), "Holiday provider returned empty data.");
            }
            List<HolidayItem> items = new ArrayList<>();
            for (JsonNode node : root) {
                items.add(new HolidayItem(
                        node.path("date").asText(),
                        node.path("localName").asText(),
                        node.path("name").asText(),
                        node.path("countryCode").asText(countryCode)
                ));
            }
            return new HolidaysResponse(true, year, countryCode, false, items, null);
        } catch (Exception ex) {
            log.warn("Failed to fetch holidays from Nager.Date for {}/{}: {}", year, countryCode, ex.getMessage());
            return new HolidaysResponse(false, year, countryCode, false, List.of(), "Public holiday data temporarily unavailable.");
        }
    }

    public CurrencyRatesResponse getCurrencyRates(String base, String symbols) {
        String resolvedBase = (base != null && !base.isBlank())
                ? base.trim().toUpperCase(Locale.ROOT)
                : props.getBaseCurrency().toUpperCase(Locale.ROOT);
        String resolvedSymbols = (symbols != null && !symbols.isBlank())
                ? symbols.trim().toUpperCase(Locale.ROOT)
                : "USD,EUR,GBP,AED,JPY";
        String cacheKey = resolvedBase + "->" + resolvedSymbols;

        CacheEntry<CurrencyRatesResponse> cached = currencyCache.get(cacheKey);
        if (cached != null && !cached.isExpired(CURRENCY_TTL)) {
            return cached.value();
        }

        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(props.getCurrencyBaseUrl() + "/latest")
                    .queryParam("from", resolvedBase)
                    .queryParam("to", resolvedSymbols)
                    .build()
                    .toUri();

            JsonNode root = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            if (root == null || !root.has("rates")) {
                return new CurrencyRatesResponse(false, resolvedBase, null, Map.of(), "Exchange rate provider returned empty data.");
            }
            Map<String, BigDecimal> rates = new LinkedHashMap<>();
            rates.put(resolvedBase, BigDecimal.ONE);
            Iterator<Map.Entry<String, JsonNode>> fields = root.path("rates").fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                rates.put(entry.getKey(), entry.getValue().decimalValue());
            }
            CurrencyRatesResponse response = new CurrencyRatesResponse(
                    true,
                    resolvedBase,
                    root.path("date").asText(LocalDate.now().toString()),
                    rates,
                    null
            );
            currencyCache.put(cacheKey, new CacheEntry<>(response, Instant.now()));
            return response;
        } catch (Exception ex) {
            log.warn("Failed to fetch currency rates from Frankfurter: {}", ex.getMessage());
            return new CurrencyRatesResponse(false, resolvedBase, null, Map.of(), "Exchange rates temporarily unavailable.");
        }
    }

    public List<AddressSuggestion> searchAddresses(String query) {
        if (query == null || query.trim().length() < 3) {
            return List.of();
        }
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(props.getGeocodingBaseUrl() + "/api/")
                    .queryParam("q", query.trim())
                    .queryParam("limit", 6)
                    .build()
                    .encode()
                    .toUri();

            JsonNode root = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            if (root == null || !root.path("features").isArray()) {
                return List.of();
            }

            List<AddressSuggestion> results = new ArrayList<>();
            for (JsonNode feature : root.path("features")) {
                JsonNode p = feature.path("properties");
                JsonNode coords = feature.path("geometry").path("coordinates");

                List<String> parts = new ArrayList<>();
                addIfPresent(parts, p.path("name").asText(""));
                String street = p.path("street").asText("");
                String houseNumber = p.path("housenumber").asText("");
                if (!street.isBlank()) {
                    addIfPresent(parts, (houseNumber.isBlank() ? "" : houseNumber + " ") + street);
                }
                addIfPresent(parts, p.path("city").asText(""));
                addIfPresent(parts, p.path("state").asText(""));
                addIfPresent(parts, p.path("postcode").asText(""));
                addIfPresent(parts, p.path("country").asText(""));

                String label = String.join(", ", parts);
                if (label.isBlank()) continue;

                Double lon = coords.isArray() && coords.size() > 0 ? coords.get(0).asDouble() : null;
                Double lat = coords.isArray() && coords.size() > 1 ? coords.get(1).asDouble() : null;

                results.add(new AddressSuggestion(
                        label,
                        emptyToNull(p.path("city").asText("")),
                        emptyToNull(p.path("state").asText("")),
                        emptyToNull(p.path("country").asText("")),
                        emptyToNull(p.path("postcode").asText("")),
                        lat,
                        lon
                ));
            }
            return results;
        } catch (Exception ex) {
            log.warn("Failed to search addresses via Photon: {}", ex.getMessage());
            return List.of();
        }
    }

    private WeatherResponse unavailableWeather(String city, double lat, double lon, String message) {
        return new WeatherResponse(false, city, lat, lon, null, null, null, null, null, "Unavailable", null, List.of(), message);
    }

    private static Double nullableDouble(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asDouble();
    }

    private static Integer nullableInt(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asInt();
    }

    private static void addIfPresent(List<String> list, String value) {
        if (value != null && !value.isBlank() && !list.contains(value.trim())) {
            list.add(value.trim());
        }
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    static String mapWeatherCode(int code) {
        return switch (code) {
            case 0 -> "Clear sky";
            case 1 -> "Mainly clear";
            case 2 -> "Partly cloudy";
            case 3 -> "Overcast";
            case 45, 48 -> "Foggy";
            case 51, 53, 55 -> "Drizzle";
            case 56, 57 -> "Freezing drizzle";
            case 61, 63, 65 -> "Rain";
            case 66, 67 -> "Freezing rain";
            case 71, 73, 75, 77 -> "Snow";
            case 80, 81, 82 -> "Rain showers";
            case 85, 86 -> "Snow showers";
            case 95 -> "Thunderstorm";
            case 96, 99 -> "Thunderstorm with hail";
            default -> "Conditions unknown";
        };
    }

    private record CacheEntry<T>(T value, Instant storedAt) {
        boolean isExpired(Duration ttl) {
            return Duration.between(storedAt, Instant.now()).compareTo(ttl) > 0;
        }
    }
}
