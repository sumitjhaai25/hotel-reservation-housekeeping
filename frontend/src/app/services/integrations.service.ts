import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError } from 'rxjs';
import {
  AddressSuggestion,
  CurrencyRatesResponse,
  HolidaysResponse,
  IntegrationStatusResponse,
  WeatherResponse
} from '../models/hotel.models';
import { API_BASE_URL, extractApiError } from './api-error.util';

@Injectable({ providedIn: 'root' })
export class IntegrationsService {
  private readonly baseUrl = `${API_BASE_URL}/integrations`;

  constructor(private http: HttpClient) {}

  getStatus(): Observable<IntegrationStatusResponse> {
    return this.http.get<IntegrationStatusResponse>(`${this.baseUrl}/status`).pipe(catchError(extractApiError));
  }

  getWeather(): Observable<WeatherResponse> {
    return this.http.get<WeatherResponse>(`${this.baseUrl}/weather`).pipe(catchError(extractApiError));
  }

  getHolidays(year?: number, upcomingOnly = true): Observable<HolidaysResponse> {
    let params = new HttpParams().set('upcomingOnly', String(upcomingOnly));
    if (year) {
      params = params.set('year', String(year));
    }
    return this.http.get<HolidaysResponse>(`${this.baseUrl}/holidays`, { params }).pipe(catchError(extractApiError));
  }

  getCurrencyRates(base?: string, symbols = 'USD,EUR,GBP,AED,JPY'): Observable<CurrencyRatesResponse> {
    let params = new HttpParams().set('symbols', symbols);
    if (base) {
      params = params.set('base', base);
    }
    return this.http.get<CurrencyRatesResponse>(`${this.baseUrl}/currency`, { params }).pipe(catchError(extractApiError));
  }

  searchAddresses(query: string): Observable<AddressSuggestion[]> {
    const params = new HttpParams().set('q', query);
    return this.http.get<AddressSuggestion[]>(`${this.baseUrl}/addresses`, { params }).pipe(catchError(extractApiError));
  }
}
