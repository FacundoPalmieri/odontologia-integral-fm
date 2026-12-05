import { ChangeDetectionStrategy, Component, computed, input, model } from "@angular/core";
import { CatalogPrestationStep } from "../../../data/interfaces/catalog-tree.interface";
import { StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { STEP_STATUS_LABEL, isResolved, sortSteps, stepDotClass } from "../../../utils/step-status";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

/**
 * Status picker for the steps of a new prestation (catalog order).
 * A step can only be set when every previous one is resolved (finished or omitted); a required step cannot be omitted.
 * `statuses` is aligned with `sortSteps(steps)`; `null` = untouched.
 */
@Component({
  selector: "app-prestation-steps-editor",
  templateUrl: "./prestation-steps-editor.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ...ZardSelectImports,
    ...ZardFieldImports,
  ],
})
export class PrestationStepsEditorComponent {
  readonly steps = input.required<CatalogPrestationStep[]>();
  readonly statuses = model.required<(StepStatusEnum | null)[]>();

  readonly ordered = computed(() => sortSteps(this.steps()));
  readonly labels = STEP_STATUS_LABEL;
  readonly dot = stepDotClass;

  enabled(index: number): boolean {
    return this.statuses().slice(0, index).every(isResolved);
  }

  options(step: CatalogPrestationStep): StepStatusEnum[] {
    return [StepStatusEnum.IN_PROGRESS, StepStatusEnum.FINISHED, ...(step.required ? [] : [StepStatusEnum.OMITTED])];
  }

  /** Sets one step and clears the later ones that stop being reachable. */
  set(index: number, value: StepStatusEnum | null) {
    let reachable = true;
    this.statuses.set(
      this.statuses().map((s, i) => {
        const next = i === index ? value : i > index && !reachable ? null : s;
        reachable = reachable && isResolved(next);
        return next;
      }),
    );
  }
}
