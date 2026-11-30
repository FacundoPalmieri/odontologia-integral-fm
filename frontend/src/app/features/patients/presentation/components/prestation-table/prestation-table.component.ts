import { ChangeDetectionStrategy, Component, input, output } from "@angular/core";
import { MatButtonModule } from "@angular/material/button";
import { MatCardModule } from "@angular/material/card";
import { MatChipsModule } from "@angular/material/chips";
import { MatTableModule } from "@angular/material/table";
import { MatTooltipModule } from "@angular/material/tooltip";
import { IconsModule } from "../../../../../core/modules/tabler-icons.module";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { CurrencyFormatDirective } from "../../../../../shared/directives/currency-format/currency-format.directive";
import { DraftStep } from "../../../data/interfaces/consultation-draft.interface";
import { StepStatusEnum } from "../../../utils/enums/consultation-instance.enum";
import { STEP_STATUS_LABEL } from "../../../utils/step-status";

/** A new prestation of this consultation, as shown in the table. */
export interface PrestationRow {
  label: string;
  /** Treatment it hangs from, if any. */
  treatmentLabel?: string;
  scopeLabel: string;
  price: number;
  steps: DraftStep[];
  /** Index in the standalone list when the row can be removed from here; attached ones are removed from the odontogram. */
  removeIndex?: number;
}

@Component({
  selector: "app-prestation-table",
  templateUrl: "./prestation-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatTableModule,
    MatButtonModule,
    MatCardModule,
    MatChipsModule,
    MatTooltipModule,
    IconsModule,
    CardIconTitleComponent,
    EmptyStateComponent,
    CurrencyFormatDirective,
  ],
})
export class PrestationTableComponent {
  rows = input<PrestationRow[]>([]);
  addTreatment = output<void>();
  remove = output<number>();

  displayedColumns = ["name", "treatment", "scope", "price", "actions"];
  readonly statusLabel = (status: StepStatusEnum) => STEP_STATUS_LABEL[status];
}
