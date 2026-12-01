import { ChangeDetectionStrategy, Component, computed, inject, signal } from "@angular/core";
import { ToothFaceFactory } from "../../../../odontogram/utils/factories/tooth-face.factory";
import { ToothFaceMapper } from "../../../../odontogram/utils/tooth-face.mapper";
import { PrestationTypeWithSteps } from "../../../data/interfaces/catalog-tree.interface";
import { StandalonePrestation } from "../../../data/interfaces/consultation-draft.interface";
import { Scope } from "../../../data/interfaces/consultation-instance.interface";
import { CatalogTreeStore } from "../../../data/store/catalog-tree.store";
import { MaxillaryZoneEnum, PrestationScopeEnum, QuadrantEnum, StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { ALL_TEETH, SCOPE_LEVEL_LABEL, toApiTooth, validateTeeth } from "../../../utils/scope-rules";
import { scopeLabel } from "../../../utils/scope-label";
import { defaultStatuses, toDraftSteps } from "../../../utils/step-status";
import { PrestationStepsEditorComponent } from "../prestation-steps-editor/prestation-steps-editor.component";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

/** Adds a prestation with its own location (no treatment): location by `allowedScopes`, then its steps. */
@Component({
  selector: "app-add-prestation-dialog",
  templateUrl: "./add-prestation-dialog.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    PrestationStepsEditorComponent,
    ...ZardSelectImports,
    DialogCloseDirective,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class AddPrestationDialogComponent {
  private readonly dialogRef = inject(ZardDialogRef<AddPrestationDialogComponent, StandalonePrestation>);
  readonly prestations = inject(CatalogTreeStore).prestationTypesWithoutTreatment;

  readonly teethOptions = ALL_TEETH;
  readonly quadrants = Object.values(QuadrantEnum);
  readonly maxillaries = Object.values(MaxillaryZoneEnum);
  readonly levelLabel = SCOPE_LEVEL_LABEL;
  readonly Level = PrestationScopeEnum;
  readonly label = scopeLabel;

  /** Types that point at a prosthesis (no own location) are not available yet. */
  readonly isAvailable = (p: PrestationTypeWithSteps) => !p.requiresOriginTreatment && p.allowedScopes.length > 0;

  readonly prestation = signal<PrestationTypeWithSteps | null>(null);
  readonly level = signal<PrestationScopeEnum | null>(null);
  readonly teeth = signal<number[]>([]);
  readonly tooth = signal<number | null>(null);
  readonly face = signal<string | null>(null);
  readonly quadrant = signal<QuadrantEnum | null>(null);
  readonly maxillary = signal<MaxillaryZoneEnum | null>(null);
  readonly statuses = signal<(StepStatusEnum | null)[]>([]);

  readonly faces = computed(() => (this.tooth() ? ToothFaceFactory.createToothFaces(this.tooth()!) : []));

  /** Location as the request wants it, or null while incomplete. */
  readonly scope = computed<Scope | null>(() => {
    const [tooth, face] = [this.tooth(), this.face()];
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
    () => !!this.scope() && !this.teethError() && toDraftSteps(this.prestation()?.steps ?? [], this.statuses()).length > 0,
  );

  onPrestation(p: PrestationTypeWithSteps) {
    this.prestation.set(p);
    this.level.set(p.allowedScopes.length === 1 ? p.allowedScopes[0] : null);
    this.statuses.set(defaultStatuses(p.steps.length));
  }

  onTooth(tooth: number) {
    this.tooth.set(tooth);
    this.face.set(null);
  }

  confirm() {
    const [p, scope] = [this.prestation(), this.scope()];
    if (!p || !scope || !this.valid()) return;
    this.dialogRef.close({
      prestationTypeId: p.id,
      label: p.label,
      price: p.price,
      isUnique: p.isUnique,
      scope,
      steps: toDraftSteps(p.steps, this.statuses()),
    });
  }
}
