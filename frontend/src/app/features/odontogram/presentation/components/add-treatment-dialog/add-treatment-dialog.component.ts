import { NgIcon } from "@ng-icons/core";
import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from "@angular/core";
import { FormControl, FormGroup, ReactiveFormsModule } from "@angular/forms";
import { IconsModule } from "../../../../../core/modules/tabler-icons.module";
import { TreatmentInterfaceOld } from "../../../data/interfaces/treatment.interface";
import { TreatmentEnum, TreatmentConditionEnum } from "../../../utils/enums/treatment.enum";
import { SnackbarTypeEnum } from "../../../../../shared/utils/enums/snackbar-type.enum";
import { SnackbarService } from "../../../../../shared/services/snackbar.service";
import { SelectionItem, selectionLabel } from "../../../utils/odontogram-selection";
import { CatalogTreeStore } from "../../../../patients/data/store/catalog-tree.store";
import { PrestationTypeWithSteps } from "../../../../patients/data/interfaces/catalog-tree.interface";
import { DraftPrestation, OriginRef } from "../../../../patients/data/interfaces/consultation-draft.interface";
import { OriginSelectComponent } from "../../../../patients/presentation/components/origin-select/origin-select.component";
import { DiscountSelectComponent } from "../../../../patients/presentation/components/discount-select/discount-select.component";
import { DraftDiscount } from "../../../../patients/data/interfaces/discount.interface";
import { validateTeeth } from "../../../../patients/utils/scope-rules";
import { originsOf } from "../../../utils/odontogram-to-treatment-instances";
import { StepStatusEnum } from "../../../../patients/utils/enums/consultation-instance.enum";
import { defaultStatuses, isResolved, toDraftSteps } from "../../../../patients/utils/step-status";
import { PrestationStepsEditorComponent } from "../../../../patients/presentation/components/prestation-steps-editor/prestation-steps-editor.component";
import { conditionColor, conditionLabel } from "../../../utils/treatment-condition";
import { TreatmentDto } from "../../../data/dtos/treatment.dto";
import { DIALOG_DATA, DialogService } from "@/shared/services/dialog.service";
import { ConfirmDialogComponent } from "@/shared/components/confirm-dialog/confirm-dialog.component";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";

interface AddTreatmentDialogData {
  selection: SelectionItem[];
  /** Treatments already loaded in each selected tooth. */
  treatments: Record<number, TreatmentInterfaceOld[]>;
  /** New treatments of the whole odontogram (possible prostheses of origin). */
  origins: OriginRef[];
}

/** A new treatment without prestation can only be saved as one of these. */
const NEW_CONDITIONS = [TreatmentConditionEnum.REQUIRED, TreatmentConditionEnum.PREEXISTING];
const FACE_TREATMENTS: string[] = [TreatmentEnum.CARIES, TreatmentEnum.OBTURACION_COMPOSITE];
const uid = () => crypto.randomUUID();

@Component({
  selector: "app-add-treatment-dialog",
  templateUrl: "./add-treatment-dialog.component.html",
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    IconsModule,
    NgIcon,
    PrestationStepsEditorComponent,
    OriginSelectComponent,
    DiscountSelectComponent,
    DialogCloseDirective,
    ...ZardSelectImports,
    ...ZardTooltipImports,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class AddTreatmentDialogComponent implements OnInit {
  dialogRef = inject(ZardDialogRef<AddTreatmentDialogComponent>);
  snackbarService = inject(SnackbarService);
  private readonly dialog = inject(DialogService);
  private readonly catalog = inject(CatalogTreeStore);
  treatmentForm: FormGroup = new FormGroup({});
  data: AddTreatmentDialogData = inject(DIALOG_DATA);

  treatmentsCatalog = this.catalog.treatments;
  selectedTreatment = signal<TreatmentDto | null>(null);
  availableConditions = signal<TreatmentConditionEnum[]>([]);
  /** Prestations of the chosen treatment (from the catalog tree) and the steps picked for each. */
  readonly treatmentPrestations = computed(
    () => this.catalog.tree()?.treatments.find((t) => t.treatment.name === this.selectedTreatment()?.name)?.prestationTypes ?? [],
  );
  selectedPrestations = signal<PrestationTypeWithSteps[]>([]);
  statuses = signal<Record<number, (StepStatusEnum | null)[]>>({});
  /** A type without own location acts only on a prosthesis, so it is not offered under a treatment. */
  readonly isAvailable = (p: PrestationTypeWithSteps) => p.requiresOriginTreatment || p.allowedScopes.length > 0;
  /** Prosthesis of origin chosen for each prestation that needs one (by prestation type id). */
  readonly origins = signal<Record<number, OriginRef | null>>({});
  readonly setOrigin = (id: number, origin: OriginRef | null) => this.origins.update((all) => ({ ...all, [id]: origin }));
  /** Discount chosen for each selected prestation (by prestation type id). */
  readonly discounts = signal<Record<number, DraftDiscount | null>>({});
  readonly setDiscount = (id: number, discount: DraftDiscount | null) => this.discounts.update((all) => ({ ...all, [id]: discount }));
  selectedConditionId = signal<TreatmentConditionEnum | null>(null);
  conditionLabel = conditionLabel;
  conditionColor = conditionColor;

  TreatmentEnum = TreatmentEnum;

  readonly selection = this.data.selection;
  readonly title = this.selection.map(selectionLabel).join(", ");
  private readonly _teeth = this.selection.filter((s) => !s.face).map((s) => s.tooth);
  private readonly _faces = this.selection.filter((s) => s.face);
  /** Treatments of the selected teeth, including the ones added in this dialog. */
  working = signal<Record<number, TreatmentInterfaceOld[]>>(
    Object.fromEntries(Object.entries(this.data.treatments).map(([k, v]) => [k, [...v]])),
  );
  rows = computed(() =>
    Object.entries(this.working()).flatMap(([tooth, list]) =>
      list.map((treatment, index) => ({ tooth: Number(tooth), index, treatment })),
    ),
  );
  displayedColumns: string[] = ["tooth", "treatment", "observations", "treatmentType", "actions"];
  /** New treatments already in the odontogram or added in this dialog: the possible prostheses of origin. */
  readonly draftOrigins = computed(() => {
    const own = originsOf(Object.entries(this.working()).map(([tooth, treatments]) => ({ number: Number(tooth), treatments })));
    return [...own, ...this.data.origins.filter((o) => !own.some((x) => x.draftId === o.draftId))];
  });

  constructor() {
    this._loadForm();
  }

  /** A treatment is available only when the selection has a target for it. */
  canApply(name: string): boolean {
    if (name === TreatmentEnum.PUENTE) return this._teeth.length === 2;
    return FACE_TREATMENTS.includes(name) ? this._faces.length > 0 : this._teeth.length > 0;
  }

  ngOnInit() {
    this.treatmentForm
      .get("treatment")
      ?.valueChanges.subscribe((treatmentName) => {
        const found = this.treatmentsCatalog().find((t) => t.name === treatmentName) ?? null;
        this.selectedTreatment.set(found);
        // The catalog `conditions` are not used: a new treatment is created as REQUIRED or PREEXISTING (or derived from its prestations).
        this.availableConditions.set(found ? NEW_CONDITIONS : []);
        this.selectedPrestations.set([]);

        const typeCtrl = this.treatmentForm.get("treatmentType");
        typeCtrl?.setValue(null);
        if (found && this.availableConditions().length > 0) {
          typeCtrl?.enable();
        } else {
          typeCtrl?.disable();
        }
      });

    this.treatmentForm
      .get("treatmentType")
      ?.valueChanges.subscribe((typeValue) => {
        this.selectedConditionId.set(typeValue);
      });
  }

  private isUpperTooth(toothNumber: number): boolean {
    // Dientes superiores: 11-18, 21-28, 51-55, 61-65
    return (
      (toothNumber >= 11 && toothNumber <= 18) ||
      (toothNumber >= 21 && toothNumber <= 28) ||
      (toothNumber >= 51 && toothNumber <= 55) ||
      (toothNumber >= 61 && toothNumber <= 65)
    );
  }

  private validateBridgeTeeth(startTooth: number, endTooth: number): boolean {
    const startIsUpper = this.isUpperTooth(startTooth);
    const endIsUpper = this.isUpperTooth(endTooth);

    if (endTooth < 11 || endTooth > 85) {
      this.snackbarService.openSnackbar(
        "El número de diente debe estar entre 11 y 85",
        6000,
        "center",
        "top",
        SnackbarTypeEnum.Info,
      );
      return false;
    }

    if (startIsUpper !== endIsUpper) {
      this.snackbarService.openSnackbar(
        "Los puentes solo pueden conectarse entre dientes de la misma línea (superior o inferior)",
        6000,
        "center",
        "top",
        SnackbarTypeEnum.Info,
      );
      return false;
    }

    if (endTooth <= 0) {
      this.snackbarService.openSnackbar(
        "Debe seleccionar un diente válido",
        6000,
        "center",
        "top",
        SnackbarTypeEnum.Info,
      );
      return false;
    }

    if (startTooth === endTooth) {
      this.snackbarService.openSnackbar(
        "El puente debe conectarse a un diente diferente",
        6000,
        "center",
        "top",
        SnackbarTypeEnum.Info,
      );
      return false;
    }

    return true;
  }

  addTreatment() {
    const formValue = this.treatmentForm.value;
    const prestations = this._draftPrestations();
    if (!formValue.treatment || (!prestations.length && !formValue.treatmentType)) {
      this._info("Seleccioná un tratamiento y una condición, o al menos una prestación.");
      return;
    }
    if (this.selectedPrestations().length && prestations.some((p) => !p.steps.length)) {
      this._info("Cada prestación necesita al menos un paso.");
      return;
    }
    const withoutOrigin = this.selectedPrestations().find((p) => p.requiresOriginTreatment && !this.origins()[p.id]);
    if (withoutOrigin) {
      this._info(`Elegí la prótesis de origen de «${withoutOrigin.label}».`);
      return;
    }

    const base: TreatmentInterfaceOld = {
      name: formValue.treatment,
      label: this.selectedTreatment()?.label ?? "Tratamiento",
      // With prestations the backend derives the condition; this value only colors the odontogram.
      treatmentType: prestations.length
        ? this._allFinished() ? TreatmentConditionEnum.FINISHED : TreatmentConditionEnum.IN_PROGRESS
        : formValue.treatmentType,
      ...(prestations.length && { prestations }),
    };
    const additions: [number, TreatmentInterfaceOld][] = [];
    const misfit = this.selectedPrestations().find((p) => this.limit(p));
    if (misfit) return this._info(`«${misfit.label}»: ${this.limit(misfit)}.`);

    if (base.name === TreatmentEnum.PUENTE) {
      const [start, end] = this._teeth;
      if (!this.validateBridgeTeeth(start, end)) return;
      additions.push([start, { ...base, draftId: uid(), bridgeStart: start, bridgeEnd: end }]);
    } else if (FACE_TREATMENTS.includes(base.name)) {
      [...new Set(this._faces.map((f) => f.tooth))].forEach((tooth) =>
        additions.push([tooth, { ...base, draftId: uid(), faces: this._faces.filter((f) => f.tooth === tooth).map((f) => f.face!) }]),
      );
    } else {
      // One treatment over all the selected teeth (one scope with the list), shared by each of them in the odontogram.
      const grouped = { ...base, draftId: uid(), teeth: this._teeth };
      this._teeth.forEach((tooth) => additions.push([tooth, grouped]));
    }

    this.working.update((w) => {
      const next = { ...w };
      additions.forEach(([tooth, t]) => (next[tooth] = [...(next[tooth] ?? []), t]));
      return next;
    });

    this.treatmentForm.reset({ treatment: null, treatmentType: null });
    this.selectedTreatment.set(null);
    this.availableConditions.set([]);
    this.selectedPrestations.set([]);
    this.origins.set({});
    this.discounts.set({});
  }

  /**
   * Why a prestation does not fit the selected teeth, or null: the same rules as in "Añadir prestación" (`validateTeeth`:
   * max teeth, same maxillary, not a whole quadrant/maxillary, contiguous for splinting). Only for treatments placed by tooth.
   */
  readonly limit = (p: PrestationTypeWithSteps): string | null => {
    const name = this.selectedTreatment()?.name;
    if (name === TreatmentEnum.PUENTE || FACE_TREATMENTS.includes(name ?? "")) return null;
    return validateTeeth(this._teeth, p.maxTooth, p.name === "SPLINTING")?.replace(/\.$/, "") ?? null;
  };

  onPrestations(list: PrestationTypeWithSteps[]) {
    this.selectedPrestations.set(list);
    this.statuses.update((all) => Object.fromEntries(list.map((p) => [p.id, all[p.id] ?? defaultStatuses(p.steps.length)])));
  }

  setStatuses(id: number, value: (StepStatusEnum | null)[]) {
    this.statuses.update((all) => ({ ...all, [id]: value }));
  }

  private _draftPrestations(): DraftPrestation[] {
    return this.selectedPrestations().map((p) => ({
      prestationTypeId: p.id,
      label: p.label,
      price: p.price,
      isUnique: p.isUnique,
      steps: toDraftSteps(p.steps, this.statuses()[p.id] ?? []),
      ...(p.requiresOriginTreatment && { origin: this.origins()[p.id]! }),
      ...(this.discounts()[p.id] && { discount: this.discounts()[p.id]! }),
    }));
  }

  /** Every prestation has all its steps resolved. */
  private _allFinished(): boolean {
    return this.selectedPrestations().every((p) => (this.statuses()[p.id] ?? []).length === p.steps.length && (this.statuses()[p.id] ?? []).every(isResolved));
  }

  /** Closes with the treatments; warns first when a treatment (with condition or prestations) was filled in but never added. */
  confirm() {
    const pending = !!this.selectedTreatment() && (!!this.selectedConditionId() || !!this.selectedPrestations().length);
    if (!pending) return this.dialogRef.close(this.working());
    this.dialog
      .open(ConfirmDialogComponent, {
        width: "420px",
        data: {
          message: "Hay un tratamiento sin agregar. Si confirmás ahora, se va a descartar.",
          confirmText: "Confirmar sin agregarlo",
          cancelText: "Volver",
        },
      })
      .afterClosed()
      .subscribe((discard: boolean) => discard && this.dialogRef.close(this.working()));
  }

  removeTreatment(tooth: number, index: number) {
    this.working.update((w) => ({ ...w, [tooth]: w[tooth].filter((_, i) => i !== index) }));
  }

  private _info(message: string) {
    this.snackbarService.openSnackbar(message, 4000, "center", "top", SnackbarTypeEnum.Info);
  }

  private _loadForm() {
    this.treatmentForm = new FormGroup({
      treatment: new FormControl<string | null>(null),
      treatmentType: new FormControl<TreatmentConditionEnum | null>({ value: null, disabled: true }),
    });
  }
}
