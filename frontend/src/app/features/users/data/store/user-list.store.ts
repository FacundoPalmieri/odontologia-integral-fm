import { inject, DestroyRef, computed } from "@angular/core";
import {
  patchState,
  signalStore,
  withComputed,
  withMethods,
  withState,
} from "@ngrx/signals";
import { rxMethod } from "@ngrx/signals/rxjs-interop";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { catchError, of, pipe, switchMap, tap } from "rxjs";
import { PersonDataService } from "../../../../shared/services/person-data.service";
import { SnackbarService } from "../../../../shared/services/snackbar.service";
import { SnackbarTypeEnum } from "../../../../shared/utils/enums/snackbar-type.enum";
import { UserDto } from "../dtos/user.dto";
import { initialUserListState, LoadUsersParams } from "./user-list.state";
import { UserService } from "../../services/user.service";
import {
  ApiResponseInterface,
  PagedDataInterface,
} from "../../../../shared/interfaces/api-response.interface";

export const UserListStore = signalStore(
  { providedIn: "root" },

  withState(initialUserListState),

  withComputed((state) => ({
    hasUsers: computed(() => state.users().length > 0),
    isEmpty: computed(() => !state.isLoading() && state.users().length === 0),
  })),

  withMethods(
    (
      store,
      userService = inject(UserService),
      personDataService = inject(PersonDataService),
      snackbarService = inject(SnackbarService),
      destroyRef = inject(DestroyRef),
    ) => ({
      updateSort(sortBy: string, direction: string): void {
        patchState(store, { sortBy, sortDirection: direction, pageIndex: 0 });
      },

      setPage(pageIndex: number, pageSize: number): void {
        patchState(store, { pageIndex, pageSize });
      },

      setSearch(search: string): void {
        patchState(store, { search, pageIndex: 0 });
      },

      loadUsers: rxMethod<LoadUsersParams>(
        pipe(
          tap(() => patchState(store, { isLoading: true, error: null })),

          switchMap(({ page, size, sortBy, direction, search }) =>
            userService.getAll(page, size, sortBy, direction, search).pipe(
              tap(
                (
                  response: ApiResponseInterface<PagedDataInterface<UserDto[]>>,
                ) => {
                  const users = response.data?.content ?? [];

                  patchState(store, {
                    users,
                    totalElements: response.data?.totalElements ?? 0,
                    isLoading: false,
                  });

                  users
                    .filter((user) => !!user.person?.id)
                    .forEach((user) => {
                      personDataService
                        .getAvatar(user.person.id)
                        .pipe(takeUntilDestroyed(destroyRef))
                        .subscribe((avatar: string | null) => {
                          patchState(store, {
                            users: store
                              .users()
                              .map((u) =>
                                u.id === user.id
                                  ? {
                                      ...u,
                                      avatarUrl:
                                        avatar ?? "img/doctor-avatar.webp",
                                    }
                                  : u,
                              ),
                          });
                        });
                    });
                },
              ),

              catchError((err) => {
                console.error("[UserListStore] Failed to load users:", err);
                snackbarService.openSnackbar(
                  "Error al cargar usuarios.",
                  6000,
                  "center",
                  "top",
                  SnackbarTypeEnum.Error,
                );
                patchState(store, {
                  isLoading: false,
                  error: "Error al cargar usuarios",
                });
                return of(null);
              }),
            ),
          ),
        ),
      ),
    }),
  ),
);
