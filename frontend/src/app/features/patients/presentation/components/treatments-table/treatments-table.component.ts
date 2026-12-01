import { ChangeDetectionStrategy, Component, input } from "@angular/core";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { EmptyStateComponent } from "../../../../../shared/components/empty-state/empty-state.component";
import { TreatmentInstanceContext } from "../../../data/interfaces/clinical-context.interface";
import { scopeLabel } from "../../../utils/scope-label";
import { conditionColor, conditionLabel } from "../../../../odontogram/utils/treatment-condition";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { CdkTableModule } from "@angular/cdk/table";
import { APP_TABLE_STYLE } from "@/shared/components/app-table/app-table-style";

/** Treatments the patient has open, with their location and current condition. */
@Component({
  selector: "app-treatments-table",
  templateUrl: "./treatments-table.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CardIconTitleComponent,
    EmptyStateComponent,
    ...ZardCardImports,
    CdkTableModule,
    ...APP_TABLE_STYLE,
  ],
})
export class TreatmentsTableComponent {
  readonly treatments = input<TreatmentInstanceContext[]>([]);
  readonly displayedColumns = ["label", "scope", "condition"];
  readonly scopeLabel = scopeLabel;
  readonly conditionLabel = conditionLabel;
  readonly conditionColor = conditionColor;
}
