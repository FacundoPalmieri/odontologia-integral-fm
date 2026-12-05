import { ChangeDetectionStrategy, Component, computed, inject, signal } from "@angular/core";
import { OdontogramComponent } from "../../../../odontogram/presentation/pages/odontogram/odontogram.component";
import { SelectionItem } from "../../../../odontogram/utils/odontogram-selection";
import { emptyOdontogram } from "../../../utils/empty-odontogram";
import { ToothFaceMapper } from "../../../../odontogram/utils/tooth-face.mapper";
import { PrestationTypeWithSteps } from "../../../data/interfaces/catalog-tree.interface";
import { OriginRef, StandalonePrestation } from "../../../data/interfaces/consultation-draft.interface";
import { TreatmentInstanceContext } from "../../../data/interfaces/clinical-context.interface";
import { Scope } from "../../../data/interfaces/consultation-instance.interface";
import { CatalogTreeStore } from "../../../data/store/catalog-tree.store";
import { MaxillaryZoneEnum, PrestationScopeEnum, QuadrantEnum, StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { SCOPE_LEVEL_LABEL, toApiTooth, validateTeeth } from "../../../utils/scope-rules";
import { scopeLabel } from "../../../utils/scope-label";
import { defaultStatuses, toDraftSteps } from "../../../utils/step-status";
import { DiscountSelectComponent } from "../discount-select/discount-select.component";
import { DraftDiscount } from "../../../data/interfaces/discount.interface";
import { OriginSelectComponent } from "../origin-select/origin-select.component";
import { PrestationStepsEditorComponent } from "../prestation-steps-editor/prestation-steps-editor.component";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

/** Adds a prestation with no treatment: located by `allowedScopes`, or acting on a prosthesis when the type has no own location; then its steps. */
@Component({
  selector: "app-add-prestation-dialog",
  templateUrl: "./add-prestation-dialog.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    OdontogramComponent,
    DiscountSelectComponent,
    OriginSelectComponent,
    PrestationStepsEditorComponent,
    ...ZardSelectImports,
    DialogCloseDirective,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class AddPrestationDialogComponent {
  private readonly dialogRef = inject(ZardDialogRef<AddPrestationDialogComponent, StandalonePrestation>);
  private readonly data = inject<{ drafts?: OriginRef[]; treatment?: TreatmentInstanceContext } | null>(DIALOG_DATA, { optional: true });
  private readonly catalog = inject(CatalogTreeStore);
  /** Saved treatment this prestation hangs from (otherwise it is located by itself or by its origin). */
  readonly treatment = this.data?.treatment ?? null;
  readonly prestations = computed(() => (this.treatment ? this.catalog.prestationTypesOfTreatment(this.treatment.label) : this.catalog.prestationTypesWithoutTreatment()));
  /** New treatments of the consultation that can be the prosthesis of origin. */
  readonly drafts: OriginRef[] = this.data?.drafts ?? [];

  /** Teeth are picked on an empty odontogram. */
  readonly odontogram = emptyOdontogram();
  readonly quadrants = Object.values(QuadrantEnum);
  readonly maxillaries = Object.values(MaxillaryZoneEnum);
  readonly levelLabel = SCOPE_LEVEL_LABEL;
  readonly Level = PrestationScopeEnum;
  readonly label = scopeLabel;

  /** A type without own location (Rebasado, Refuerzo metálico) acts on a prosthesis instead. */
  readonly needsOrigin = computed(() => (this.treatment ? !!this.prestation()?.requiresOriginTreatment : this.prestation()?.allowedScopes.length === 0));
  /** Whether the user has to give a location: not when it hangs from a treatment or acts only on a prosthesis. */
  readonly needsScope = computed(() => !this.treatment && this.prestation()?.allowedScopes.length !== 0);
  readonly origin = signal<OriginRef | null>(null);
  readonly discount = signal<DraftDiscount | null>(null);

  readonly prestation = signal<PrestationTypeWithSteps | null>(null);
  readonly level = signal<PrestationScopeEnum | null>(null);
  /** Teeth (or the one face) picked in the odontogram. */
  readonly selection = signal<SelectionItem[]>([]);
  readonly teeth = computed(() => this.selection().map((s) => s.tooth));
  readonly quadrant = signal<QuadrantEnum | null>(null);
  readonly maxillary = signal<MaxillaryZoneEnum | null>(null);
  readonly statuses = signal<(StepStatusEnum | null)[]>([]);

  /** Location as the request wants it, or null while incomplete. */
  readonly scope = computed<Scope | null>(() => {
    const { tooth, face } = this.selection()[0] ?? {};
    switch (this.level()) {
      case PrestationScopeEnum.FULL_MOUTH: return { fullMouth: true };
      case PrestationScopeEnum.MAXILLARY: return this.maxillary() ? { maxillary: this.maxillary()! } : null;
      case PrestationScopeEnum.QUADRANT: return this.quadrant() ? { quadrant: this.quadrant()! } : null;
      case PrestationScopeEnum.TOOTH_FACE:
        return tooth && face ? { tooth: [toApiTooth(tooth)], toothFace: ToothFaceMapper.toApiFace(tooth, face as never) } : null;
      case PrestationScopeEnum.TOOTH: return this.teeth().length ? { tooth: this.teeth().map(toApiTooth) } : null;
      default: return null;
    }
  });

  /** Backend rules on teeth, shown before sending. */
  readonly teethError = computed(() => {
    const p = this.prestation();
    return p && this.level() === PrestationScopeEnum.TOOTH && this.teeth().length
      ? validateTeeth(this.teeth(), p.maxTooth, p.name === "SPLINTING")
      : null;
  });

  readonly valid = computed(
    () =>
      !!this.prestation() &&
      (!this.needsOrigin() || !!this.origin()) &&
      (!this.needsScope() || (!!this.scope() && !this.teethError())) &&
      toDraftSteps(this.prestation()!.steps, this.statuses()).length > 0,
  );

  /** Set when the user presses Confirm with required data missing: the empty fields turn red. */
  readonly submitted = signal(false);
  readonly noPrestation = computed(() => this.submitted() && !this.prestation());
  readonly noLevel = computed(() => this.submitted() && this.needsScope() && !this.level());
  readonly noOrigin = computed(() => this.submitted() && this.needsOrigin() && !this.origin());
  readonly noSteps = computed(() => this.submitted() && !!this.prestation() && !toDraftSteps(this.prestation()!.steps, this.statuses()).length);
  readonly noSelection = computed(() => this.submitted() && !this.selection().length);
  readonly noQuadrant = computed(() => this.submitted() && !this.quadrant());
  readonly noMaxillary = computed(() => this.submitted() && !this.maxillary());

  onPrestation(p: PrestationTypeWithSteps) {
    this.prestation.set(p);
    this.level.set(p.allowedScopes.length === 1 ? p.allowedScopes[0] : null);
    this.origin.set(null);
    this.selection.set([]);
    this.discount.set(null);
    this.statuses.set(defaultStatuses(p.steps.length));
  }

  onLevel(level: PrestationScopeEnum) {
    this.level.set(level);
    this.selection.set([]);
  }

  confirm() {
    const [p, scope] = [this.prestation(), this.scope()];
    if (!p || !this.valid()) {
      this.submitted.set(true);
      return;
    }
    this.dialogRef.close({
      prestationTypeId: p.id,
      label: p.label,
      price: p.price,
      isUnique: p.isUnique,
      ...(this.needsOrigin() && { origin: this.origin()! }),
      ...(this.discount() && { discount: this.discount()! }),
      ...(this.needsScope() && { scope: scope! }),
      ...(this.treatment && { treatmentInstanceId: this.treatment.id, treatmentLabel: this.treatment.label, locationLabel: scopeLabel(this.treatment.scope) }),
      steps: toDraftSteps(p.steps, this.statuses()),
    });
  }
}
