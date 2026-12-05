import { ChangeDetectionStrategy, Component, computed, inject, input, model } from "@angular/core";
import { OriginRef } from "../../../data/interfaces/consultation-draft.interface";
import { ProsthesesStore } from "../../../data/store/prostheses.store";
import { scopeLabel } from "../../../utils/scope-label";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

/**
 * Picker of the prosthesis a repair acts on: the ones the patient already has (saved) or the ones added in this
 * consultation (`drafts`). The chosen one is sent as `originTreatmentInstanceRef` (`id` or `tempId`).
 */
@Component({
  selector: "app-origin-select",
  templateUrl: "./origin-select.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [...ZardSelectImports, ...ZardFieldImports],
})
export class OriginSelectComponent {
  private readonly prostheses = inject(ProsthesesStore);

  /** New treatments of this consultation that can be the origin. */
  readonly drafts = input<OriginRef[]>([]);
  /** Only offer the new treatments of this catalog treatment (a repair acts on a prosthesis of its own kind). */
  readonly treatmentName = input<string>();
  readonly value = model<OriginRef | null>(null);
  /** Marks the select in red (a required origin is missing). */
  readonly invalid = input(false);

  readonly options = computed<OriginRef[]>(() => [
    ...this.prostheses.list().map((p) => ({
      instanceId: p.originTreatmentInstanceId,
      label: `Prótesis guardada · ${p.scopes.map((s) => scopeLabel(s)).join(" + ")}`,
    })),
    ...this.drafts().filter((d) => !this.treatmentName() || d.treatmentName === this.treatmentName()).map((d) => ({ ...d, label: `Nueva en esta consulta · ${d.label}` })),
  ]);

  readonly compare = (a: OriginRef, b: OriginRef) => !!a && !!b && a.instanceId === b.instanceId && a.draftId === b.draftId;
}
