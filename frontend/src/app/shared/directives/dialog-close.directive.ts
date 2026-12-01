import { Directive, inject, input } from "@angular/core";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";

/** Closes the dialog it lives in, optionally with a result: `<button [appDialogClose]="value">`. */
@Directive({
  selector: "[appDialogClose]",
  host: { "(click)": "ref.close(result())" },
})
export class DialogCloseDirective {
  protected readonly ref = inject(ZardDialogRef);
  readonly result = input<unknown>(undefined, { alias: "appDialogClose" });
}
