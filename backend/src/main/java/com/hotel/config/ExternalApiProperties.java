package com.hotel.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.external")
public class ExternalApiProperties {

    private String hotelCity = "Bengaluru";
    private double hotelLatitude = 12.9716;
    private double hotelLongitude = 77.5946;
    private String countryCode = "IN";
    private String baseCurrency = "INR";

    private String weatherBaseUrl = "https://api.open-meteo.com";
    private String holidaysBaseUrl = "https://date.nager.at";
    private String currencyBaseUrl = "https://api.frankfurter.app";
    private String geocodingBaseUrl = "https://photon.komoot.io";

    private String mailUsername = "";
    private String mailPassword = "";
    private String resendApiKey = "";
    private String resendBaseUrl = "https://api.resend.com";
    private String emailFrom = "Hotel Operations <onboarding@resend.dev>";

    private String twilioAccountSid = "";
    private String twilioAuthToken = "";
    private String twilioFromNumber = "";
    private String twilioBaseUrl = "https://api.twilio.com";
    private String housekeepingAlertPhone = "";

    public String getHotelCity() { return hotelCity; }
    public void setHotelCity(String hotelCity) { this.hotelCity = hotelCity; }

    public double getHotelLatitude() { return hotelLatitude; }
    public void setHotelLatitude(double hotelLatitude) { this.hotelLatitude = hotelLatitude; }

    public double getHotelLongitude() { return hotelLongitude; }
    public void setHotelLongitude(double hotelLongitude) { this.hotelLongitude = hotelLongitude; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getBaseCurrency() { return baseCurrency; }
    public void setBaseCurrency(String baseCurrency) { this.baseCurrency = baseCurrency; }

    public String getWeatherBaseUrl() { return weatherBaseUrl; }
    public void setWeatherBaseUrl(String weatherBaseUrl) { this.weatherBaseUrl = weatherBaseUrl; }

    public String getHolidaysBaseUrl() { return holidaysBaseUrl; }
    public void setHolidaysBaseUrl(String holidaysBaseUrl) { this.holidaysBaseUrl = holidaysBaseUrl; }

    public String getCurrencyBaseUrl() { return currencyBaseUrl; }
    public void setCurrencyBaseUrl(String currencyBaseUrl) { this.currencyBaseUrl = currencyBaseUrl; }

    public String getGeocodingBaseUrl() { return geocodingBaseUrl; }
    public void setGeocodingBaseUrl(String geocodingBaseUrl) { this.geocodingBaseUrl = geocodingBaseUrl; }

    public String getMailUsername() { return mailUsername; }
    public void setMailUsername(String mailUsername) { this.mailUsername = mailUsername; }

    public String getMailPassword() { return mailPassword; }
    public void setMailPassword(String mailPassword) { this.mailPassword = mailPassword; }

    public String getResendApiKey() { return resendApiKey; }
    public void setResendApiKey(String resendApiKey) { this.resendApiKey = resendApiKey; }

    public String getResendBaseUrl() { return resendBaseUrl; }
    public void setResendBaseUrl(String resendBaseUrl) { this.resendBaseUrl = resendBaseUrl; }

    public String getEmailFrom() { return emailFrom; }
    public void setEmailFrom(String emailFrom) { this.emailFrom = emailFrom; }

    public String getTwilioAccountSid() { return twilioAccountSid; }
    public void setTwilioAccountSid(String twilioAccountSid) { this.twilioAccountSid = twilioAccountSid; }

    public String getTwilioAuthToken() { return twilioAuthToken; }
    public void setTwilioAuthToken(String twilioAuthToken) { this.twilioAuthToken = twilioAuthToken; }

    public String getTwilioFromNumber() { return twilioFromNumber; }
    public void setTwilioFromNumber(String twilioFromNumber) { this.twilioFromNumber = twilioFromNumber; }

    public String getTwilioBaseUrl() { return twilioBaseUrl; }
    public void setTwilioBaseUrl(String twilioBaseUrl) { this.twilioBaseUrl = twilioBaseUrl; }

    public String getHousekeepingAlertPhone() { return housekeepingAlertPhone; }
    public void setHousekeepingAlertPhone(String housekeepingAlertPhone) { this.housekeepingAlertPhone = housekeepingAlertPhone; }

    public boolean isSmtpConfigured() {
        return mailUsername != null && !mailUsername.isBlank()
                && mailPassword != null && !mailPassword.isBlank();
    }

    public boolean isResendConfigured() {
        return resendApiKey != null && !resendApiKey.isBlank();
    }

    public boolean isEmailConfigured() {
        return isSmtpConfigured() || isResendConfigured();
    }

    public String getActiveEmailProvider() {
        if (isSmtpConfigured()) return "Gmail SMTP";
        if (isResendConfigured()) return "Resend";
        return "Gmail SMTP / Resend";
    }

    public boolean isSmsConfigured() {
        return twilioAccountSid != null && !twilioAccountSid.isBlank()
                && twilioAuthToken != null && !twilioAuthToken.isBlank()
                && twilioFromNumber != null && !twilioFromNumber.isBlank();
    }
}
