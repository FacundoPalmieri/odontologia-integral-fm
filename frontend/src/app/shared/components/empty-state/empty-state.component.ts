import { ChangeDetectionStrategy, Component, input } from "@angular/core";
import { provideIcons } from "@ng-icons/core";
import { lucideInbox } from "@ng-icons/lucide";
import { ZardEmptyComponent } from "@/shared/components/empty/empty.component";

/** Empty list/section: Zard's `z-empty` with an icon, a message and an optional hint. */
@Component({
  selector: "app-empty-state",
  viewProviders: [provideIcons({ lucideInbox })],
  imports: [ZardEmptyComponent],
  template: `<z-empty class="py-10" zIcon="lucideInbox" [zTitle]="message()" [zDescription]="description()" />`,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EmptyStateComponent {
  readonly message = input.required<string>();
  readonly description = input<string>("");
}
