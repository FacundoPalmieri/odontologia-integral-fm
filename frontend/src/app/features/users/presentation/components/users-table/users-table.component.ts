import { CdkTableModule } from "@angular/cdk/table";
import { ChangeDetectionStrategy, Component, effect, input, output, ViewChild } from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideEllipsis, lucidePencil } from "@ng-icons/lucide";
import { AppPaginator, AppSort, AppSortHeader, AppTableDataSource } from "@/shared/components/app-table";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { UserDto } from "../../../data/dtos/user.dto";

/** Users as a data table: identity cell, DNI, roles, status and a row menu. Rows open the editor. */
import { AppTableSkeletonComponent } from "@/shared/components/app-table/app-table-skeleton.component";

@Component({
  selector: "app-users-table",
  templateUrl: "./users-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  viewProviders: [provideIcons({ lucideEllipsis, lucidePencil })],
  imports: [
    AppTableSkeletonComponent,
    CdkTableModule,
    NgIcon,
    AppPaginator,
    AppSort,
    AppSortHeader,
    EmptyStateComponent,
    ZardAvatarComponent,
    ZardBadgeComponent,
    ZardButtonComponent,
    ...ZardDropdownImports,
    ...APP_TABLE_STYLE,
  ],
})
export class UsersTableComponent {
  readonly users = input.required<UserDto[]>();
  readonly isLoading = input(false);
  readonly canUpdate = input(false);
  readonly editUser = output<UserDto>();

  @ViewChild(AppPaginator) set paginator(value: AppPaginator) {
    this.dataSource.paginator = value;
  }
  @ViewChild(AppSort) set sort(value: AppSort) {
    this.dataSource.sort = value;
  }

  readonly columns = ["user", "dni", "roles", "status", "actions"];
  readonly dataSource = new AppTableDataSource<UserDto>();

  constructor() {
    this.dataSource.sortingDataAccessor = (u, column) =>
      ({ user: `${u.person?.lastName} ${u.person?.firstName}`.toLowerCase(), dni: u.person?.dni ?? "", status: u.enabled ? 1 : 0 })[column] ?? "";
    effect(() => (this.dataSource.data = this.users()));
  }

  initials(u: UserDto): string {
    return `${u.person?.firstName?.[0] ?? ""}${u.person?.lastName?.[0] ?? ""}`.toUpperCase();
  }
}
