import { inject, Injectable, InjectionToken, Injector, Type } from "@angular/core";
import { toObservable } from "@angular/core/rxjs-interop";
import { filter, map, Observable, take } from "rxjs";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { Z_MODAL_DATA, ZardDialogService } from "@/shared/components/dialog/dialog.service";

/** Data passed to the dialog (`data` in `open`); untyped, so declare the shape where you inject it. */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export const DIALOG_DATA = Z_MODAL_DATA as InjectionToken<any>;

export interface AppDialogConfig<D = unknown> {
  data?: D;
  /** CSS width of the panel, e.g. "600px". */
  width?: string;
  /** Accessible title (the dialog content draws its own visible header). */
  title?: string;
  disableClose?: boolean;
  /** Sizing options: `maxWidth` is used when `width` is absent, the rest is ignored. */
  maxWidth?: string;
  minWidth?: string;
  height?: string;
  maxHeight?: string;
  panelClass?: string | string[];
  autoFocus?: boolean | string;
  restoreFocus?: boolean;
  hasBackdrop?: boolean;
}

// eslint-disable-next-line @typescript-eslint/no-explicit-any
export interface AppDialogRef<T = any, R = any> {
  componentInstance: T | null;
  close(result?: R): void;
  afterClosed(): Observable<R | undefined>;
}

/**
 * Opens a component in a Zard dialog: `open(Component, { data, width })` + `afterClosed()`; the content draws its own header and actions.
 * Inside the dialog: `injectDialogData<T>()` for the data and `inject(ZardDialogRef)` to close it.
 */
@Injectable({ providedIn: "root" })
export class DialogService {
  private readonly zard = inject(ZardDialogService);
  private readonly injector = inject(Injector);

  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  open<T, D = any, R = any>(content: Type<T>, config: AppDialogConfig<D> = {}): AppDialogRef<T, R> {
    const ref = this.zard.create<T, D>({
      zContent: content,
      zData: config.data,
      zWidth: config.width ?? config.maxWidth,
      zTitle: config.title ?? "Diálogo",
      zHideHeader: true,
      zHideFooter: true,
      zClosable: false,
      zMaskClosable: !config.disableClose,
    }) as ZardDialogRef<T, R>;

    return {
      get componentInstance() {
        return ref.componentInstance();
      },
      close: (result?: R) => ref.close(result),
      afterClosed: () =>
        toObservable(ref.isClosing, { injector: this.injector }).pipe(
          filter(Boolean),
          take(1),
          map(() => ref.result()),
        ),
    };
  }
}
