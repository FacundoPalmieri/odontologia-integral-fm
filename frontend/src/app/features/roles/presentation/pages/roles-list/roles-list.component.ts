import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";
import { Component, inject, OnDestroy, signal, ViewChild } from "@angular/core";

import { FormControl, ReactiveFormsModule } from "@angular/forms";
import { Subject, takeUntil } from "rxjs";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { RoleService } from "../../../services/role.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { RoleEditDialogComponent } from "../../components/role-edit-dialog/role-edit-dialog.component";
import { RoleInterface } from "../../../data/interfaces/role.interface";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { DialogService } from "@/shared/services/dialog.service";
import { AppSort, AppTableDataSource } from "@/shared/components/app-table";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideShieldUser } from "@ng-icons/lucide";
import { AppSortHeader } from "@/shared/components/app-table/app-sort";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";

@Component({
  viewProviders: [provideIcons({ lucideShieldUser })],
  selector: "app-roles-list",
  templateUrl: "./roles-list.component.html",
  standalone: true,
  imports: [
    AppTableSkeletonComponent,
    PageToolbarComponent,
    ReactiveFormsModule,
    EmptyStateComponent,
    ZardBadgeComponent,
    NgIcon,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    AppSort,
    AppSortHeader,
  ],
})
export class RolesListComponent implements OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly dialog = inject(DialogService);
  private readonly roleService = inject(RoleService);
  private readonly snackbarService = inject(SnackbarService);

  filteredCount = signal(0);
  isLoading = signal(true);
  rolesFilter = new FormControl("");
  rolesDataSource: AppTableDataSource<any> = new AppTableDataSource();
  rolesDisplayedColumns: string[] = ["label", "name"];

  @ViewChild(AppSort) set sort(sort: AppSort) {
    this.rolesDataSource.sort = sort;
  }

  constructor() {
    this.loadInitialData();
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  loadInitialData() {
    this._loadRoles();
    this._setupFilters();
  }

  editRole(role: RoleInterface) {
    if (role != null) {
      this.roleService
        .getById(role.id)
        .subscribe((response: ApiResponseInterface<RoleInterface>) => {
          const dialogRef = this.dialog.open(RoleEditDialogComponent, {
            width: "680px",
            data: { role: response.data },
          });
          dialogRef.afterClosed().subscribe((role: RoleInterface) => {
            if (role) {
              this.roleService
                .update(role)
                .pipe(takeUntil(this._destroy$))
                .subscribe((response: ApiResponseInterface<RoleInterface>) => {
                  this.snackbarService.openSnackbar(
                    response.message,
                    6000,
                    "center",
                    "top",
                    SnackbarTypeEnum.Success,
                  );
                  this._loadRoles();
                });
            }
          });
        });
    } else {
      this.snackbarService.openSnackbar(
        "Ocurrió un error el editar el elemento",
        6000,
        "center",
        "bottom",
        SnackbarTypeEnum.Error,
      );
    }
  }

  private _loadRoles() {
    this.roleService
      .getAll()
      .pipe(takeUntil(this._destroy$))
      .subscribe((response: ApiResponseInterface<RoleInterface[]>) => {
        this.isLoading.set(false);
        this.rolesDataSource.data = response.data;
        this.filteredCount.set(this.rolesDataSource.filteredData.length);
      });
  }

  private _setupFilters() {
    this.rolesFilter.valueChanges.subscribe((filterValue) => {
      this.rolesDataSource.filter = filterValue?.trim().toLowerCase()!;

      if (this.rolesDataSource.paginator) {
        this.rolesDataSource.paginator.firstPage();
      }
      this.filteredCount.set(this.rolesDataSource.filteredData.length);
    });
  }
}
