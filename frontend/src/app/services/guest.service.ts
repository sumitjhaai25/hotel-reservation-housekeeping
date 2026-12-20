import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError } from 'rxjs';
import { Guest } from '../models/hotel.models';
import { API_BASE_URL, extractApiError } from './api-error.util';

@Injectable({ providedIn: 'root' })
export class GuestService {
  private readonly url = `${API_BASE_URL}/guests`;

  constructor(private http: HttpClient) {}

  getAll(search?: string): Observable<Guest[]> {
    let params = new HttpParams();
    if (search && search.trim()) {
      params = params.set('search', search.trim());
    }
    return this.http.get<Guest[]>(this.url, { params }).pipe(catchError(extractApiError));
  }

  getById(id: number): Observable<Guest> {
    return this.http.get<Guest>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }

  create(payload: Guest): Observable<Guest> {
    return this.http.post<Guest>(this.url, payload).pipe(catchError(extractApiError));
  }

  update(id: number, payload: Guest): Observable<Guest> {
    return this.http.put<Guest>(`${this.url}/${id}`, payload).pipe(catchError(extractApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }
}
