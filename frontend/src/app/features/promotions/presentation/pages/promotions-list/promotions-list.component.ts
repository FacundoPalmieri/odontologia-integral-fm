import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";
import { Component, inject, signal, OnDestroy } from "@angular/core";
import { CommonModule } from "@angular/common";
import { Subject, takeUntil } from "rxjs";
import { LoaderService } from "../../../../../core/services/loader.service";
import { ActionsEnum, PermissionsEnum } from "../../../../../shared/utils/enums/permissions.enum";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { PromotionService } from "../../../services/promotion.service";
import { AccessControlService } from "../../../../../core/services/access-control.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { PromotionInterface } from "../../../data/interfaces/promotion.interface";
import { DiscountTypeEnum } from "../../../data/enums/discount-type.enum";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { PromotionCreateDialogComponent } from "../../components/promotion-create-dialog/promotion-create-dialog.component";
import { PromotionEditDialogComponent } from "../../components/promotion-edit-dialog/promotion-edit-dialog.component";
import { ConfirmDialogComponent } from "../../../../../shared/components/confirm-dialog/confirm-dialog.component";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { lucideCircleX, lucideEllipsis, lucidePencil } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCircleX, lucideEllipsis, lucidePencil })],
  selector: "app-promotions-list",
  templateUrl: "./promotions-list.component.html",
  standalone: true,
  imports: [
    AppTableSkeletonComponent,
    CommonModule,
    PageToolbarComponent,
    EmptyStateComponent,
    ...ZardDropdownImports,
    NgIcon,
    ZardBadgeComponent,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    ZardButtonComponent,
  ],
})
export class PromotionsListComponent implements OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly loaderService = inject(LoaderService);
  private readonly accessControlService = inject(AccessControlService);
  private readonly promotionService = inject(PromotionService);
  private readonly snackbarService = inject(SnackbarService);
  private readonly dialog = inject(DialogService);

  promotions = signal<PromotionInterface[]>([]);
  isLoading = signal(false);

  canCreate = signal<boolean>(false);
  canRead = signal<boolean>(false);
  canUpdate = signal<boolean>(false);

  displayedColumns: string[] = ['label', 'discountType', 'value', 'startDate', 'endDate', 'finishedAt', 'actions'];

  constructor() {
    this._loadInitialData();
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  createPromotion() {
    const dialogRef = this.dialog.open(PromotionCreateDialogComponent, { width: '500px' });
    dialogRef
      .afterClosed()
      .subscribe((promotion: Omit<PromotionInterface, "id">) => {
        if (promotion) {
          this.loaderService.show();
          this.promotionService
            .create(promotion)
            .pipe(takeUntil(this._destroy$))
            .subscribe({
              next: (response: ApiResponseInterface<PromotionInterface>) => {
                this.snackbarService.openSnackbar(
                  response.message,
                  6000,
                  "center",
                  "top",
                  SnackbarTypeEnum.Success,
                );
                this._loadPromotions();
              },
              error: () => {
                this.loaderService.hide();
              }
            });
        }
      });
  }

  editPromotion(promotion: PromotionInterface) {
    const dialogRef = this.dialog.open(PromotionEditDialogComponent, {
      width: '500px',
      data: { promotion },
    });
    dialogRef.afterClosed().subscribe((updatedPromotion: Omit<PromotionInterface, "id">) => {
      if (updatedPromotion) {
        this.loaderService.show();
        this.promotionService
          .update(promotion.id, updatedPromotion)
          .pipe(takeUntil(this._destroy$))
          .subscribe({
            next: (response: ApiResponseInterface<PromotionInterface>) => {
              this.snackbarService.openSnackbar(
                response.message,
                6000,
                "center",
                "top",
                SnackbarTypeEnum.Success,
              );
              this._loadPromotions();
            },
            error: () => {
              this.loaderService.hide();
            }
          });
      }
    });
  }

  finishPromotion(promotion: PromotionInterface) {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        message: `¿Estás seguro de que deseas finalizar la promoción "${promotion.label}"? Esta acción no se puede deshacer.`,
        confirmText: 'Finalizar',
      },
    });

    dialogRef.afterClosed().subscribe((result: boolean) => {
      if (result) {
        this.loaderService.show();
        this.promotionService.finish(promotion.id)
          .pipe(takeUntil(this._destroy$))
          .subscribe({
            next: (response) => {
              this.snackbarService.openSnackbar(
                response.message,
                6000,
                "center",
                "top",
                SnackbarTypeEnum.Success,
              );
              this._loadPromotions();
            },
            error: (err) => {
              this.loaderService.hide();
              this.snackbarService.openSnackbar("Error al finalizar la promoción", 6000, "center", "top", SnackbarTypeEnum.Error);
            }
          });
      }
    });
  }

  getDiscountTypeLabel(type: DiscountTypeEnum): string {
    return type === DiscountTypeEnum.FIXED ? 'Fijo' : 'Porcentaje';
  }

  getDiscountTypeClass(type: DiscountTypeEnum): string {
    return type === DiscountTypeEnum.FIXED 
      ? "px-2 py-1 rounded-lg text-xs font-medium bg-info-container text-on-info-container"
      : "px-2 py-1 rounded-lg text-xs font-medium bg-success-container text-on-success-container";
  }

  private _loadInitialData() {
    this._loadPermissionsFlags();
    if (this.canRead()) {
      this._loadPromotions();
    }
  }

  private _loadPermissionsFlags() {
    this.canCreate.set(
      this.accessControlService.can(PermissionsEnum.CONFIGURATION, ActionsEnum.CREATE)
    );
    this.canRead.set(
      this.accessControlService.can(PermissionsEnum.CONFIGURATION, ActionsEnum.READ)
    );
    this.canUpdate.set(
      this.accessControlService.can(PermissionsEnum.CONFIGURATION, ActionsEnum.UPDATE)
    );
  }

  private _loadPromotions() {
    this.isLoading.set(true);
    this.promotionService
      .getAll()
      .pipe(takeUntil(this._destroy$))
      .subscribe({
        next: (response: ApiResponseInterface<PromotionInterface[]>) => {
          const promotions = response.data ?? [];
          this.promotions.set(promotions);
          this.isLoading.set(false);
        },
        error: (error) => {
          console.error("Error al cargar las promociones:", error);
          this.isLoading.set(false);
          this.snackbarService.openSnackbar(
            "Error al cargar promociones.",
            6000,
            "center",
            "top",
            SnackbarTypeEnum.Error,
          );
        },
      });
  }
}
