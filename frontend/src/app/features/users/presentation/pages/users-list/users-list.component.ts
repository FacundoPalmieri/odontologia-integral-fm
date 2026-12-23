import { Component, inject, effect, OnInit, signal } from "@angular/core";

import { FormControl, ReactiveFormsModule } from "@angular/forms";
import { Router } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { debounceTime, distinctUntilChanged } from "rxjs";
import { PageEvent, Sort } from "@/shared/components/app-table";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideLayoutGrid, lucideList, lucidePlus } from "@ng-icons/lucide";
import { ZardBadgeComponent } from "@/shared/components/badge";
import { ZardButtonComponent } from "@/shared/components/button";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardInputComponent } from "@/shared/components/input";
import { ZardToggleGroupComponent, type ZardToggleGroupItem } from "@/shared/components/toggle-group";
import { ActionsEnum, PermissionsEnum } from "../../../../../shared/utils/enums/permissions.enum";
import { AccessControlService } from "../../../../../core/services/access-control.service";
import { UserDto } from "../../../data/dtos/user.dto";
import { UserListStore } from "../../../data/store/user-list.store";
import { UsersTableComponent } from "../../components/users-table/users-table.component";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { UsersCardsComponent } from "../../components/users-cards/users-cards.component";

@Component({
  selector: "app-users-list",
  templateUrl: "./users-list.component.html",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    PageToolbarComponent,
    EmptyStateComponent,
    UsersTableComponent,
    UsersCardsComponent,
  ],
})
export class UsersListComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly accessControlService = inject(AccessControlService);

  readonly store = inject(UserListStore);

  readonly viewItems: ZardToggleGroupItem[] = [
    { value: "table", icon: "lucideList", ariaLabel: "Vista de tabla" },
    { value: "cards", icon: "lucideLayoutGrid", ariaLabel: "Vista de tarjetas" },
  ];

  readonly userFilter = new FormControl("");

  /** Table column -> backend sort property. */
  private readonly sortFields: Record<string, string> = { user: "person.lastName", dni: "person.dni", status: "enabled" };

  readonly tableSkeletonRows: UserDto[] = Array(5).fill({}) as UserDto[];
  readonly cardsSkeletonRows: UserDto[] = Array(6).fill({}) as UserDto[];
  readonly viewMode = signal<"table" | "cards">(
    (localStorage.getItem("usersViewMode") as "table" | "cards") || "table",
  );

  canCreate = false;
  canRead = false;
  canUpdate = false;

  constructor() {
    this.userFilter.valueChanges.pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed()).subscribe((search) => {
      this.store.setSearch(search ?? "");
      this._loadUsers();
    });
    effect(() => {
      localStorage.setItem("usersViewMode", this.viewMode());
    });
  }

  ngOnInit(): void {
    this.canCreate = this.accessControlService.can(
      PermissionsEnum.CONFIGURATION,
      ActionsEnum.CREATE,
    );
    this.canRead = this.accessControlService.can(
      PermissionsEnum.CONFIGURATION,
      ActionsEnum.READ,
    );
    this.canUpdate = this.accessControlService.can(
      PermissionsEnum.CONFIGURATION,
      ActionsEnum.UPDATE,
    );

    if (!this.canRead) return;

    this._loadUsers();
  }

  onPage({ pageIndex, pageSize }: PageEvent): void {
    this.store.setPage(pageIndex, pageSize);
    this._loadUsers();
  }

  onSort({ active, direction }: Sort): void {
    this.store.updateSort(direction ? (this.sortFields[active] ?? "username") : "username", direction || "asc");
    this._loadUsers();
  }

  createUser(): void {
    this.router.navigate(["/configuration/users/create"]);
  }

  editUser(user: UserDto): void {
    this.router.navigate(["/configuration/users/edit", user.id]);
  }

  private _loadUsers(): void {
    this.store.loadUsers({
      page: this.store.pageIndex(),
      size: this.store.pageSize(),
      sortBy: this.store.sortBy(),
      direction: this.store.sortDirection() as "asc" | "desc",
      search: this.store.search(),
    });
  }
}
