import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";
import { Component, effect, inject, OnDestroy, signal, computed, ViewChild } from "@angular/core";

import { FormControl, ReactiveFormsModule } from "@angular/forms";
import { Subject, takeUntil } from "rxjs";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { ParametersEditDialogComponent } from "../../components/parameter-edit-dialog/parameter-edit-dialog.component";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { SystemParameterUpdateDto } from "../../../data/dtos/system-parameter.dto";
import { SystemParameterInterface } from "../../../data/interfaces/system-parameter.interface";
import { SystemParameterService } from "../../../services/system-parameter.service";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { DialogService } from "@/shared/services/dialog.service";
import { AppPaginator, AppSort, AppTableDataSource } from "@/shared/components/app-table";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { AppSortHeader } from "@/shared/components/app-table/app-sort";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";

@Component({
  selector: "app-parameters-list",
  templateUrl: "./parameters-list.component.html",
  standalone: true,
  imports: [
    AppTableSkeletonComponent,
    PageToolbarComponent,
    ReactiveFormsModule,
    EmptyStateComponent,
    ...ZardCardImports,
    AppPaginator,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    AppSort,
    AppSortHeader,
  ],
})
export class ParametersListComponent implements OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly dialog = inject(DialogService);
  private readonly systemParameterService = inject(SystemParameterService);
  private readonly snackbarService = inject(SnackbarService);

  systemParameters = signal<SystemParameterInterface[]>([]);
  isLoading = signal(true);
  systemParametersFilter = new FormControl("");
  systemParametersDataSource: AppTableDataSource<SystemParameterInterface> =
    new AppTableDataSource();
  systemParametersDisplayedColumns: string[] = [
    "id",
    "description",
    "value",
  ];

  @ViewChild("systemParametersPaginator") set paginator(
    paginator: AppPaginator,
  ) {
    this.systemParametersDataSource.paginator = paginator;
  }
  @ViewChild("systemParametersSort") set sort(sort: AppSort) {
    this.systemParametersDataSource.sort = sort;
  }

  get isTableEmpty(): boolean {
    return (
      !this.systemParameters() ||
      this.systemParametersDataSource.filteredData.length === 0
    );
  }

  constructor() {
    this.loadInitialData();

    effect(() => {
      if (this.systemParameters()) {
        this.systemParametersDataSource.data = this.systemParameters();
      }
    });
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  loadInitialData() {
    this._getSystemParameters();
    this._setupFilters();
  }

  editSystemParameter(systemParameter: SystemParameterInterface) {
    if (systemParameter != null) {
      const dialogRef = this.dialog.open(ParametersEditDialogComponent, {
        data: { systemParameter: systemParameter },
      });
      dialogRef
        .afterClosed()
        .subscribe((systemParameterUpdateDto: SystemParameterUpdateDto) => {
          if (systemParameterUpdateDto) {
            this.systemParameterService
              .update(systemParameterUpdateDto)
              .pipe(takeUntil(this._destroy$))
              .subscribe((response: ApiResponseInterface<string>) => {
                this.snackbarService.openSnackbar(
                  response.message,
                  3000,
                  "center",
                  "top",
                  SnackbarTypeEnum.Success,
                );
                this._getSystemParameters();
              });
          }
        });
    }
  }

  private _getSystemParameters() {
    this.systemParameterService
      .getAll()
      .pipe(takeUntil(this._destroy$))
      .subscribe(
        (response: ApiResponseInterface<SystemParameterInterface[]>) => {
          this.isLoading.set(false);
          this.systemParameters.set(response.data);
        },
      );
  }

  private _setupFilters() {
    this.systemParametersFilter.valueChanges.subscribe((filterValue) => {
      this.systemParametersDataSource.filter = filterValue
        ?.trim()
        .toLowerCase()!;

      if (this.systemParametersDataSource.paginator) {
        this.systemParametersDataSource.paginator.firstPage();
      }
    });
  }
}
