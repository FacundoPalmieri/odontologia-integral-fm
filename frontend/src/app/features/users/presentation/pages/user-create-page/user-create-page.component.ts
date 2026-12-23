import { FloatingActionComponent } from "@/shared/components/floating-action/floating-action.component";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { Component, ElementRef, inject, OnDestroy, OnInit, signal, ViewChild } from "@angular/core";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { Router } from "@angular/router";
import { AbstractControl, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from "@angular/forms";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { Subject, takeUntil } from "rxjs";
import { PersonDataService } from "../../../../../shared/services/person-data.service";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { RoleService } from "../../../../roles/services/role.service";
import { CountryInterface, DniTypeInterface, GenderInterface, LocalityInterface, NationalityInterface, PhoneTypeInterface, ProvinceInterface } from "../../../../../shared/interfaces/person-data.interface";
import { RoleEnum } from "../../../../../shared/utils/enums/role.enum";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { UserService } from "../../../services/user.service";
import { DentistSpecialtyInterface, UserInterface } from "../../../data/interfaces/user.interface";
import { UserDto } from "../../../data/dtos/user.dto";
import { RoleInterface } from "../../../../roles/data/interfaces/role.interface";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { lucideAward, lucideBuilding, lucideCircleUser, lucideEye, lucideEyeOff, lucideIdCard, lucideKeyRound, lucideMail, lucideMap, lucideMapPin, lucidePencil, lucidePhone, lucideStethoscope, lucideUserCog, lucideUserRound, lucideVenusAndMars } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideAward, lucideBuilding, lucideCircleUser, lucideEye, lucideEyeOff, lucideIdCard, lucideKeyRound, lucideMail, lucideMap, lucideMapPin, lucidePencil, lucidePhone, lucideStethoscope, lucideUserCog, lucideUserRound, lucideVenusAndMars })],
  selector: "app-user-create-page",
  templateUrl: "./user-create-page.component.html",
  standalone: true,
  imports: [FloatingActionComponent, 
    ZardAvatarComponent,
    PageToolbarComponent,
    ReactiveFormsModule,
    ...ZardCardImports,
    ...ZardSelectImports,
    NgIcon,
    ZardInputComponent,
    ZardDatePickerComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class UserCreatePageComponent implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly snackbarService = inject(SnackbarService);
  private readonly personDataService = inject(PersonDataService);
  private readonly userService = inject(UserService);
  private readonly _destroy$ = new Subject<void>();
  private readonly roleService = inject(RoleService);
  personDataservice = inject(PersonDataService);

  userForm: FormGroup = new FormGroup({
    username: new FormControl<string>("", [
      Validators.required,
      Validators.email,
    ]),
    password1: new FormControl<string>("", [Validators.required]),
    password2: new FormControl<string>("", [
      Validators.required,
      this.passwordMatchValidator(),
    ]),
    rolesList: new FormControl<RoleInterface | null>(null, [
      Validators.required,
    ]),
    person: new FormGroup({
      id: new FormControl<number>(0, [Validators.required]),
      firstName: new FormControl<string>("", [
        Validators.required,
        Validators.maxLength(30),
      ]),
      lastName: new FormControl<string>("", [
        Validators.required,
        Validators.maxLength(30),
      ]),
      dniType: new FormControl<DniTypeInterface | null>(null, [
        Validators.required,
      ]),
      dni: new FormControl<string | null>("", [
        Validators.required,
        Validators.maxLength(30),
      ]),
      birthDate: new FormControl<Date | null>(null, [Validators.required]),
      gender: new FormControl<GenderInterface | null>(null, [
        Validators.required,
      ]),
      nationality: new FormControl<NationalityInterface | null>(null, [
        Validators.required,
      ]),
      country: new FormControl<CountryInterface | null>(null, [
        Validators.required,
      ]),
      province: new FormControl<ProvinceInterface | null>(null, [
        Validators.required,
      ]),
      locality: new FormControl<LocalityInterface | null>(null, [
        Validators.required,
      ]),
      street: new FormControl<string | null>("", [
        Validators.required,
        Validators.maxLength(30),
      ]),
      number: new FormControl<number | null>(null, [Validators.required]),
      floor: new FormControl<number | null>(null, [
        Validators.min(0),
        Validators.max(99),
      ]),
      apartment: new FormControl<string | null>(null, [
        Validators.maxLength(2),
      ]),
      contactEmails: new FormControl<string>("", [
        Validators.email,
        Validators.required,
        Validators.maxLength(50),
      ]),
      phoneType: new FormControl<PhoneTypeInterface | null>(null, [
        Validators.required,
      ]),
      phone: new FormControl<number | null>(null, [
        Validators.required,
        Validators.maxLength(20),
      ]),
    }),
  });
  maxDate = new Date();

  @ViewChild("fileInput") fileInput!: ElementRef<HTMLInputElement>;
  private selectedAvatarFile: File | null = null;

  avatarUrl = signal<string | null>(null);
  showProfessionalData = signal(false);
  hidePassword = signal(true);
  localities = signal<LocalityInterface[]>([]);
  provinces = signal<ProvinceInterface[]>([]);
  roles = signal<RoleInterface[]>([]);

  defaultAvatar = () => {
    return "img/doctor-avatar.webp";
  };

  ngOnInit() {
    this.roleService
      .getAll()
      .pipe(takeUntil(this._destroy$))
      .subscribe((response: ApiResponseInterface<RoleInterface[]>) => {
        this.roles.set(response.data);
      });

    this.userForm
      .get("rolesList")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe((role: RoleInterface | null) => {
        const selectedRole = role;

        const hasDentistOrAdministratorRole =
          selectedRole &&
          (selectedRole.name === RoleEnum.DENTIST ||
            selectedRole.name === RoleEnum.ADMINISTRATOR);
        const hasDentistRole =
          selectedRole && selectedRole.name === RoleEnum.DENTIST;

        this.showProfessionalData.set(!!hasDentistOrAdministratorRole);

        if (hasDentistOrAdministratorRole && !this.userForm.get("dentist")) {
          const validators = hasDentistRole ? [Validators.required] : [];
          this.userForm.addControl(
            "dentist",
            new FormGroup({
              licenseNumber: new FormControl<string | null>("", [
                ...validators,
                Validators.maxLength(30),
              ]),
              dentistSpecialty:
                new FormControl<DentistSpecialtyInterface | null>(
                  null,
                  validators,
                ),
            }),
          );
        } else if (
          !hasDentistOrAdministratorRole &&
          this.userForm.get("dentist")
        ) {
          this.userForm.removeControl("dentist");
        } else if (
          hasDentistOrAdministratorRole &&
          this.userForm.get("dentist")
        ) {
          const validators = hasDentistRole ? [Validators.required] : [];
          this.userForm
            .get("dentist.licenseNumber")
            ?.setValidators([...validators, Validators.maxLength(30)]);
          this.userForm
            .get("dentist.dentistSpecialty")
            ?.setValidators(validators);
          this.userForm.get("dentist.licenseNumber")?.updateValueAndValidity();
          this.userForm
            .get("dentist.dentistSpecialty")
            ?.updateValueAndValidity();
        }
      });

    this.userForm
      .get("password1")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe(() => {
        this.userForm
          .get("password2")
          ?.updateValueAndValidity({ emitEvent: false });
      });

    this.userForm
      .get("person.country")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe((country: CountryInterface) => {
        if (country) {
          this._getProvincesByCountryId(country.id);
        } else {
          this.provinces.set([]);
        }
      });

    this.userForm
      .get("person.province")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe((province: ProvinceInterface) => {
        if (province) {
          this._getLocalitiesByProvinceId(province.id);
        } else {
          this.localities.set([]);
        }
      });
  }

  ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  goBack(): void {
    this.router.navigate(["/configuration/users"]);
  }

  triggerFileInput(): void {
    this.fileInput.nativeElement.click();
  }

  compare = (
    item1:
      | GenderInterface
      | LocalityInterface
      | NationalityInterface
      | ProvinceInterface
      | CountryInterface
      | DniTypeInterface
      | PhoneTypeInterface
      | RoleInterface
      | DentistSpecialtyInterface
      | null,
    item2:
      | GenderInterface
      | LocalityInterface
      | NationalityInterface
      | ProvinceInterface
      | CountryInterface
      | DniTypeInterface
      | PhoneTypeInterface
      | RoleInterface
      | DentistSpecialtyInterface
      | null,
  ): boolean => {
    return item1 && item2 ? item1.id === item2.id : item1 === item2;
  };

  onFileSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      if (!file.type.startsWith("image/")) {
        this.snackbarService.openSnackbar(
          "El archivo debe ser una imagen",
          6000,
          "center",
          "bottom",
          SnackbarTypeEnum.Error,
        );
        return;
      }

      const reader = new FileReader();
      reader.onload = (e) => {
        this.avatarUrl.set(e.target?.result as string);
        this.userForm.markAsDirty();
      };
      reader.readAsDataURL(file);

      this.selectedAvatarFile = file;
    }
  }

  removeAvatar(): void {
    this.avatarUrl.set(null);
    this.userForm.markAsDirty();
  }

  togglePasswordVisibility(): void {
    this.hidePassword.set(!this.hidePassword());
  }

  create() {
    const formValue = this.userForm.getRawValue();
    const user: UserInterface = {
      ...formValue,
      rolesList: formValue.rolesList ? [formValue.rolesList] : [],
    };

    this.userService
      .create(user)
      .subscribe((response: ApiResponseInterface<UserDto>) => {
        this.snackbarService.openSnackbar(
          "Usuario creado correctamente",
          6000,
          "center",
          "top",
          SnackbarTypeEnum.Success,
        );
        const personId = response.data.person.id;
        if (personId && this.selectedAvatarFile) {
          this.personDataService
            .setAvatar(personId, this.selectedAvatarFile!)
            .subscribe({
              next: () => {
                this.router.navigate([
                  "/configuration/users/edit/",
                  response.data.id,
                ]);
              },
              error: () => {
                this.snackbarService.openSnackbar(
                  "Error al cargar la imagen de perfil.",
                  6000,
                  "center",
                  "bottom",
                  SnackbarTypeEnum.Error,
                );
                this.router.navigate([
                  "/configuration/users/edit/",
                  response.data.id,
                ]);
              },
            });
        } else {
          this.router.navigate([
            "/configuration/users/edit/",
            response.data.id,
          ]);
        }
      });
  }

  private _getProvincesByCountryId(id: number) {
    this.personDataService
      .getProvinceByCountryId(id)
      .pipe(takeUntil(this._destroy$))
      .subscribe((response: ApiResponseInterface<ProvinceInterface[]>) => {
        this.provinces.set(response.data);
      });
  }

  private _getLocalitiesByProvinceId(id: number) {
    this.personDataService
      .getLocalityByProvinceId(id)
      .pipe(takeUntil(this._destroy$))
      .subscribe((response: ApiResponseInterface<LocalityInterface[]>) => {
        this.localities.set(response.data);
      });
  }

  private passwordMatchValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const password = this.userForm?.get("password1")?.value;
      const confirmPassword = control.value;

      if (!password || !confirmPassword) {
        return null;
      }

      return password === confirmPassword ? null : { passwordsMismatch: true };
    };
  }
}
