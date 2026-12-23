import { Component, ChangeDetectionStrategy, input, output } from "@angular/core";
import { UserDto } from "../../../data/dtos/user.dto";
import { UserCardComponent } from "../user-card/user-card.component";
import { SkeletonCardComponent } from "../../../../../shared/components/skeleton-card/skeleton-card.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { PageEvent } from "@/shared/components/app-table";
import { AppPaginator } from "@/shared/components/app-table/app-paginator.component";

@Component({
  selector: "app-users-cards",
  template: `
    @if (!isLoading() && users().length === 0) {
      <app-empty-state [message]="'No se encontraron usuarios'"></app-empty-state>
    } @else {
      <div
        class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4"
      >
        @if (isLoading()) {
          @for (row of skeletonRows(); track $index) {
            <app-skeleton-card />
          }
        } @else {
          @for (user of users(); track user.id) {
            <app-user-card
              [user]="user"
              (editUser)="editUser.emit($event)"
            />
          }
        }
      </div>

      @if (!isLoading()) {
        <app-paginator
          class="mt-2 !border-t-0 !px-0"
          [length]="length()"
          [pageIndex]="pageIndex()"
          [pageSize]="pageSize()"
          [pageSizeOptions]="[12, 24, 48]"
          [showFirstLastButtons]="true"
          aria-label="Seleccionar página de usuarios"
          (page)="page.emit($event)"
        ></app-paginator>
      }
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    UserCardComponent,
    SkeletonCardComponent,
    EmptyStateComponent,
    AppPaginator,
  ],
})
export class UsersCardsComponent {
  readonly users = input.required<UserDto[]>();
  readonly isLoading = input(false);
  readonly skeletonRows = input<unknown[]>([]);
  readonly length = input(0);
  readonly pageIndex = input(0);
  readonly pageSize = input(12);
  readonly editUser = output<UserDto>();
  readonly page = output<PageEvent>();
}
