import { DataSource } from "@angular/cdk/collections";
import { BehaviorSubject, combineLatest, Observable, of, switchMap } from "rxjs";
import { map, tap } from "rxjs/operators";
import { AppPaginator } from "./app-paginator.component";
import { AppSort } from "./app-sort";

/**
 * Table data source with client-side filter, sort and pagination (what `MatTableDataSource` gave): set `data`, `filter`,
 * and the `sort` / `paginator` taken from the template.
 */
export class AppTableDataSource<T> extends DataSource<T> {
  private readonly data$ = new BehaviorSubject<T[]>([]);
  private readonly filter$ = new BehaviorSubject("");
  private readonly sort$ = new BehaviorSubject<AppSort | null>(null);
  private readonly paginator$ = new BehaviorSubject<AppPaginator | null>(null);

  sortingDataAccessor: (row: T, column: string) => string | number = (row, column) => {
    const value = (row as Record<string, unknown>)[column];
    return typeof value === "number" ? value : String(value ?? "").toLowerCase();
  };
  filterPredicate: (row: T, filter: string) => boolean = (row, filter) =>
    JSON.stringify(Object.values(row as object)).toLowerCase().includes(filter);

  constructor(initial: T[] = []) {
    super();
    this.data$.next(initial);
  }

  get data(): T[] {
    return this.data$.value;
  }
  set data(value: T[]) {
    this.data$.next(value);
  }
  /** Rows after the filter, before sort and paging (available as soon as `data` / `filter` are set). */
  get filteredData(): T[] {
    const filter = this.filter;
    return filter ? this.data.filter((row) => this.filterPredicate(row, filter)) : this.data;
  }
  get filter(): string {
    return this.filter$.value;
  }
  set filter(value: string) {
    this.filter$.next(value.trim().toLowerCase());
  }
  set sort(value: AppSort | null) {
    this.sort$.next(value);
  }
  set paginator(value: AppPaginator | null) {
    this.paginator$.next(value);
  }

  connect(): Observable<readonly T[]> {
    const sort$ = this.sort$.pipe(switchMap((s) => (s ? s.state$ : of(null))));
    const page$ = this.paginator$.pipe(switchMap((p) => (p ? p.state$.pipe(map(() => p)) : of(null))));

    return combineLatest([this.data$, this.filter$, sort$, page$]).pipe(
      map(([data, filter, sort, paginator]) => {
        const filtered = filter ? data.filter((row) => this.filterPredicate(row, filter)) : [...data];
        const sorted = sort?.direction
          ? [...filtered].sort((a, b) => {
              const [x, y] = [this.sortingDataAccessor(a, sort.active), this.sortingDataAccessor(b, sort.active)];
              return (x < y ? -1 : x > y ? 1 : 0) * (sort.direction === "asc" ? 1 : -1);
            })
          : filtered;
        if (!paginator) return sorted;
        const size = paginator.pageSize() || paginator.pageSizeOptions()[0] || 10;
        paginator.length.set(sorted.length);
        const pages = Math.max(1, Math.ceil(sorted.length / size));
        const index = Math.min(paginator.pageIndex(), pages - 1);
        return sorted.slice(index * size, (index + 1) * size);
      }),
    );
  }

  disconnect(): void {
    // nothing to release
  }
}
