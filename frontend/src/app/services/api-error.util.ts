import { HttpErrorResponse } from '@angular/common/http';
import { throwError } from 'rxjs';
import { ApiErrorResponse } from '../models/hotel.models';

export const API_BASE_URL = '/api';

export function extractApiError(err: HttpErrorResponse) {
  const apiErr = err.error as ApiErrorResponse | undefined;
  if (apiErr && apiErr.fieldErrors) {
    const details = Object.entries(apiErr.fieldErrors)
      .map(([field, msg]) => `${field}: ${msg}`)
      .join('; ');
    return throwError(() => new Error(details || apiErr.message));
  }
  const message = apiErr?.message || err.message || 'An unexpected server error occurred.';
  return throwError(() => new Error(message));
}
