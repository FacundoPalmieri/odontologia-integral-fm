import { Component, inject } from "@angular/core";
import { OdontogramComponent } from "../../../../odontogram/presentation/pages/odontogram/odontogram.component";
import { OdontogramInterface } from "../../../../odontogram/data/interfaces/odontogram.interface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideX } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideX })],
  selector: "app-odontogram-dialog",
  imports: [
    OdontogramComponent,
    DialogCloseDirective,
    NgIcon,
    ZardButtonComponent,
  ],
  template: `
    <div class="p-6 relative max-w-[100vw] overflow-hidden">
      <div class="flex justify-between items-center mb-4">
        <h2 class="text-xl font-bold">Odontograma</h2>
        <button z-button zType="ghost" zSize="icon" [appDialogClose]="true" aria-label="Cerrar">
          <ng-icon name="lucideX" class="mb-1" />
        </button>
      </div>
      <div class="overflow-x-auto w-full">
        <app-odontogram
          [odontogram]="data.odontogram"
          [showDateSelector]="false"
          [readOnly]="!!data.readOnly"
        />
      </div>
    </div>
  `,
})
export class OdontogramDialogComponent {
  readonly data = inject<{ odontogram: OdontogramInterface; readOnly?: boolean }>(DIALOG_DATA);
}
