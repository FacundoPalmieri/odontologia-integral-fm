import { ChangeDetectionStrategy, Component } from "@angular/core";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { ZardSeparatorComponent } from "@/shared/components/separator/separator.component";

@Component({
  selector: "app-skeleton-card",
  standalone: true,
  imports: [
    ZardSeparatorComponent,
    ...ZardCardImports,
  ],
  templateUrl: "./skeleton-card.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SkeletonCardComponent {}
