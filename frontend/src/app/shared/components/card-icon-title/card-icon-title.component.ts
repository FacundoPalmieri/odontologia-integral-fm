import { NgIcon } from "@ng-icons/core";
import { LucideIconPipe } from "@/shared/pipes/lucide-icon.pipe";
import { Component, Input } from "@angular/core";


@Component({
  selector: "app-card-icon-title",
  standalone: true,
  imports: [
    NgIcon,
    LucideIconPipe,
  ],
  templateUrl: "./card-icon-title.component.html",
})
export class CardIconTitleComponent {
  @Input() title!: string;
  @Input() subtitle?: string;
  @Input() icon!: string;
  /** Kept for existing callers: the tile is neutral now, color no longer carries meaning. */
  @Input() backgroundColor?: string;
}
