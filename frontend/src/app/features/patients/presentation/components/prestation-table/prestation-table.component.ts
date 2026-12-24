import { ChangeDetectionStrategy, Component, input, output } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { DiscountedPriceComponent } from "../discounted-price/discounted-price.component";
import { DraftStep } from "../../../data/interfaces/consultation-draft.interface";
import { DraftDiscount } from "../../../data/interfaces/discount.interface";
import { StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { STEP_STATUS_LABEL, stepDotClass } from "../../../utils/step-status";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideCircleX, lucidePlus } from "@ng-icons/lucide";

/** A new prestation of this consultation, as shown in the table. */
export interface PrestationRow {
  label: string;
  /** Treatment it hangs from, if any. */
  treatmentLabel?: string;
  scopeLabel: string;
  /** Discount chosen for it. */
  discount?: DraftDiscount;
  price: number;
  steps: DraftStep[];
  /** Index in the standalone list when the row can be removed from here; attached ones are removed from the odontogram. */
  removeIndex?: number;
}

/** Single prestations card: this consultation's new prestations, followed by the projected in-progress section. */
@Component({
  viewProviders: [provideIcons({ lucideCircleX, lucidePlus })],
  selector: "app-prestation-table",
  templateUrl: "./prestation-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DiscountedPriceComponent,
    CardIconTitleComponent,
    EmptyStateComponent,
    ...ZardCardImports,
    NgIcon,
    ...ZardTooltipImports,
    ZardBadgeComponent,
    ZardButtonComponent,
  ],
})
export class PrestationTableComponent {
  rows = input<PrestationRow[]>([]);
  /** Clinical-state view: only what is in progress (the projected section), nothing to add. */
  readonly = input(false);
  addTreatment = output<void>();
  remove = output<number>();

  readonly stepDot = stepDotClass;
  /** Treatment and location of a row, e.g. "Caries · T21-V". */
  readonly details = (row: PrestationRow) => [row.treatmentLabel, row.scopeLabel].filter(Boolean).join(" · ");
  readonly statusLabel = (status: StepStatusEnum) => STEP_STATUS_LABEL[status];
}
