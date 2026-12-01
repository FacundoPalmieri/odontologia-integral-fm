import { ChangeDetectionStrategy, Component, computed, input, model, output } from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideChevronLeft, lucideChevronRight, lucideChevronsLeft, lucideChevronsRight } from "@ng-icons/lucide";
import { BehaviorSubject } from "rxjs";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

export interface PageEvent {
  pageIndex: number;
  previousPageIndex: number;
  pageSize: number;
  length: number;
}

/** Table paginator, client or server side: bind `length`, `pageIndex` and `pageSize` and listen to `(page)`. */
@Component({
  selector: "app-paginator",
  templateUrl: "./app-paginator.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideChevronLeft, lucideChevronRight, lucideChevronsLeft, lucideChevronsRight })],
  imports: [NgIcon, ZardButtonComponent, ...ZardSelectImports],
  host: { class: "flex flex-wrap items-center justify-end gap-3 border-t px-4 py-2 text-sm" },
})
export class AppPaginator {
  readonly length = model(0);
  readonly pageIndex = model(0);
  readonly pageSize = model(0);
  readonly pageSizeOptions = input<readonly number[]>([10, 25, 50]);
  readonly showFirstLastButtons = input(false);
  readonly page = output<PageEvent>();

  /** Current page, for the data source to follow. */
  readonly state$ = new BehaviorSubject({ pageIndex: 0, pageSize: 0 });

  protected readonly size = computed(() => this.pageSize() || this.pageSizeOptions()[0] || 10);
  protected readonly pages = computed(() => Math.max(1, Math.ceil(this.length() / this.size())));
  protected readonly range = computed(() => {
    const start = this.length() ? this.pageIndex() * this.size() + 1 : 0;
    return `${start}–${Math.min(this.length(), (this.pageIndex() + 1) * this.size())} de ${this.length()}`;
  });

  firstPage(): void {
    this.go(0);
  }

  protected go(index: number): void {
    const next = Math.min(this.pages() - 1, Math.max(0, index));
    this.emit(next, this.size());
  }

  protected resize(size: number): void {
    this.emit(Math.floor((this.pageIndex() * this.size()) / size), size);
  }

  private emit(pageIndex: number, pageSize: number): void {
    const previousPageIndex = this.pageIndex();
    this.pageIndex.set(pageIndex);
    this.pageSize.set(pageSize);
    this.state$.next({ pageIndex, pageSize });
    this.page.emit({ pageIndex, previousPageIndex, pageSize, length: this.length() });
  }
}
