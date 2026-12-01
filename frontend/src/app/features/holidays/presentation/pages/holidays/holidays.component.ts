import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";
import { Component, inject, signal, OnDestroy, ViewChild } from "@angular/core";
import { CommonModule } from "@angular/common";
import { Subject, takeUntil } from "rxjs";
import { LoaderService } from "../../../../../core/services/loader.service";
import { ActionsEnum, PermissionsEnum } from "../../../../../shared/utils/enums/permissions.enum";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { HolidayService } from "../../../services/holiday.service";
import { AccessControlService } from "../../../../../core/services/access-control.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { HolidayCreateDialogComponent } from "../../components/holiday-create-dialog/holiday-create-dialog.component";
import { HolidayEditDialogComponent } from "../../components/holiday-edit-dialog/holiday-edit-dialog.component";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { HolidayInterface } from "../../../data/interfaces/holiday.interface";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { AppPaginator, AppSort, AppSortHeader, AppTableDataSource } from "@/shared/components/app-table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { CdkTableModule } from "@angular/cdk/table";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucidePencil } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucidePencil })],
  selector: "app-holidays",
  templateUrl: "./holidays.component.html",
  standalone: true,
  imports: [
    AppTableSkeletonComponent,
    CommonModule,
    PageToolbarComponent,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    AppSort,
    AppSortHeader,
    AppPaginator,
    EmptyStateComponent,
    NgIcon,
    ZardBadgeComponent,
    ZardButtonComponent,
  ],
})
export class HolidaysListComponent implements OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly loaderService = inject(LoaderService);
  private readonly accessControlService = inject(AccessControlService);
  private readonly holidayService = inject(HolidayService);
  private readonly snackbarService = inject(SnackbarService);
  private readonly dialog = inject(DialogService);

  holidays = signal<HolidayInterface[]>([]);
  isLoading = signal(true);

  canCreate = signal<boolean>(false);
  canRead = signal<boolean>(false);
  canUpdate = signal<boolean>(false);

  readonly dataSource = new AppTableDataSource<HolidayInterface>();
  readonly columns = ["month", "date", "name", "type"];

  @ViewChild(AppPaginator) set paginator(p: AppPaginator) {
    this.dataSource.paginator = p;
  }
  @ViewChild(AppSort) set sort(s: AppSort) {
    this.dataSource.sort = s;
  }

  constructor() {
    this.dataSource.sortingDataAccessor = (row, column) => (column === "name" ? row.name.toLowerCase() : String(row.date));
    this._loadInitialData();
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  createHoliday() {
    const dialogRef = this.dialog.open(HolidayCreateDialogComponent, { width: "520px" });
    dialogRef
      .afterClosed()
      .subscribe((holiday: Omit<HolidayInterface, "id">) => {
        if (holiday) {
          this.holidayService
            .create(holiday)
            .pipe(takeUntil(this._destroy$))
            .subscribe((response: ApiResponseInterface<HolidayInterface>) => {
              this.snackbarService.openSnackbar(
                response.message,
                6000,
                "center",
                "top",
                SnackbarTypeEnum.Success,
              );
              this._loadHolidays();
            });
        }
      });
  }

  editHoliday(holiday: HolidayInterface) {
    const dialogRef = this.dialog.open(HolidayEditDialogComponent, {
      width: "520px",
      data: { holiday },
    });
    dialogRef.afterClosed().subscribe((holiday: HolidayInterface) => {
      if (holiday) {
        this.holidayService
          .update(holiday)
          .pipe(takeUntil(this._destroy$))
          .subscribe((response: ApiResponseInterface<HolidayInterface>) => {
            this.snackbarService.openSnackbar(
              response.message,
              6000,
              "center",
              "top",
              SnackbarTypeEnum.Success,
            );
            this._loadHolidays();
          });
      }
    });
  }

  readonly typeBadge: Partial<Record<string, "destructive" | "secondary" | "outline">> = {
    inamovible: "destructive",
    puente: "secondary",
    trasladable: "outline",
  };

  monthLabel(date: Date): string {
    const label = new Date(date + "T00:00:00").toLocaleDateString("es-ES", { month: "long", year: "numeric" });
    return label.charAt(0).toUpperCase() + label.slice(1);
  }

  private _loadInitialData() {
    this._loadHolidays();
    this._loadPermissionsFlags();
  }

  private _loadPermissionsFlags() {
    this.canCreate.set(
      this.accessControlService.can(
        PermissionsEnum.CONFIGURATION,
        ActionsEnum.CREATE,
      ),
    );
    this.canRead.set(
      this.accessControlService.can(
        PermissionsEnum.CONFIGURATION,
        ActionsEnum.READ,
      ),
    );
    this.canUpdate.set(
      this.accessControlService.can(
        PermissionsEnum.CONFIGURATION,
        ActionsEnum.UPDATE,
      ),
    );
  }

  private _loadHolidays() {
    this.holidayService
      .getAll()
      .pipe(takeUntil(this._destroy$))
      .subscribe(
        (response: ApiResponseInterface<HolidayInterface[]>) => {
          const holidays = response.data ?? [];
          this.holidays.set(holidays);
          this.dataSource.data = [...holidays].sort((a, b) => String(a.date).localeCompare(String(b.date)));
          this.isLoading.set(false);
          this.loaderService.hide();
        },
        (error) => {
          console.error("Error al cargar los feriados:", error);
          this.isLoading.set(false);
          this.loaderService.hide();
          this.snackbarService.openSnackbar(
            "Error al cargar feriados.",
            6000,
            "center",
            "top",
            SnackbarTypeEnum.Error,
          );
        },
      );
  }
}
