import { ChangeDetectionStrategy, Component, input, output } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { CurrencyFormatDirective } from "../../../../../shared/directives/currency-format/currency-format.directive";
import { DraftStep } from "../../../data/interfaces/consultation-draft.interface";
import { StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { STEP_STATUS_LABEL } from "../../../utils/step-status";
import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideCircleX, lucidePlus } from "@ng-icons/lucide";

/** A new prestation of this consultation, as shown in the table. */
export interface PrestationRow {
  label: string;
  /** Treatment it hangs from, if any. */
  treatmentLabel?: string;
  scopeLabel: string;
  /** Discount chosen for it, e.g. "-15%". */
  discountLabel?: string;
  price: number;
  steps: DraftStep[];
  /** Index in the standalone list when the row can be removed from here; attached ones are removed from the odontogram. */
  removeIndex?: number;
}

@Component({
  viewProviders: [provideIcons({ lucideCircleX, lucidePlus })],
  selector: "app-prestation-table",
  templateUrl: "./prestation-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CardIconTitleComponent,
    EmptyStateComponent,
    CurrencyFormatDirective,
    ...ZardCardImports,
    NgIcon,
    ...ZardTooltipImports,
    ZardBadgeComponent,
    CdkTableModule,
    ...APP_TABLE_STYLE,
    ZardButtonComponent,
  ],
})
export class PrestationTableComponent {
  rows = input<PrestationRow[]>([]);
  addTreatment = output<void>();
  remove = output<number>();

  displayedColumns = ["name", "treatment", "scope", "price", "actions"];
  readonly statusLabel = (status: StepStatusEnum) => STEP_STATUS_LABEL[status];
}
