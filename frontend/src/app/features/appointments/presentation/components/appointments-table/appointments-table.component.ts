import { Component, inject, input, ViewChild, AfterViewInit, ChangeDetectionStrategy, effect, output } from "@angular/core";
import { CommonModule } from "@angular/common";
import { AppointmentActionsMenuComponent } from "../appointment-actions-menu/appointment-actions-menu.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";

import { AvatarService } from "../../../../../shared/services/avatar.service";
import { APPOINTMENT_STATUS_CLASS } from "../../../utils/appointment-status";
import { AppPaginator, AppSort, AppTableDataSource } from "@/shared/components/app-table";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { AppSortHeader } from "@/shared/components/app-table/app-sort";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";

import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";

@Component({
  selector: "app-appointments-table",
  templateUrl: "./appointments-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    AppTableSkeletonComponent,
    CommonModule,
    AppointmentActionsMenuComponent,
    EmptyStateComponent,
    AppSort,
    AppSortHeader,
    ZardAvatarComponent,
    AppPaginator,
    CdkTableModule,
    ...APP_TABLE_STYLE,
  ],
})
export class AppointmentsTableComponent implements AfterViewInit {
  readonly statusClass = APPOINTMENT_STATUS_CLASS;
  readonly avatars = inject(AvatarService);
  initials = (a: any) => ((a.firstName?.[0] ?? "") + (a.lastName?.[0] ?? "")).toUpperCase();
  readonly appointments = input.required<any[]>();
  readonly isLoading = input(false);
  readonly actionPerformed = output<void>();

  @ViewChild(AppPaginator) set paginator(paginator: AppPaginator) {
    this.dataSource.paginator = paginator;
  }
  @ViewChild(AppSort) set sort(sort: AppSort) {
    this.dataSource.sort = sort;
  }

  readonly dataSource = new AppTableDataSource<any>();
  readonly displayedColumns = ["patient", "schedule", "professional", "status", "actions"];

  constructor() {
    effect(() => {
      this.dataSource.data = this.appointments();
      this.avatars.load(this.appointments().map((a) => a.patientId));
    });
  }

  ngAfterViewInit() {}
}
