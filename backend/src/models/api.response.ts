export interface ApiResponse<T> {
  data: T;
  message: string;
}

export type ErrorResponse = ApiResponse<null>;
