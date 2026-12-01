import { Component, ChangeDetectionStrategy, input } from "@angular/core";
import { ReactiveFormsModule, FormControl } from "@angular/forms";
import { CardIconTitleComponent } from "../../../../../shared/components/card-icon-title/card-icon-title.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { ZardTextareaComponent } from "@/shared/components/textarea/textarea.component";

@Component({
  selector: "app-consultation-observations-panel",
  templateUrl: "./consultation-observations-panel.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    CardIconTitleComponent,
    ZardTextareaComponent,
    ...ZardCardImports,
    ...ZardFieldImports,
  ],
})
export class ConsultationObservationsPanelComponent {
  control = input.required<FormControl<string | null>>();
}
