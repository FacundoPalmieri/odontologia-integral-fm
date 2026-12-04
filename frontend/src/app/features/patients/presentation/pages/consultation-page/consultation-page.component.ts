import { Component, ChangeDetectionStrategy, signal, computed, inject, OnInit } from "@angular/core";
import { ActivatedRoute, Router } from "@angular/router";
import { forkJoin } from "rxjs";
import { OdontogramComponent } from "../../../../odontogram/presentation/pages/odontogram/odontogram.component";
import { ConsultationPatientHeaderComponent, MockConsultation } from "../../components/consultation-patient-header/consultation-patient-header.component";
import { PrestationRow, PrestationTableComponent } from "../../components/prestation-table/prestation-table.component";
import { AddPrestationDialogComponent } from "../../components/add-prestation-dialog/add-prestation-dialog.component";
import { ConsultationSummaryPanelComponent } from "../../components/consultation-summary-panel/consultation-summary-panel.component";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { PatientService } from "../../../services/patient.service";
import { PersonDataService } from "../../../../../shared/services/person-data.service";
import { PatientInterface } from "../../../data/interfaces/patient.interface";
import { OdontogramInterface } from "../../../../odontogram/data/interfaces/odontogram.interface";
import { FormControl } from "@angular/forms";
import { ConsultationObservationsPanelComponent } from "../../components/consultation-observations-panel/consultation-observations-panel.component";
import { CatalogTreeStore } from "../../../data/store/catalog-tree.store";
import { ProsthesesStore } from "../../../data/store/prostheses.store";
import { CurrentPromotionsStore } from "../../../data/store/current-promotions.store";
import { buildConsultationInstanceRequest } from "../../../utils/build-consultation-instance-request";
import { scopeLabel } from "../../../utils/scope-label";
import { selectionLabel } from "../../../../odontogram/utils/odontogram-selection";
import { ToothFaceEnum } from "../../../../odontogram/utils/enums/tooth-face.enum";
import { ToothInterface } from "../../../../odontogram/data/interfaces/tooth.interface";
import { StandalonePrestation } from "../../../data/interfaces/consultation-draft.interface";
import { ClinicalContextPanelComponent } from "../../components/clinical-context-panel/clinical-context-panel.component";
import { ClinicalContextResponse, TreatmentInstanceContext } from "../../../data/interfaces/clinical-context.interface";
import { applyTreatmentInstances } from "../../../../odontogram/utils/clinical-context-to-odontogram";
import { draftOrigins } from "../../../../odontogram/utils/odontogram-to-treatment-instances";
import { TreatmentEnum } from "../../../../odontogram/utils/enums/treatment.enum";
import { TreatmentClosure, TreatmentsTableComponent } from "../../components/treatments-table/treatments-table.component";
import { DentistService } from "../../../../calendar/services/dentist.service";
import { LocalStorageService } from "../../../../../shared/services/local-storage.service";
import { OdontogramDialogComponent } from "../../components/odontogram-dialog/odontogram-dialog.component";
import { PrestationInstanceItem } from "../../../data/interfaces/consultation-instance.interface";
import { ConsultationInstanceService } from "../../../services/consultation-instance.service";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCollapsibleImports } from "@/shared/components/collapsible/collapsible.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideChevronDown, lucideCircleCheck, lucideMaximize } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideChevronDown, lucideCircleCheck, lucideMaximize })],
  selector: "app-consultation-page",
  templateUrl: "./consultation-page.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    OdontogramComponent,
    ConsultationPatientHeaderComponent,
    PrestationTableComponent,
    ConsultationSummaryPanelComponent,
    ConsultationObservationsPanelComponent,
    ClinicalContextPanelComponent,
    TreatmentsTableComponent,
    CardIconTitleComponent,
    NgIcon,
    ...ZardTooltipImports,
    ZardButtonComponent,
    ...ZardCollapsibleImports,
  ],
})
export class ConsultationPageComponent implements OnInit {
  readonly observationsControl = new FormControl("");
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly patientService = inject(PatientService);
  private readonly personDataService = inject(PersonDataService);
  private readonly dialog = inject(DialogService);
  private readonly catalog = inject(CatalogTreeStore);
  private readonly prostheses = inject(ProsthesesStore);
  private readonly promotions = inject(CurrentPromotionsStore);
  private readonly dentistService = inject(DentistService);
  private readonly localStorageService = inject(LocalStorageService);
  private readonly consultationInstanceService = inject(ConsultationInstanceService);
  private readonly snackbarService = inject(SnackbarService);

  readonly consultationId = Number(this.route.snapshot.params["consultationId"]);

  // Patient data (populated from API)
  readonly patient = signal<PatientInterface | null>(null);
  readonly avatarUrl = signal<string>("img/men-avatar.webp");

  // Derived display values
  readonly patientName = computed(() => {
    const p = this.patient();
    if (!p) return "Cargando...";
    return `${p.person.firstName} ${p.person.lastName}`;
  });
  readonly lastVisit = signal("");
  readonly patientDni = computed(() => {
    const p = this.patient();
    if (!p) return "—";
    return `${p.person.dniType.dni ?? ""} ${p.person.dni}`.trim();
  });

  readonly patientAge = computed((): number | null => {
    const p = this.patient();
    if (!p?.person.birthDate) return null;
    const birth = new Date(p.person.birthDate);
    const today = new Date();
    let age = today.getFullYear() - birth.getFullYear();
    const m = today.getMonth() - birth.getMonth();
    if (m < 0 || (m === 0 && today.getDate() < birth.getDate())) age--;
    return age;
  });

  // Consultations
  readonly consultations = signal<MockConsultation[]>([]);
  readonly selectedConsultation = signal<MockConsultation | null>(null);

  // Odontogram
  readonly odontogram = signal<OdontogramInterface>({
    upperTeethLeft: [
      { number: 18 }, { number: 17 }, { number: 16 }, { number: 15 },
      { number: 14 }, { number: 13 }, { number: 12 }, { number: 11 },
    ],
    upperTeethRight: [
      { number: 21 }, { number: 22 }, { number: 23 }, { number: 24 },
      { number: 25 }, { number: 26 }, { number: 27 }, { number: 28 },
    ],
    lowerTeethLeft: [
      { number: 48 }, { number: 47 }, { number: 46 }, { number: 45 },
      { number: 44 }, { number: 43 }, { number: 42 }, { number: 41 },
    ],
    lowerTeethRight: [
      { number: 31 }, { number: 32 }, { number: 33 }, { number: 34 },
      { number: 35 }, { number: 36 }, { number: 37 }, { number: 38 },
    ],
    temporaryUpperLeft: [
      { number: 55 }, { number: 54 }, { number: 53 }, { number: 52 }, { number: 51 },
    ],
    temporaryUpperRight: [
      { number: 61 }, { number: 62 }, { number: 63 }, { number: 64 }, { number: 65 },
    ],
    temporaryLowerLeft: [
      { number: 85 }, { number: 84 }, { number: 83 }, { number: 82 }, { number: 81 },
    ],
    temporaryLowerRight: [
      { number: 71 }, { number: 72 }, { number: 73 }, { number: 74 }, { number: 75 },
    ],
  });

  readonly clinicalContext = signal<ClinicalContextResponse | null>(null);

  // New prestations of this consultation
  readonly standalone = signal<StandalonePrestation[]>([]);
  /** Specialty (name) of the logged dentist: what belongs to another specialty cannot be advanced or closed. */
  readonly mySpecialty = signal<string | null>(null);
  /** REQUIRED treatments of the patient closed in this consultation, by id. */
  readonly closures = signal<Record<number, TreatmentClosure>>({});
  /** Saved treatments that got a new prestation in this consultation. */
  readonly started = computed(() => new Set(this.standalone().flatMap((p) => (p.treatmentInstanceId ? [p.treatmentInstanceId] : []))));
  /** Steps advanced on prestations already in progress. */
  readonly advances = signal<PrestationInstanceItem[]>([]);

  /** Prestations hanging from the odontogram's new treatments, one row per face when the treatment is by face. */
  private readonly attachedRows = computed<PrestationRow[]>(() =>
    (Object.values(this.odontogram()).flat() as ToothInterface[]).flatMap((tooth) =>
        (tooth.treatments ?? [])
          .filter((t) => !t.instanceId && t.prestations?.length)
          .flatMap((t) => {
            const places = t.bridgeStart
              ? [`T${t.bridgeStart} – T${t.bridgeEnd}`]
              : t.faces?.length
                ? t.faces.map((f) => selectionLabel({ tooth: tooth.number, face: f as ToothFaceEnum }))
                : [`T${tooth.number}`];
            return places.flatMap((scopeLabel) =>
              t.prestations!.map((p) => ({ label: p.label, treatmentLabel: t.label, scopeLabel, price: p.price, steps: p.steps })),
            );
          }),
      ),
  );

  readonly prestationRows = computed<PrestationRow[]>(() => [
    ...this.attachedRows(),
    ...this.standalone().map((p, removeIndex) => ({
      label: p.label,
      treatmentLabel: p.treatmentLabel,
      discountLabel: p.discount?.label,
      scopeLabel: p.scope ? scopeLabel(p.scope) : (p.locationLabel ?? p.origin?.label ?? ""),
      price: p.price,
      steps: p.steps,
      removeIndex,
    })),
  ]);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.params["id"]);
    if (!id) return;

    this.prostheses.load(id).subscribe();
    this.promotions.load().subscribe();
    this.dentistService.getAll().subscribe((response) => {
      const me = this.localStorageService.getUserData()?.person?.id;
      this.mySpecialty.set(response.data?.find((d) => d.person.id === me)?.dentistSpecialty ?? null);
    });
    forkJoin([this.catalog.load(), this.consultationInstanceService.getClinicalContext(id)]).subscribe(
      ([, context]) => {
        const nameByLabel = new Map(this.catalog.treatments().map((t) => [t.label, t.name as TreatmentEnum]));
        this.clinicalContext.set(context.data);
        this.odontogram.update((o) => applyTreatmentInstances(o, context.data.treatmentInstances, nameByLabel));
      },
    );

    this.patientService.getById(id).subscribe((response) => {
      this.patient.set(response.data);

      const personId = response.data.person?.id;
      if (personId) {
        this.personDataService
          .getAvatar(personId)
          .subscribe((avatar: string | null) => {
            if (avatar) {
              this.avatarUrl.set(avatar);
            } else {
              const gender = response.data.person?.gender?.name?.toLowerCase();
              this.avatarUrl.set(
                gender === "femenino"
                  ? "img/women-avatar.webp"
                  : "img/men-avatar.webp",
              );
            }
          });
      }
    });
  }

  onConsultationChange(consultation: MockConsultation): void {
    this.selectedConsultation.set(consultation);
  }

  openAddPrestationDialog() {
    this.dialog
      .open(AddPrestationDialogComponent, { width: "600px", data: { drafts: draftOrigins(this.odontogram()) } })
      .afterClosed()
      .subscribe((result: StandalonePrestation | undefined) => {
        if (result) this.standalone.update((list) => [...list, result]);
      });
  }

  /** Starts a prestation on a treatment the patient already has. */
  startPrestation(treatment: TreatmentInstanceContext) {
    this.dialog
      .open(AddPrestationDialogComponent, { width: "600px", data: { drafts: draftOrigins(this.odontogram()), treatment } })
      .afterClosed()
      .subscribe((result: StandalonePrestation | undefined) => {
        if (result) this.standalone.update((list) => [...list, result]);
      });
  }

  closeTreatment({ id, closure }: { id: number; closure: TreatmentClosure | null }) {
    this.closures.update(({ [id]: _, ...rest }) => (closure ? { ...rest, [id]: closure } : rest));
  }

  removeStandalone(index: number) {
    this.standalone.update((list) => list.filter((_, i) => i !== index));
  }

  openOdontogramDialog() {
    this.dialog.open(OdontogramDialogComponent, {
      width: "95vw",
      maxWidth: "1400px",
      data: {
        odontogram: this.odontogram(),
      },
    });
  }

  finishConsultation() {
    const result = buildConsultationInstanceRequest({
      consultationId: this.consultationId,
      observation: this.observationsControl.value || undefined,
      odontogram: this.odontogram(),
      treatmentIdByName: this.catalog.treatmentIdByName(),
      standalone: this.standalone(),
      advances: this.advances(),
      closures: Object.entries(this.closures()).map(([id, treatmentCondition]) => ({ id: Number(id), treatmentCondition })),
    });
    if ("error" in result) {
      this.snackbarService.openSnackbar(result.error, 4000, "center", "bottom", SnackbarTypeEnum.Info);
      return;
    }

    this.consultationInstanceService.createConsultationInstance(result.request).subscribe({
      next: () => {
        this.snackbarService.openSnackbar(
          "Consulta finalizada con éxito.",
          4000,
          "center",
          "bottom",
          SnackbarTypeEnum.Success
        );
        const patientId = Number(this.route.snapshot.params["id"]);
        if (patientId) {
          this.router.navigate([`/patients/edit/${patientId}`]);
        } else {
          this.router.navigate(["/patients"]);
        }
      },
    });
  }
}
