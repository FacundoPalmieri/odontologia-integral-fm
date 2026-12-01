import { Component, inject, OnInit, signal } from "@angular/core";
import { AbstractControl, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from "@angular/forms";
import { Subscription } from "rxjs";
import { ActivatedRoute } from "@angular/router";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { LoaderService } from "../../../../../core/services/loader.service";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { AuthService } from "../../../services/auth.service";
import { ResetPasswordInterface } from "../../../data/interfaces/auth.interface";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { lucideEye, lucideEyeOff } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideEye, lucideEyeOff })],
  selector: "app-password-recovery",
  templateUrl: "./password-recovery.component.html",
  styleUrls: ["./password-recovery.component.scss"],
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ...ZardCardImports,
    NgIcon,
    ZardInputComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class PasswordRecoveryComponent implements OnInit {
  private routeSub: Subscription | undefined;

  route = inject(ActivatedRoute);
  authService = inject(AuthService);
  snackbarService = inject(SnackbarService);
  loaderService = inject(LoaderService);
  hidePassword = signal(true);
  passwordRecoveryForm: FormGroup;
  token: string | null = null;
  hideResetPasswordForm = signal(false);

  constructor() {
    this.passwordRecoveryForm = new FormGroup(
      {
        password: new FormControl<string>("", [Validators.required]),
        confirmPassword: new FormControl<string>("", [Validators.required]),
      },
      { validators: this.passwordsMatchValidator },
    );
  }

  ngOnInit(): void {
    this.routeSub = this.route.queryParams.subscribe((params) => {
      this.token = params["token"];
    });
  }

  ngOnDestroy(): void {
    if (this.routeSub) {
      this.routeSub.unsubscribe();
    }
  }

  togglePasswordVisibility(): void {
    this.hidePassword.set(!this.hidePassword());
  }

  private passwordsMatchValidator: ValidatorFn = (
    control: AbstractControl,
  ): ValidationErrors | null => {
    const formGroup = control as FormGroup;
    const password = formGroup.get("password")?.value;
    const confirmPassword = formGroup.get("confirmPassword")?.value;

    return password === confirmPassword ? null : { passwordsMismatch: true };
  };

  resetPassword() {
    if (this.passwordRecoveryForm.invalid || !this.token) return;

    const { password, confirmPassword } = this.passwordRecoveryForm.value;
    const resetData: ResetPasswordInterface = {
      token: this.token,
      newPassword1: password,
      newPassword2: confirmPassword,
    };

    this.loaderService.show();
    this.authService.resetPassword(resetData).subscribe({
      next: (response: ApiResponseInterface<string>) => {
        this.loaderService.hide();
        this.snackbarService.openSnackbar(
          response.message,
          3000,
          "center",
          "top",
          SnackbarTypeEnum.Success,
        );
        this.hideResetPasswordForm.set(true);
      },
      error: () => {
        this.loaderService.hide();
      },
    });
  }

  get isFormValid(): boolean {
    return this.passwordRecoveryForm.valid;
  }
}
