import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError } from 'rxjs';
import { Room } from '../models/hotel.models';
import { API_BASE_URL, extractApiError } from './api-error.util';

@Injectable({ providedIn: 'root' })
export class RoomService {
  private readonly url = `${API_BASE_URL}/rooms`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<Room[]> {
    return this.http.get<Room[]>(this.url).pipe(catchError(extractApiError));
  }

  getById(id: number): Observable<Room> {
    return this.http.get<Room>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }

  getAvailable(from: string, to: string): Observable<Room[]> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.http.get<Room[]>(`${this.url}/availability`, { params }).pipe(catchError(extractApiError));
  }

  create(payload: Room): Observable<Room> {
    return this.http.post<Room>(this.url, payload).pipe(catchError(extractApiError));
  }

  update(id: number, payload: Room): Observable<Room> {
    return this.http.put<Room>(`${this.url}/${id}`, payload).pipe(catchError(extractApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }
}
