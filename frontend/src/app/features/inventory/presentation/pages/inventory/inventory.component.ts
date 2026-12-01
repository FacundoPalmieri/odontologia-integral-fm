import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";
import { Component, inject, signal, effect, OnDestroy, AfterViewInit, ViewChild, OnInit } from "@angular/core";

import { FormControl, ReactiveFormsModule } from "@angular/forms";
import { Subject, takeUntil } from "rxjs";
import { Router } from "@angular/router";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { LoaderService } from "../../../../../core/services/loader.service";
import { ActionsEnum, PermissionsEnum } from "../../../../../shared/utils/enums/permissions.enum";
import { ApiResponseInterface, PagedDataInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { AccessControlService } from "../../../../../core/services/access-control.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { InventoryService } from "../../../services/inventory.service";
import { InventoryDto } from "../../../data/dtos/inventory.dto";
import { AppPaginator, AppSort, AppTableDataSource } from "@/shared/components/app-table";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { AppSortHeader } from "@/shared/components/app-table/app-sort";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { lucideSearch } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideSearch })],
  selector: "app-inventory",
  templateUrl: "./inventory.component.html",
  standalone: true,
  imports: [
    AppTableSkeletonComponent,
    PageToolbarComponent,
    ReactiveFormsModule,
    ...ZardCardImports,
    NgIcon,
    AppPaginator,
    ZardBadgeComponent,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    AppSort,
    AppSortHeader,
    ZardInputComponent,
    ...ZardFieldImports,
  ],
})
export class InventoryComponent implements OnInit, OnDestroy, AfterViewInit {
  private readonly _destroy$ = new Subject<void>();
  private readonly loaderService = inject(LoaderService);
  private readonly router = inject(Router);
  private readonly accessControlService = inject(AccessControlService);
  private readonly inventoryService = inject(InventoryService);
  private readonly snackbarService = inject(SnackbarService);

  insumos = signal<InventoryDto[]>([]);

  insumosPageSize = signal(1000);
  insumosPageIndex = signal(0);
  insumosSortBy = signal("nombre");
  insumosSortDirection = signal("asc");
  insumosTotalElements = signal(0);

  insumoFilter = new FormControl("");
  insumosDataSource = new AppTableDataSource<InventoryDto>([]);

  permissionsReady = signal(false);

  private _insumosPaginator: AppPaginator | undefined;
  @ViewChild("insumosPaginator")
  set insumosPaginator(paginator: AppPaginator | undefined) {
    this._insumosPaginator = paginator;
    if (paginator) {
      this.insumosDataSource.paginator = paginator;
    }
  }
  get insumosPaginator() {
    return this._insumosPaginator;
  }
  @ViewChild("insumosSort") insumosSort!: AppSort;

  insumoDisplayedColumns: string[] = [
    "id",
    "nombre",
    "descripcion",
    "fechaIngreso",
    "fechaVencimiento",
    "cantidad",
  ];

  isLoading = signal(true);
  canCreate = signal<boolean>(false);
  canRead = signal<boolean>(false);
  canUpdate = signal<boolean>(false);

  constructor() {
    effect(() => {
      if (this.insumos()) {
        this.insumosDataSource.data = this.insumos();
        if (this.insumosPaginator) {
          this.insumosPaginator.length.set(this.insumosTotalElements());
        }
      }
    });
  }

  ngOnInit() {
    this._loadPermissionsFlags();
    this.permissionsReady.set(true);
    if (this.canRead()) {
      this._loadInitialData();
      this._setupFilters();
    }
  }

  ngAfterViewInit(): void {
    if (this.insumosSort) {
      const insumoSort = this.insumosSort;
      insumoSort.sortChange
        .pipe(takeUntil(this._destroy$))
        .subscribe((sort) => {
          this.insumosPageIndex.set(0);
          this.insumosSortBy.set(sort.active);
          this.insumosSortDirection.set(sort.direction);
          this._loadInsumos(
            this.insumosPageIndex(),
            this.insumosPageSize(),
            this.insumosSortBy(),
            this.insumosSortDirection(),
          );
        });
    }
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  createInsumo() {
    this.router.navigate(["/inventory/create"]);
  }

  editInsumo(insumo: InventoryDto) {
    this.router.navigate(["/inventory/edit", insumo.id]);
  }

  formatDate(dateString: string): string {
    const date = new Date(dateString);
    return date.toLocaleDateString("es-AR", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    });
  }

  private _loadInitialData() {
    this._loadInsumos(
      this.insumosPageIndex(),
      this.insumosPageSize(),
      this.insumosSortBy(),
      this.insumosSortDirection(),
    );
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

  private _loadInsumos(
    page: number,
    size: number,
    sortBy: string,
    direction: string,
  ) {
    this.inventoryService
      .getAll(page, size, sortBy, direction)
      .pipe(takeUntil(this._destroy$))
      .subscribe(
        (
          response: ApiResponseInterface<PagedDataInterface<InventoryDto[]>>,
        ) => {
          const insumos = response.data?.content;
          this.insumos.set(insumos);
          this.isLoading.set(false);
        },
        (error) => {
          console.error("Error al cargar insumos:", error);
          this.isLoading.set(false);
          this.snackbarService.openSnackbar(
            "Error al cargar insumos.",
            6000,
            "center",
            "top",
            SnackbarTypeEnum.Error,
          );
        },
      );
  }

  private _setupFilters() {
    this.insumoFilter.valueChanges.subscribe((filterValue) => {
      this.insumosDataSource.filter = filterValue?.trim().toLowerCase()!;

      if (this.insumosDataSource.paginator) {
        this.insumosDataSource.paginator.firstPage();
      }
    });
  }
}
