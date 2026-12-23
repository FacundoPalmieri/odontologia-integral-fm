import { FloatingActionComponent } from "@/shared/components/floating-action/floating-action.component";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { Component, ElementRef, inject, OnDestroy, OnInit, signal, ViewChild } from "@angular/core";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { Router } from "@angular/router";
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { Subject, takeUntil } from "rxjs";
import { PersonDataService } from "../../../../../shared/services/person-data.service";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { CountryInterface, DniTypeInterface, GenderInterface, HealthPlanInterface, LocalityInterface, NationalityInterface, PhoneTypeInterface, ProvinceInterface } from "../../../../../shared/interfaces/person-data.interface";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { PatientService } from "../../../services/patient.service";
import { MedicalHistoryRiskInterface } from "../../../data/interfaces/medical-history.interface";
import { PatientInterface } from "../../../data/interfaces/patient.interface";
import { PatientDto } from "../../../data/dtos/patient.dto";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardTextareaComponent } from "@/shared/components/textarea/textarea.component";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideBuilding, lucideCircleUser, lucideCircleX, lucideCross, lucideIdCard, lucideMail, lucideMap, lucideMapPin, lucidePencil, lucidePhone, lucidePlus, lucideStethoscope, lucideUserRound, lucideVenusAndMars } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideBuilding, lucideCircleUser, lucideCircleX, lucideCross, lucideIdCard, lucideMail, lucideMap, lucideMapPin, lucidePencil, lucidePhone, lucidePlus, lucideStethoscope, lucideUserRound, lucideVenusAndMars })],
  selector: "app-patient-create-page",
  templateUrl: "./patient-create-page.component.html",
  standalone: true,
  imports: [FloatingActionComponent, 
    ZardAvatarComponent,
    PageToolbarComponent,
    ReactiveFormsModule,
    CardIconTitleComponent,
    ...ZardCardImports,
    ...ZardSelectImports,
    NgIcon,
    ...ZardTooltipImports,
    ZardTextareaComponent,
    ZardInputComponent,
    ZardDatePickerComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class PatientCreatePageComponent implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly snackbarService = inject(SnackbarService);
  private readonly patientService = inject(PatientService);
  private readonly _destroy$ = new Subject<void>();
  personDataService = inject(PersonDataService);

  patientForm: FormGroup = new FormGroup({});
  maxDate = new Date();

  @ViewChild("fileInput") fileInput!: ElementRef<HTMLInputElement>;
  private selectedAvatarFile: File | null = null;
  avatarUrl = signal<string | null>(null);

  localities = signal<LocalityInterface[]>([]);
  provinces = signal<ProvinceInterface[]>([]);

  defaultAvatar = () => {
    const gender = this.patientForm.get("person.gender")?.value;
    const genderName = gender?.name?.toLowerCase();
    return genderName === "femenino"
      ? "img/women-avatar.webp"
      : "img/men-avatar.webp";
  };

  constructor() {
    this._loadForm();
  }

  ngOnInit() {
    this.patientForm
      .get("person.country")
      ?.valueChanges.pipe(takeUntil(this._destroy$))
      .subscribe((country: CountryInterface) => {
        if (country) {
          this._getProvincesByCountryId(country.id);
        } else {
          this.provinces.set([]);
        }
      });

    this.patientForm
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
    this.router.navigate(["/patients"]);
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
      | HealthPlanInterface
      | null,
    item2:
      | GenderInterface
      | LocalityInterface
      | NationalityInterface
      | ProvinceInterface
      | CountryInterface
      | DniTypeInterface
      | PhoneTypeInterface
      | HealthPlanInterface
      | null,
  ): boolean => {
    return item1 && item2 ? item1.id === item2.id : item1 === item2;
  };

  onFileSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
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
      reader.onload = (e) => {
        this.avatarUrl.set(e.target?.result as string);
        this.patientForm.markAsDirty();
      };
      reader.readAsDataURL(file);

      this.selectedAvatarFile = file;
    }
  }

  removeAvatar(): void {
    this.avatarUrl.set(null);
    this.patientForm.markAsDirty();
  }

  create() {
    const patientForm: PatientInterface = this.patientForm.getRawValue();
    const medicalRisks: MedicalHistoryRiskInterface[] =
      this.getMedicalRisksValue();
    const patientValues = { ...patientForm, medicalRisks: medicalRisks };

    this.patientService
      .create(patientValues)
      .subscribe((response: ApiResponseInterface<PatientDto>) => {
        this.snackbarService.openSnackbar(
          "El paciente ha sido creado con éxito.",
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
                this.router.navigate(["/patients/edit/", personId]);
              },
              error: () => {
                this.snackbarService.openSnackbar(
                  "Error al cargar la imagen de perfil.",
                  6000,
                  "center",
                  "bottom",
                  SnackbarTypeEnum.Error,
                );
                this.router.navigate(["/patients/edit/", personId]);
              },
            });
        } else {
          this.router.navigate(["/patients/edit/", personId]);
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

  private _loadForm() {
    this.patientForm = new FormGroup({
      person: new FormGroup({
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
        birthDate: new FormControl<Date | null>(null, [
          Validators.required,
          Validators.maxLength(30),
        ]),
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
      healthPlan: new FormControl<HealthPlanInterface | null>(null),
      affiliateNumber: new FormControl<string | null>(null, [
        Validators.maxLength(20),
      ]),
      medicalRisks: new FormArray([]),
    });
  }

  get medicalRisks(): FormArray {
    return this.patientForm.get("medicalRisks") as FormArray;
  }

  addMedicalRisk() {
    this.medicalRisks.push(
      new FormGroup({
        selectedRisk: new FormControl<MedicalHistoryRiskInterface | null>(
          null,
          [Validators.required],
        ),
        observation: new FormControl<string>("", [Validators.maxLength(500)]),
      }),
    );
  }

  getMedicalRisksValue(): MedicalHistoryRiskInterface[] {
    return this.medicalRisks.controls.map((ctrl) => {
      const risk = ctrl.value.selectedRisk;
      return {
        id: risk.id,
        name: risk.name,
        observation: ctrl.value.observation,
      };
    });
  }

  removeMedicalRisk(index: number) {
    this.medicalRisks.removeAt(index);
  }
}
