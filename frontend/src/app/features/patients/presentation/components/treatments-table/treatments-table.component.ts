import { ChangeDetectionStrategy, Component, computed, input, output } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { TreatmentInstanceContext } from "../../../data/interfaces/clinical-context.interface";
import { scopeLabel } from "../../../utils/scope-label";
import { canActOn } from "../../../utils/specialty";
import { DraftTreatmentRow } from "../../../utils/draft-treatments";
import { conditionColor, conditionLabel } from "../../../../odontogram/utils/treatment-condition";
import { TreatmentConditionEnum } from "../../../../odontogram/utils/enums/treatment.enum";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardDropdownImports } from "@/shared/components/dropdown/dropdown.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { NgTemplateOutlet } from "@angular/common";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { lucideEllipsis, lucideListPlus, lucideRepeat, lucideUndo2, lucideX } from "@ng-icons/lucide";

/** How a REQUIRED treatment can be closed in a consultation. */
export type TreatmentClosure = TreatmentConditionEnum.REPLACED | TreatmentConditionEnum.CANCELED;

/**
 * Treatments the patient has open, with their location and current condition. From here the dentist starts a prestation on
 * one of them, or closes a REQUIRED one (canceled, or replaced by something else loaded in the same consultation).
 */
@Component({
  viewProviders: [provideIcons({ lucideEllipsis, lucideListPlus, lucideRepeat, lucideUndo2, lucideX })],
  selector: "app-treatments-table",
  templateUrl: "./treatments-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CardIconTitleComponent,
    EmptyStateComponent,
    ...ZardCardImports,
    ...ZardDropdownImports,
    ZardButtonComponent,
    NgIcon,
    CdkTableModule,
    NgTemplateOutlet,
    ...APP_TABLE_STYLE,
  ],
})
export class TreatmentsTableComponent {
  readonly treatments = input<TreatmentInstanceContext[]>([]);
  /** Specialty of the logged dentist (name), to hide what they cannot act on. */
  readonly specialty = input<string | null>(null);
  /** Closures chosen so far, by treatment id. */
  readonly closures = input<Record<number, TreatmentClosure>>({});
  /** Ids of the treatments that already have a new prestation in this consultation. */
  readonly started = input<ReadonlySet<number>>(new Set());

  /** Treatments added in this consultation (not saved yet). */
  readonly drafts = input<DraftTreatmentRow[]>([]);

  /** Clinical-state view: no actions column. */
  readonly readonly = input(false);
  readonly startPrestation = output<TreatmentInstanceContext>();
  readonly close = output<{ id: number; closure: TreatmentClosure | null }>();

  readonly savedColumns = computed(() => (this.readonly() ? ["label", "scope", "condition"] : ["label", "scope", "condition", "actions"]));
  readonly draftColumns = ["label", "scope", "condition"];
  /** A new treatment with a prestation takes its condition from it; otherwise it keeps the one chosen. */
  readonly draftRows = computed(() =>
    this.drafts().map(({ treatment: t, scopeLabel }) => ({
      label: t.label,
      scopeText: scopeLabel,
      treatmentCondition: t.prestations?.length ? TreatmentConditionEnum.IN_PROGRESS : t.treatmentType,
    })),
  );
  readonly showDrafts = computed(() => !this.readonly() && this.drafts().length > 0);
  readonly scopeLabel = scopeLabel;
  readonly conditionLabel = conditionLabel;
  readonly conditionColor = conditionColor;
  readonly Closure = TreatmentConditionEnum;

  readonly canAct = (t: TreatmentInstanceContext) => canActOn(t.specialties, this.specialty());
  readonly isRequired = (t: TreatmentInstanceContext) => t.treatmentCondition === TreatmentConditionEnum.REQUIRED;
  readonly hasActions = computed(() => this.treatments().some((t) => this.canAct(t)));
}
