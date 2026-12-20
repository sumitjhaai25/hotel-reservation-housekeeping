import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError } from 'rxjs';
import { HousekeepingTask } from '../models/hotel.models';
import { API_BASE_URL, extractApiError } from './api-error.util';

@Injectable({ providedIn: 'root' })
export class HousekeepingService {
  private readonly url = `${API_BASE_URL}/housekeeping-tasks`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<HousekeepingTask[]> {
    return this.http.get<HousekeepingTask[]>(this.url).pipe(catchError(extractApiError));
  }

  getById(id: number): Observable<HousekeepingTask> {
    return this.http.get<HousekeepingTask>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }

  create(payload: HousekeepingTask): Observable<HousekeepingTask> {
    return this.http.post<HousekeepingTask>(this.url, payload).pipe(catchError(extractApiError));
  }

  update(id: number, payload: HousekeepingTask): Observable<HousekeepingTask> {
    return this.http.put<HousekeepingTask>(`${this.url}/${id}`, payload).pipe(catchError(extractApiError));
  }

  complete(id: number): Observable<HousekeepingTask> {
    return this.http.post<HousekeepingTask>(`${this.url}/${id}/complete`, {}).pipe(catchError(extractApiError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`).pipe(catchError(extractApiError));
  }
}
