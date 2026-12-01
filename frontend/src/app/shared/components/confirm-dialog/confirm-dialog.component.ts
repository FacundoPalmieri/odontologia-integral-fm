import { Component, inject } from "@angular/core";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";

export interface ConfirmDialogData {
  message: string;
  confirmText?: string;
  cancelText?: string;
}

@Component({
  selector: "app-confirm-dialog",
  templateUrl: "./confirm-dialog.component.html",
  standalone: true,
  imports: [
    DialogCloseDirective,
    ZardButtonComponent,
  ],
})
export class ConfirmDialogComponent {
  readonly dialogRef = inject(ZardDialogRef<ConfirmDialogComponent>);
  readonly data: ConfirmDialogData = inject(DIALOG_DATA);

  get message(): string {
    return this.data.message;
  }

  get confirmText(): string {
    return this.data.confirmText ?? "Confirmar";
  }

  get cancelText(): string {
    return this.data.cancelText ?? "Cancelar";
  }
}
