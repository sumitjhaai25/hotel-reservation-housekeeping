package com.hotel.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ExternalApiDtos {

    private ExternalApiDtos() {}

    public record DailyForecast(
            String date,
            Double tempMaxC,
            Double tempMinC,
            Integer precipitationProbability,
            Integer weatherCode,
            String conditionLabel
    ) {}

    public record WeatherResponse(
            boolean available,
            String city,
            double latitude,
            double longitude,
            Double temperatureC,
            Double apparentTemperatureC,
            Integer humidityPercent,
            Double windSpeedKmh,
            Integer weatherCode,
            String conditionLabel,
            String updatedAt,
            List<DailyForecast> forecast,
            String errorMessage
    ) {}

    public record HolidayItem(
            String date,
            String localName,
            String name,
            String countryCode
    ) {}

    public record HolidaysResponse(
            boolean available,
            int year,
            String countryCode,
            boolean upcomingOnly,
            List<HolidayItem> holidays,
            String errorMessage
    ) {}

    public record CurrencyRatesResponse(
            boolean available,
            String base,
            String date,
            Map<String, BigDecimal> rates,
            String errorMessage
    ) {}

    public record AddressSuggestion(
            String label,
            String city,
            String state,
            String country,
            String postcode,
            Double latitude,
            Double longitude
    ) {}

    public record IntegrationStatusResponse(
            String hotelCity,
            String countryCode,
            String baseCurrency,
            boolean weatherEnabled,
            boolean holidaysEnabled,
            boolean currencyEnabled,
            boolean geocodingEnabled,
            boolean emailConfigured,
            String emailProvider,
            boolean smsConfigured,
            String smsProvider
    ) {}

    public record NotificationResult(
            String channel,
            String recipient,
            boolean sent,
            String status,
            String message
    ) {}
}
