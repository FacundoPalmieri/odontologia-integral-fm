import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";
import { Component, effect, inject, OnDestroy, signal, computed, ViewChild } from "@angular/core";

import { FormControl, ReactiveFormsModule } from "@angular/forms";
import { Subject, takeUntil } from "rxjs";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { ScheduleEditDialogComponent } from "../../components/schedule-edit-dialog/edit-schedule-dialog.component";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { SystemScheduleService } from "../../../services/system-schedule.service";
import { SystemScheduleInterface } from "../../../data/interfaces/system-schedule.interface";
import { SystemScheduleUpdateDto } from "../../../data/dtos/system-schedule.dto";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { DialogService } from "@/shared/services/dialog.service";
import { AppPaginator, AppSort, AppTableDataSource } from "@/shared/components/app-table";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { AppSortHeader } from "@/shared/components/app-table/app-sort";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";

@Component({
  selector: "app-system-schedules-list",
  templateUrl: "./system-schedules-list.component.html",
  standalone: true,
  imports: [
    AppTableSkeletonComponent,
    ReactiveFormsModule,
    PageToolbarComponent,
    EmptyStateComponent,
    ...ZardCardImports,
    AppPaginator,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    AppSort,
    AppSortHeader,
  ],
})
export class SystemSchedulesListComponent implements OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly dialog = inject(DialogService);
  private readonly systemScheduleService = inject(SystemScheduleService);
  private readonly snackbarService = inject(SnackbarService);

  schedules = signal<any[]>([]);
  isLoading = signal(true);
  schedulesFilter = new FormControl("");
  schedulesDataSource: AppTableDataSource<any> = new AppTableDataSource();
  schedulesDisplayedColumns: string[] = ["id", "label", "cron"];

  @ViewChild("schedulePaginator") set paginator(paginator: AppPaginator) {
    this.schedulesDataSource.paginator = paginator;
  }
  @ViewChild("scheduleSort") set sort(sort: AppSort) {
    this.schedulesDataSource.sort = sort;
  }

  get isTableEmpty(): boolean {
    return (
      !this.schedules() || this.schedulesDataSource.filteredData.length === 0
    );
  }

  constructor() {
    this.loadInitialData();

    effect(() => {
      if (this.schedules()) {
        this.schedulesDataSource.data = this.schedules();
      }
    });
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  loadInitialData() {
    this._getSchedules();
    this._setupFilters();
  }

  editSchedule(schedule: SystemScheduleInterface) {
    if (schedule != null) {
      const dialogRef = this.dialog.open(ScheduleEditDialogComponent, {
        data: { schedule: schedule },
      });
      dialogRef
        .afterClosed()
        .subscribe((scheduleUpdateDto: SystemScheduleUpdateDto) => {
          if (scheduleUpdateDto) {
            this.systemScheduleService
              .update(scheduleUpdateDto)
              .pipe(takeUntil(this._destroy$))
              .subscribe((response: ApiResponseInterface<string>) => {
                this.snackbarService.openSnackbar(
                  response.message,
                  3000,
                  "center",
                  "top",
                  SnackbarTypeEnum.Success,
                );
                this._getSchedules();
              });
          }
        });
    }
  }

  private _getSchedules() {
    this.systemScheduleService
      .getAll()
      .pipe(takeUntil(this._destroy$))
      .subscribe(
        (response: ApiResponseInterface<SystemScheduleInterface[]>) => {
          this.isLoading.set(false);
          this.schedules.set(response.data);
        },
      );
  }

  private _setupFilters() {
    this.schedulesFilter.valueChanges.subscribe((filterValue) => {
      this.schedulesDataSource.filter = filterValue?.trim().toLowerCase()!;

      if (this.schedulesDataSource.paginator) {
        this.schedulesDataSource.paginator.firstPage();
      }
    });
  }
}
