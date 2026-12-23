import { FloatingActionComponent } from "@/shared/components/floating-action/floating-action.component";
import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { Component, effect, ElementRef, inject, OnDestroy, OnInit, signal, ViewChild } from "@angular/core";
import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";
import { Router, ActivatedRoute } from "@angular/router";
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { Subject, takeUntil } from "rxjs";
import { PersonDataService } from "../../../../../shared/services/person-data.service";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { CountryInterface, DniTypeInterface, GenderInterface, HealthPlanInterface, LocalityInterface, NationalityInterface, PhoneTypeInterface, ProvinceInterface } from "../../../../../shared/interfaces/person-data.interface";
import { CommonModule } from "@angular/common";
import { AddMedicalRiskDialogComponent } from "./add-medical-risk-dialog/add-medical-risk-dialog.component";
import { ActionsEnum, PermissionsEnum } from "../../../../../shared/utils/enums/permissions.enum";
import { EntityTypeEnum } from "../../../../../shared/utils/enums/entity-type.enum";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { AccessControlService } from "../../../../../core/services/access-control.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { mockOdontogram1 } from "../../../../../shared/utils/mocks/odontogram.mock";
import { AttachedFileComponent } from "../../../../../shared/components/attached-file/attached-file.component";
import { PatientService } from "../../../services/patient.service";
import { PatientInterface } from "../../../data/interfaces/patient.interface";
import { MedicalHistoryRiskInterface } from "../../../data/interfaces/medical-history.interface";
import { PatientDto } from "../../../data/dtos/patient.dto";
import { ConsultationService } from "../../../../appointments/services/consultation.service";
import { ConsultationHistoryItem } from "../../../data/interfaces/clinical-context.interface";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardDatePickerComponent } from "@/shared/components/date-picker/date-picker.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { CdkTableModule } from "@angular/cdk/table";
import { AppPaginator, AppTableDataSource } from "@/shared/components/app-table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { ZardTabsImports } from "@/shared/components/tabs/tabs.imports";
import { lucideBuilding, lucideCircleUser, lucideCircleX, lucideCross, lucideFileSearch, lucideFileUp, lucideIdCard, lucideMail, lucideMap, lucideMapPin, lucidePencil, lucidePhone, lucidePlus, lucideTrash2, lucideTriangleAlert, lucideUserRound, lucideVenusAndMars } from "@ng-icons/lucide";

const CONSULTATION_STATUS: Record<string, string> = {
  WAITING_ROOM: "En espera",
  IN_CONSULTATION: "En consulta",
  FINISHED: "Finalizada",
};

@Component({
  viewProviders: [provideIcons({ lucideBuilding, lucideCircleUser, lucideCircleX, lucideCross, lucideFileSearch, lucideFileUp, lucideIdCard, lucideMail, lucideMap, lucideMapPin, lucidePencil, lucidePhone, lucidePlus, lucideTrash2, lucideTriangleAlert, lucideUserRound, lucideVenusAndMars })],
  selector: "app-patient-edit-page",
  templateUrl: "./patient-edit-page.component.html",
  imports: [FloatingActionComponent, 
    ZardAvatarComponent,
    EmptyStateComponent,
    CommonModule,
    PageToolbarComponent,
    ReactiveFormsModule,
    AttachedFileComponent,
    CardIconTitleComponent,
    ...ZardCardImports,
    ...ZardSelectImports,
    NgIcon,
    CdkTableModule,
    AppPaginator,
    ...APP_TABLE_STYLE,
    ZardInputComponent,
    ZardDatePickerComponent,
    ...ZardFieldImports,
    ...ZardTabsImports,
    ZardButtonComponent,
  ],
})
export class PatientEditPageComponent implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly snackbarService = inject(SnackbarService);
  private readonly patientService = inject(PatientService);
  private readonly _destroy$ = new Subject<void>();
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly dialog = inject(DialogService);
  private readonly consultationService = inject(ConsultationService);
  private readonly accessControlService = inject(AccessControlService);
  personDataService = inject(PersonDataService);

  private selectedAvatarFile: File | null = null;

  @ViewChild("fileInput") fileInput!: ElementRef<HTMLInputElement>;

  patientForm: FormGroup = new FormGroup({});
  maxDate = new Date();
  patientId: number | null = null;
  displayedColumns: string[] = ["dateTime", "dentistName", "consultationStatus"];
  consultations = signal<ConsultationHistoryItem[]>([]);
  /** Consultations paged on the client, 10 per page. */
  readonly consultationsDataSource = new AppTableDataSource<ConsultationHistoryItem>();
  @ViewChild(AppPaginator) set paginator(paginator: AppPaginator) {
    this.consultationsDataSource.paginator = paginator;
  }
  readonly statusLabel = (s: string) => CONSULTATION_STATUS[s] ?? s;
  entityTypeEnum = EntityTypeEnum;

  avatarUrl = signal<string | null>(null);
  /** Initials shown in the avatar while the patient has no photo. */
  initials(): string {
    const person = this.patientForm?.getRawValue?.().person ?? {};
    return `${person.firstName?.[0] ?? ""}${person.lastName?.[0] ?? ""}`.toUpperCase();
  }

  /** "DNI 30100200 · 25 años · OSDE" under the patient's name. */
  patientMeta(): string {
    const v = this.patientForm?.getRawValue?.() ?? {};
    const person = v.person ?? {};
    return [person.dni && `DNI ${person.dni}`, person.age && `${person.age} años`, v.healthPlan?.name].filter(Boolean).join(" · ");
  }
  canDeleteAvatar = signal<boolean>(false);
  patient = signal<PatientInterface>({} as PatientInterface);
  medicalRisks = signal<MedicalHistoryRiskInterface[]>([]);
  readonly riskColumns = ["name", "observation"];
  localities = signal<LocalityInterface[]>([]);
  provinces = signal<ProvinceInterface[]>([]);
  canUpdate = signal<boolean>(false);
  canUpload = signal<boolean>(false);

  constructor() {
    effect(() => (this.consultationsDataSource.data = this.consultations()));
    this._loadForm();
    this._getPatientIdFromRoute();
    this._loadPermissionsFlags();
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

    if (!this.canUpdate()) {
      this.patientForm.get("person.dniType")?.disable();
      this.patientForm.get("person.nationality")?.disable();
      this.patientForm.get("person.gender")?.disable();
      this.patientForm.get("person.phoneType")?.disable();
      this.patientForm.get("person.country")?.disable();
      this.patientForm.get("person.province")?.disable();
      this.patientForm.get("person.locality")?.disable();
      this.patientForm.get("healthPlan")?.disable();
      this.patientForm.get("person.birthDate")?.disable();
    }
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
    if (!file) return;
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
      this.patientForm.markAsDirty();
    };
    reader.readAsDataURL(file);

    const personId = this.patientForm.get("person.id")?.value;
    if (personId) {
      this.personDataService
        .setAvatar(personId, file)
        .pipe(takeUntil(this._destroy$))
        .subscribe({
          next: () => {
            this.canDeleteAvatar.set(true);
            this.snackbarService.openSnackbar(
              "Imagen de perfil actualizada.",
              6000,
              "center",
              "top",
              SnackbarTypeEnum.Success,
            );
          },
          error: () => {
            this.snackbarService.openSnackbar(
              "Error al actualizar la imagen de perfil.",
              6000,
              "center",
              "top",
              SnackbarTypeEnum.Error,
            );
          },
        });
    }
  }

  removeAvatar(): void {
    this.personDataService.removeAvatar(this.patientId!).subscribe(() => {
      this.personDataService
        .getAvatar(this.patientId!)
        .subscribe((avatar: string | null) => {
          if (avatar) {
            this.avatarUrl.set(avatar);
          } else {
            this.avatarUrl.set(null);
          }
        });
      this.canDeleteAvatar.set(false);
      this.snackbarService.openSnackbar(
        "Imagen de perfil eliminada.",
        6000,
        "center",
        "top",
        SnackbarTypeEnum.Success,
      );
    });
  }

  /** The clinical context is per patient; the page is reached through the latest consultation. */
  goToClinicalState() {
    this.router.navigate([`patients/${this.patientId}/clinical-state`]);
  }

  save() {
    const patient: PatientInterface = this.patientForm.getRawValue();

    this.patientService
      .update(patient)
      .subscribe((response: ApiResponseInterface<PatientDto>) => {
        if (this.selectedAvatarFile && patient.person?.id) {
          this.personDataService
            .setAvatar(patient.person.id, this.selectedAvatarFile)
            .subscribe(() => {
              this.selectedAvatarFile = null;
              this.canDeleteAvatar.set(true);
              this.router.navigate([
                "/patients/edit/",
                response.data.person.id,
              ]);
            });
        } else {
          this.snackbarService.openSnackbar(
            "El paciente ha sido modificado.",
            6000,
            "center",
            "top",
            SnackbarTypeEnum.Success,
          );
          this.router.navigate(["/patients/edit/", response.data.person.id]);
        }
        this._loadPatientData();
      });
  }

  openAddMedicalRiskDialog() {
    const personId = this.patientForm.get("person.id")?.value;
    const dialogRef = this.dialog.open(AddMedicalRiskDialogComponent, {
      width: "800px",
      data: {
        patientId: personId,
        medicalRisks: this.medicalRisks(),
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result) {
        this._loadPatientData();
      }
    });
  }

  private _loadPermissionsFlags() {
    this.canUpdate.set(
      this.accessControlService.can(
        PermissionsEnum.PATIENTS,
        ActionsEnum.UPDATE,
      ),
    );
    this.canUpload.set(
      this.accessControlService.can(
        PermissionsEnum.PATIENTS,
        ActionsEnum.UPLOAD,
      ),
    );
  }

  private _loadForm() {
    this.patientForm = new FormGroup({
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
      healthPlan: new FormControl<HealthPlanInterface | null>(null),
      affiliateNumber: new FormControl<string | null>(null, [
        Validators.maxLength(20),
      ]),
      medicalRisks: new FormArray<FormControl<MedicalHistoryRiskInterface>>([]),
    });
  }

  private _getPatientIdFromRoute() {
    this.activatedRoute.params.subscribe((params) => {
      this.patientId = params["id"];
      if (this.patientId) {
        this._loadPatientData();
      } else {
        this.snackbarService.openSnackbar(
          "El paciente no se pudo cargar correctamente.",
          6000,
          "center",
          "bottom",
          SnackbarTypeEnum.Error,
        );
        this.goBack();
      }
    });
  }

  private _loadConsultations() {
    if (!this.accessControlService.can(PermissionsEnum.CONSULTATION, ActionsEnum.READ)) return;
    this.consultationService
      .getHistoryByPatient(this.patientId!)
      .subscribe(({ data }) => this.consultations.set(data));
  }

  private _loadPatientData() {
    if (!this.patientId) return;
    this._loadConsultations();

    this.patientService
      .getById(this.patientId)
      .subscribe((response: ApiResponseInterface<PatientInterface>) => {
        this.patient.set(response.data);
        this._populateForm(this.patient());

        if (response.data.person?.id) {
          this.personDataService
            .getAvatar(response.data.person.id)
            .subscribe((avatar: string | null) => {
              this.canDeleteAvatar.set(!!avatar);
              if (avatar) {
                this.avatarUrl.set(avatar);
              } else {
                this.avatarUrl.set(null);
              }
            });
        }
      });
  }

  private _populateForm(patient: PatientInterface) {
    this.patientForm.patchValue({
      person: {
        id: patient.person?.id,
        firstName: patient.person?.firstName,
        lastName: patient.person?.lastName,
        dniType: patient.person?.dniType,
        dni: patient.person?.dni,
        birthDate: patient.person.birthDate
          ? new Date(patient.person.birthDate)
          : null,
        gender: patient.person?.gender,
        nationality: patient.person?.nationality,
        country: patient.person?.country,
        province: patient.person?.province,
        locality: patient.person?.locality,
        street: patient.person?.street,
        number: patient.person?.number,
        floor: patient.person?.floor,
        apartment: patient.person?.apartment,
        contactEmails: patient.person?.contactEmails,
        phoneType: patient.person?.phoneType,
        phone: patient.person?.phone,
      },
      affiliateNumber: patient.affiliateNumber,
      healthPlan: patient.healthPlan,
    });

    const risksArray = this.patientForm.get("medicalRisks") as FormArray;
    risksArray.clear();
    if (Array.isArray(patient.medicalRisks)) {
      patient.medicalRisks.forEach((risk) => {
        risksArray.push(new FormControl(risk));
      });
    }
    this.medicalRisks.set(risksArray.value);
    this.patientForm.markAsPristine();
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
}
