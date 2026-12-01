import { LucideIconPipe } from "@/shared/pipes/lucide-icon.pipe";
import { Component, computed, inject, OnDestroy, signal } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { LoginInterface, UserDataInterface } from "../../../data/interfaces/auth.interface";
import { LoaderService } from "../../../../../core/services/loader.service";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { Router, RouterLink } from "@angular/router";
import { Subject, takeUntil } from "rxjs";
import { EDarkModes, ZardDarkMode } from "@/shared/services/dark-mode";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { AuthService } from "../../../services/auth.service";
import { LocalStorageService } from "../../../../../shared/services/local-storage.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { lucideArrowLeft, lucideCheck, lucideStethoscope } from "@ng-icons/lucide";


@Component({
  viewProviders: [provideIcons({ lucideArrowLeft, lucideCheck, lucideStethoscope })],
  selector: "app-login",
  templateUrl: "./login.component.html",
  standalone: true,
  imports: [
    RouterLink,
    LucideIconPipe,
    ReactiveFormsModule,
    ZardInputComponent,
    NgIcon,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class LoginComponent implements OnDestroy {
  private readonly _destroy$ = new Subject<void>();
  private readonly authService = inject(AuthService);
  private readonly localStorageService = inject(LocalStorageService);
  private readonly loaderService = inject(LoaderService);
  private readonly snackbarService = inject(SnackbarService);
  private readonly router = inject(Router);
  private readonly darkMode = inject(ZardDarkMode);
  loginForm: FormGroup;
  forgotPasswordForm: FormGroup;
  hidePassword = signal(true);
  isForgotPassword = signal(false);
  resetPasswordSent = signal(false);

  isDarkTheme = computed(() => {
    return this.darkMode.themeMode() === EDarkModes.DARK;
  });

  logoPath = computed(() => {
    return this.isDarkTheme()
      ? "img/logo_transparent.svg"
      : "img/logo_inverted_transparent.svg";
  });

  constructor() {
    this.loginForm = new FormGroup({
      username: new FormControl<string>("fmazzota@gmail.com", [
        Validators.required,
        Validators.email,
      ]),
      password: new FormControl<string>("$FlorMazzotta12345678", [
        Validators.required,
      ]),
      // username: new FormControl<string>("equintans@gmail.com", [
      //   Validators.required,
      //   Validators.email,
      // ]),
      // password: new FormControl<string>("$EmmaQuintans12345678", [
      //   Validators.required,
      // ]),
      // username: new FormControl<string>(
      //   "matiasnicolasiglesiasseliman@gmail.com",
      //   [Validators.required, Validators.email]
      // ),
      // password: new FormControl<string>("$MatiasIglesias12345678", [
      //   Validators.required,
      // ]),
    });

    this.forgotPasswordForm = new FormGroup({
      email: new FormControl<string>("", [
        Validators.required,
        Validators.email,
      ]),
    });
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  clickEvent(event: MouseEvent) {
    this.hidePassword.set(!this.hidePassword());
    event.stopPropagation();
  }

  toggleForgotPassword() {
    this.isForgotPassword.set(!this.isForgotPassword());
    this.resetPasswordSent.set(false);
  }

  login() {
    if (this.loginForm.invalid) return;

    const loginData: LoginInterface = this.loginForm.value;
    this.loaderService.show();
    this.authService
      .login(loginData)
      .pipe(takeUntil(this._destroy$))
      .subscribe({
        next: (response: ApiResponseInterface<UserDataInterface>) => {
          this.localStorageService.doLogin(response.data);
          this.loaderService.hide();
          this.router.navigate(["/"]);
        },
        error: () => {
          this.loaderService.hide();
        },
      });
  }

  requestPasswordReset() {
    if (this.forgotPasswordForm.invalid) return;

    const email: string = this.forgotPasswordForm.value.email;
    this.loaderService.show();

    this.authService
      .resetPasswordRequest(email)
      .pipe(takeUntil(this._destroy$))
      .subscribe({
        next: (response: ApiResponseInterface<string>) => {
          this.resetPasswordSent.set(true);
          this.loaderService.hide();
          this.snackbarService.openSnackbar(
            response.message,
            6000,
            "center",
            "bottom",
            SnackbarTypeEnum.Success,
          );
        },
        error: () => {
          this.loaderService.hide();
        },
      });
  }
}
