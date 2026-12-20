import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError } from 'rxjs';
import { RoomType } from '../models/hotel.models';
import { API_BASE_URL, extractApiError } from './api-error.util';

@Injectable({ providedIn: 'root' })
export class RoomTypeService {
  private readonly url = `${API_BASE_URL}/room-types`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<RoomType[]> {
    return this.http.get<RoomType[]>(this.url).pipe(catchError(extractApiError));
  }

  getById(id: number): Observable<RoomType> {
    return this.http.get<RoomType>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }

  create(payload: RoomType): Observable<RoomType> {
    return this.http.post<RoomType>(this.url, payload).pipe(catchError(extractApiError));
  }

  update(id: number, payload: RoomType): Observable<RoomType> {
    return this.http.put<RoomType>(`${this.url}/${id}`, payload).pipe(catchError(extractApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }
}
