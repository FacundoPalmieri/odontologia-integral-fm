import { CdkColumnDef } from "@angular/cdk/table";
import { Directive, HostListener, inject, input, output } from "@angular/core";
import { BehaviorSubject, skip } from "rxjs";

export type SortDirection = "asc" | "desc" | "";
export interface Sort {
  active: string;
  direction: SortDirection;
}

/** Sort state of a table: `<table appSort (appSortChange)="...">`; headers opt in with `appSortHeader`. */
@Directive({ selector: "[appSort]", exportAs: "appSort" })
export class AppSort {
  readonly appSortActive = input("");
  readonly appSortDirection = input<SortDirection>("");
  readonly appSortChange = output<Sort>();

  /** Current state, for the data source to follow. */
  readonly state$ = new BehaviorSubject<Sort>({ active: "", direction: "" });
  /** Emits on every user change (what `MatSort.sortChange` gave). */
  readonly sortChange = this.state$.pipe(skip(1));

  get active(): string {
    return this.state$.value.active;
  }
  get direction(): SortDirection {
    return this.state$.value.direction;
  }

  /** asc → desc → none. */
  sort(column: string): void {
    const { active, direction } = this.state$.value;
    const next: SortDirection = active !== column ? "asc" : direction === "asc" ? "desc" : direction === "desc" ? "" : "asc";
    const state = { active: next ? column : "", direction: next };
    this.state$.next(state);
    this.appSortChange.emit(state);
  }
}

/** Makes a `th` clickable to sort by its column (the id defaults to the `cdkColumnDef` name). The arrow is drawn by `styles.css`. */
@Directive({
  selector: "[appSortHeader]",
  host: {
    class: "cursor-pointer select-none",
    "[attr.data-sort]": "direction()",
    "[attr.aria-sort]": "ariaSort()",
  },
})
export class AppSortHeader {
  private readonly sorter = inject(AppSort, { optional: true });
  private readonly column = inject(CdkColumnDef, { optional: true });
  readonly appSortHeader = input("");

  private get id(): string {
    return this.appSortHeader() || this.column?.name || "";
  }
  protected direction(): SortDirection {
    return this.sorter?.active === this.id ? this.sorter.direction : "";
  }
  protected ariaSort(): string | null {
    const d = this.direction();
    return d === "asc" ? "ascending" : d === "desc" ? "descending" : null;
  }

  @HostListener("click")
  protected toggle(): void {
    this.sorter?.sort(this.id);
  }
}
