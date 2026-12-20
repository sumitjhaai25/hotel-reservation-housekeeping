import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError } from 'rxjs';
import { Reservation } from '../models/hotel.models';
import { API_BASE_URL, extractApiError } from './api-error.util';

@Injectable({ providedIn: 'root' })
export class ReservationService {
  private readonly url = `${API_BASE_URL}/reservations`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(this.url).pipe(catchError(extractApiError));
  }

  getById(id: number): Observable<Reservation> {
    return this.http.get<Reservation>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }

  create(payload: Reservation): Observable<Reservation> {
    return this.http.post<Reservation>(this.url, payload).pipe(catchError(extractApiError));
  }

  update(id: number, payload: Reservation): Observable<Reservation> {
    return this.http.put<Reservation>(`${this.url}/${id}`, payload).pipe(catchError(extractApiError));
  }

  checkIn(id: number): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.url}/${id}/check-in`, {}).pipe(catchError(extractApiError));
  }

  checkOut(id: number): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.url}/${id}/check-out`, {}).pipe(catchError(extractApiError));
  }

  cancel(id: number): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.url}/${id}/cancel`, {}).pipe(catchError(extractApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }
}
