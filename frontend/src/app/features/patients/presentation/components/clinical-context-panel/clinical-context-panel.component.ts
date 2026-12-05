import { ChangeDetectionStrategy, Component, computed, input, output, signal } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { ClinicalContextResponse, PrestationInstanceContext, StepContext } from "../../../data/interfaces/clinical-context.interface";
import { PrestationInstanceItem, StepItem } from "../../../data/interfaces/consultation-instance.interface";
import { StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { scopeLabel } from "../../../utils/scope-label";
import { canActOn } from "../../../utils/specialty";
import { STEP_STATUS_LABEL, isResolved, stepDotClass } from "../../../utils/step-status";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardSelectImports } from "@/shared/components/select/select.imports";

/** Statuses a step can reach from its current one (a required step cannot be omitted). */
const nextOptions = (step: StepContext): StepStatusEnum[] =>
  step.status === StepStatusEnum.IN_PROGRESS
    ? [StepStatusEnum.FINISHED]
    : [StepStatusEnum.IN_PROGRESS, StepStatusEnum.FINISHED, ...(step.required ? [] : [StepStatusEnum.OMITTED])];

/**
 * Prestations the patient has in progress, with their steps. The user advances steps or cancels the rest of a prestation;
 * the result goes out as `prestation[]` items (`id` + steps) for the consultation request.
 */
@Component({
  selector: "app-clinical-context-panel",
  templateUrl: "./clinical-context-panel.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CardIconTitleComponent,
    EmptyStateComponent,
    ...ZardSelectImports,
    ...ZardCardImports,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class ClinicalContextPanelComponent {
  readonly context = input<ClinicalContextResponse | null>(null);
  /** Specialty of the logged dentist (name): the steps of a prestation of another specialty cannot be moved. */
  readonly specialty = input<string | null>(null);
  /** Clinical-state view: nothing can be advanced or canceled. */
  readonly readonly = input(false);
  readonly advances = output<PrestationInstanceItem[]>();

  /** prestation id → step index → chosen status. */
  private readonly changes = signal<Record<number, Record<number, StepStatusEnum>>>({});
  /** Prestations whose unfinished steps are being canceled. */
  private readonly canceled = signal<ReadonlySet<number>>(new Set());

  readonly prestations = computed(() => this.context()?.prestationInstances ?? []);
  readonly isEmpty = computed(() => !this.prestations().length);

  readonly canAct = (p: PrestationInstanceContext) => canActOn(p.specialties, this.specialty());
  readonly scopeLabel = scopeLabel;
  readonly labels = STEP_STATUS_LABEL;
  readonly nextOptions = nextOptions;
  readonly isCanceled = (id: number) => this.canceled().has(id);
  readonly stepStatus = (s: StepStatusEnum | null) => (s ? STEP_STATUS_LABEL[s] : "Pendiente");
  /** Color of a step's dot: the status it will have (canceling turns the open ones red) or the one it has. */
  readonly stepDot = (id: number, status: StepStatusEnum | null) =>
    stepDotClass(this.isCanceled(id) && (status === null || status === StepStatusEnum.IN_PROGRESS) ? StepStatusEnum.CANCELED : status);
  readonly chosen = (id: number, index: number) => this.changes()[id]?.[index] ?? null;

  /** A step can move when it is open (in progress / pending) and every previous one is resolved once the changes apply. */
  canMove(id: number, steps: StepContext[], index: number): boolean {
    const open = steps[index].status === null || steps[index].status === StepStatusEnum.IN_PROGRESS;
    return open && !this.isCanceled(id) && steps.slice(0, index).every((s, i) => isResolved(this.chosen(id, i) ?? s.status));
  }

  set(id: number, steps: StepContext[], index: number, status: StepStatusEnum | null) {
    this.changes.update((all) => {
      const mine = { ...all[id] };
      if (status) mine[index] = status;
      else delete mine[index];
      // later changes stop being reachable when an earlier step is no longer resolved
      let reachable = isResolved(mine[index] ?? steps[index].status);
      steps.forEach((s, i) => {
        if (i <= index) return;
        if (!reachable) delete mine[i];
        reachable = reachable && isResolved(mine[i] ?? s.status);
      });
      return { ...all, [id]: mine };
    });
    this._emit();
  }

  toggleCancel(id: number) {
    this.canceled.update((set) => {
      const next = new Set(set);
      if (!next.delete(id)) next.add(id);
      return next;
    });
    this.changes.update(({ [id]: _, ...rest }) => rest);
    this._emit();
  }

  private _emit() {
    const items = this.prestations().flatMap((p): PrestationInstanceItem[] => {
      const open = p.steps.filter((s) => s.status === null || s.status === StepStatusEnum.IN_PROGRESS);
      const steps: StepItem[] = (this.canceled().has(p.id) ? open.map((s) => ({ s, status: StepStatusEnum.CANCELED })) : p.steps.flatMap((s, i) => {
        const status = this.changes()[p.id]?.[i];
        return status ? [{ s, status }] : [];
      })).map(({ s, status }) => (s.id !== null ? { id: s.id, status } : { stepId: s.stepId!, status }));
      return steps.length ? [{ id: p.id, steps }] : [];
    });
    this.advances.emit(items);
  }
}
