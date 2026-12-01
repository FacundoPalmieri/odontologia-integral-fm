import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { Component, effect, ElementRef, inject, OnDestroy, OnInit, signal, ViewChild } from "@angular/core";
import { CommonModule } from "@angular/common";
import { Subject, takeUntil } from "rxjs";
import { PersonInterface } from "../../../../../shared/interfaces/person.interface";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { Router } from "@angular/router";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { PersonDataService } from "../../../../../shared/services/person-data.service";
import { EntityTypeEnum } from "../../../../../shared/utils/enums/entity-type.enum";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { PersonDataEditDialogComponent } from "../../components/person-data-edit-dialog/person-data-edit-dialog.component";
import { AuthService } from "../../../../auth/services/auth.service";
import { AttachedFileComponent } from "../../../../../shared/components/attached-file/attached-file.component";
import { UserService } from "../../../services/user.service";
import { UserInterface } from "../../../data/interfaces/user.interface";
import { LocalStorageService } from "../../../../../shared/services/local-storage.service";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideCalendarClock, lucideFileUp, lucideLockOpen, lucidePencil, lucideTrash2 } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCalendarClock, lucideFileUp, lucideLockOpen, lucidePencil, lucideTrash2 })],
  selector: "app-user-profile",
  templateUrl: "./user-profile.component.html",
  styleUrls: ["./user-profile.component.scss"],
  standalone: true,
  imports: [
    ZardAvatarComponent,
    CommonModule,
    AttachedFileComponent,
    CardIconTitleComponent,
    ...ZardCardImports,
    ZardBadgeComponent,
    NgIcon,
    ZardButtonComponent,
  ],
})
export class UserProfileComponent implements OnInit, OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly userService = inject(UserService);
  private readonly authService = inject(AuthService);
  private readonly snackbarService = inject(SnackbarService);
  private readonly router = inject(Router);
  private readonly personDataService = inject(PersonDataService);
  private readonly dialog = inject(DialogService);
  private readonly localStorageService = inject(LocalStorageService);

  @ViewChild("inputAvatar") inputAvatar!: ElementRef<HTMLInputElement>;

  userId = signal<number>(0);
  user = signal<UserInterface | null>(null);
  selectedTabIndex = signal<number>(0);
  avatar = signal<string | null>(null);
  canDeleteAvatar = signal<boolean>(false);
  selectedPreference = signal<string | null>(null);

  entityTypeEnum = EntityTypeEnum;

  constructor() {
    effect(() => {
      if (this.userId()) {
        this.userService
          .getById(this.userId())
          .pipe(takeUntil(this._destroy$))
          .subscribe((response: ApiResponseInterface<UserInterface>) => {
            if (!response.data || !response.data.person) {
              this.snackbarService.openSnackbar(
                "Ha ocurrido un error.",
                6000,
                "center",
                "bottom",
                SnackbarTypeEnum.Error,
              );
              this.router.navigate(["/"]);
            } else {
              this.user.set(response.data);
            }
          });
      }
    });

    effect(() => {
      if (this.user()) {
        this.personDataService
          .getAvatar(this.user()?.person?.id!)
          .subscribe((avatar: string | null) => {
            if (avatar) {
              this.avatar.set(avatar);
              this.canDeleteAvatar.set(true);
            } else {
              this.avatar.set("img/doctor-avatar.webp");
              this.canDeleteAvatar.set(false);
            }
          });
      }
    });
  }

  ngOnInit(): void {
    this.userId.set(this.localStorageService.getUserData()!.idUser);
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  triggerFileInput(): void {
    this.inputAvatar.nativeElement.click();
  }

  removeAvatar(): void {
    this.personDataService
      .removeAvatar(this.user()?.person?.id!)
      .subscribe(() => {
        this.personDataService
          .getAvatar(this.user()?.person?.id!)
          .subscribe((avatar: string | null) => {
            if (avatar) {
              this.avatar.set(avatar);
              this.canDeleteAvatar.set(true);
            } else {
              this.avatar.set("img/doctor-avatar.webp");
              this.canDeleteAvatar.set(false);
            }
          });
        this.snackbarService.openSnackbar(
          "Imagen de perfil eliminada.",
          6000,
          "center",
          "top",
          SnackbarTypeEnum.Success,
        );
      });
  }

  onFileSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    if (!file.type.startsWith("image/")) {
      this.snackbarService.openSnackbar(
        "El archivo debe ser una imagen.",
        6000,
        "center",
        "bottom",
        SnackbarTypeEnum.Error,
      );
      return;
    }
    const reader = new FileReader();
    const oldAvatar = this.avatar();
    reader.onload = (e) => {
      this.avatar.set(e.target?.result as string);
    };
    reader.readAsDataURL(file);

    if (this.user()?.person?.id) {
      this.personDataService
        .setAvatar(this.user()?.person?.id!, file)
        .pipe(takeUntil(this._destroy$))
        .subscribe({
          next: () => {
            this.snackbarService.openSnackbar(
              "Imagen de perfil actualizada correctamente.",
              6000,
              "center",
              "top",
              SnackbarTypeEnum.Success,
            );
            this.canDeleteAvatar.set(true);
          },
          error: () => {
            this.avatar.set(oldAvatar);
          },
        });
    }
  }

  openEditPersonDialog(): void {
    const dialogRef = this.dialog.open(PersonDataEditDialogComponent, {
      data: {
        personData: this.user()?.person,
      },
      width: "920px",
      maxHeight: "90vh",
    });

    dialogRef.afterClosed().subscribe((result: PersonInterface | undefined) => {
      if (result) {
        const updatedUser: UserInterface = {
          ...this.user()!,
          person: result,
        };

        this.userService
          .update(updatedUser)
          .pipe(takeUntil(this._destroy$))
          .subscribe({
            next: () => {
              this.snackbarService.openSnackbar(
                "Datos personales actualizados correctamente.",
                6000,
                "center",
                "top",
                SnackbarTypeEnum.Success,
              );

              this.userService
                .getById(this.userId())
                .pipe(takeUntil(this._destroy$))
                .subscribe(
                  (userResponse: ApiResponseInterface<UserInterface>) => {
                    this.user.set(userResponse.data);
                  },
                );
            },
          });
      }
    });
  }

  goToAvailability(): void {
    this.router.navigate(["/dentist-availability", this.user()?.person?.id]);
  }

  requestPasswordReset(): void {
    this.authService.requestPasswordReset(this.user()?.person?.contactEmails);
  }
}
