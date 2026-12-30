package com.hotel.controller;

import com.hotel.dto.ExternalApiDtos.*;
import com.hotel.service.ExternalInsightsService;
import com.hotel.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/integrations")
public class ExternalIntegrationsController {

    private final ExternalInsightsService insightsService;
    private final NotificationService notificationService;

    public ExternalIntegrationsController(ExternalInsightsService insightsService,
                                          NotificationService notificationService) {
        this.insightsService = insightsService;
        this.notificationService = notificationService;
    }

    @GetMapping("/status")
    public IntegrationStatusResponse getStatus() {
        return notificationService.getStatus();
    }

    @GetMapping("/weather")
    public WeatherResponse getWeather(
            @RequestParam(value = "lat", required = false) Double lat,
            @RequestParam(value = "lon", required = false) Double lon,
            @RequestParam(value = "city", required = false) String city) {
        return insightsService.getWeather(lat, lon, city);
    }

    @GetMapping("/holidays")
    public HolidaysResponse getHolidays(
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "countryCode", required = false) String countryCode,
            @RequestParam(value = "upcomingOnly", defaultValue = "true") boolean upcomingOnly) {
        return insightsService.getHolidays(year, countryCode, upcomingOnly);
    }

    @GetMapping("/currency")
    public CurrencyRatesResponse getCurrencyRates(
            @RequestParam(value = "base", required = false) String base,
            @RequestParam(value = "symbols", required = false) String symbols) {
        return insightsService.getCurrencyRates(base, symbols);
    }

    @GetMapping("/addresses")
    public List<AddressSuggestion> searchAddresses(@RequestParam("q") String query) {
        return insightsService.searchAddresses(query);
    }
}
