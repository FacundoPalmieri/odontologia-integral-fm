export interface PaginationParamsInterface {
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: "asc" | "desc";
  /** Free text matched by the backend (name, username, DNI...). */
  search?: string;
}
