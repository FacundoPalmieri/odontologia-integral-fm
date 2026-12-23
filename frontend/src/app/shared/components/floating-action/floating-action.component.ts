import { ChangeDetectionStrategy, Component, input, output } from "@angular/core";
import { NgIcon } from "@ng-icons/core";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { LucideIconPipe } from "../../pipes/lucide-icon.pipe";

/** Primary page action pinned to the bottom-right corner (save, create, finish), always visible while scrolling. */
@Component({
  selector: "app-floating-action",
  template: `
    <div class="fixed right-8 bottom-8 z-50">
      <button z-button zSize="lg" class="font-semibold shadow-2xl" [zDisabled]="disabled()" (click)="action.emit()">
        <ng-icon [name]="icon() | lucideIcon" />
        {{ text() }}
      </button>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgIcon, ZardButtonComponent, LucideIconPipe],
})
export class FloatingActionComponent {
  readonly text = input.required<string>();
  readonly icon = input("device-floppy");
  readonly disabled = input(false);
  readonly action = output<void>();
}
