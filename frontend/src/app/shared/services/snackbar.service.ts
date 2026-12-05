import { inject, Injectable } from "@angular/core";
import { ZardSonnerService } from "@/shared/components/sonner/sonner.service";
import { SnackbarTypeEnum } from "../utils/enums/snackbar-type.enum";

/** App notifications, shown as Zard toasts (sonner). Keeps the signature the screens already call; an identical message is shown once. */
@Injectable({ providedIn: "root" })
export class SnackbarService {
  private readonly toast = inject(ZardSonnerService);

  /**
   * @param message Text to show.
   * @param duration Milliseconds before it closes (default 3000).
   * @param _horizontal Ignored: toasts share the position set on `<z-sonner>` in the root.
   * @param _vertical Ignored, see above.
   * @param type Success, error, warning or info (default).
   */
  openSnackbar(
    message: string,
    duration = 3000,
    _horizontal: "start" | "center" | "end" = "center",
    _vertical: "top" | "bottom" = "bottom",
    type: SnackbarTypeEnum = SnackbarTypeEnum.Info,
  ): void {
    const show = {
      [SnackbarTypeEnum.Success]: this.toast.success,
      [SnackbarTypeEnum.Error]: this.toast.error,
      [SnackbarTypeEnum.Warning]: this.toast.warning,
      [SnackbarTypeEnum.Info]: this.toast.info,
    }[type];
    // The same id updates the visible toast instead of stacking a copy (e.g. several requests failing with one message).
    show.call(this.toast, message, { duration, id: `${type}:${message}` });
  }

  closeSnackbar(): void {
    this.toast.dismiss();
  }
}
