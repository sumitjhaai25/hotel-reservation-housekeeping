export type RoomStatus = 'READY' | 'OCCUPIED' | 'CLEANING' | 'OUT_OF_SERVICE';
export type BookingStatus = 'CONFIRMED' | 'CHECKED_IN' | 'CHECKED_OUT' | 'CANCELLED';
export type TaskType = 'CHECKOUT_CLEANING' | 'ROUTINE' | 'DEEP_CLEAN' | 'MAINTENANCE';
export type TaskStatus = 'PENDING' | 'IN_PROGRESS' | 'COMPLETED';

export interface RoomType {
  roomTypeId?: number;
  typeName: string;
  description?: string;
  baseRate: number;
  maxOccupancy: number;
}

export interface Room {
  roomId?: number;
  roomNumber: string;
  floor: number;
  roomType: RoomType | { roomTypeId: number };
  roomStatus: RoomStatus;
  active: boolean;
}

export interface Guest {
  guestId?: number;
  guestCode: string;
  fullName: string;
  phone: string;
  email?: string;
  address?: string;
  identityType?: string;
  identityReference?: string;
}

export interface Reservation {
  reservationId?: number;
  reservationNumber: string;
  guest: Guest | { guestId: number };
  room: Room | { roomId: number };
  checkInDate: string;
  checkOutDate: string;
  guestCount: number;
  bookingStatus?: BookingStatus;
  totalAmount?: number;
}

export interface HousekeepingTask {
  taskId?: number;
  room: Room | { roomId: number };
  reservation?: Reservation | { reservationId: number } | null;
  taskDate: string;
  taskType: TaskType;
  assignedTo?: string;
  taskStatus: TaskStatus;
  remarks?: string;
}

export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  fieldErrors?: Record<string, string>;
}

export interface DailyForecast {
  date: string;
  tempMaxC: number | null;
  tempMinC: number | null;
  precipitationProbability: number | null;
  weatherCode: number | null;
  conditionLabel: string;
}

export interface WeatherResponse {
  available: boolean;
  city: string;
  latitude: number;
  longitude: number;
  temperatureC: number | null;
  apparentTemperatureC: number | null;
  humidityPercent: number | null;
  windSpeedKmh: number | null;
  weatherCode: number | null;
  conditionLabel: string;
  updatedAt: string | null;
  forecast: DailyForecast[];
  errorMessage: string | null;
}

export interface HolidayItem {
  date: string;
  localName: string;
  name: string;
  countryCode: string;
}

export interface HolidaysResponse {
  available: boolean;
  year: number;
  countryCode: string;
  upcomingOnly: boolean;
  holidays: HolidayItem[];
  errorMessage: string | null;
}

export interface CurrencyRatesResponse {
  available: boolean;
  base: string;
  date: string | null;
  rates: Record<string, number>;
  errorMessage: string | null;
}

export interface AddressSuggestion {
  label: string;
  city: string | null;
  state: string | null;
  country: string | null;
  postcode: string | null;
  latitude: number | null;
  longitude: number | null;
}

export interface IntegrationStatusResponse {
  hotelCity: string;
  countryCode: string;
  baseCurrency: string;
  weatherEnabled: boolean;
  holidaysEnabled: boolean;
  currencyEnabled: boolean;
  geocodingEnabled: boolean;
  emailConfigured: boolean;
  emailProvider: string;
  smsConfigured: boolean;
  smsProvider: string;
}
