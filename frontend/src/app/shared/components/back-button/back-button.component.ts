import { Component, inject, ChangeDetectionStrategy } from "@angular/core";
import { Location } from "@angular/common";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideArrowLeft } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideArrowLeft })],
  selector: "app-back-button",
  template: `
    <button
      z-button zType="outline" zSize="icon-sm"
      zTooltip="Volver"
      aria-label="Volver a la página anterior"
      (click)="goBack()"
    >
      <ng-icon name="lucideArrowLeft" />
    </button>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    NgIcon,
    ...ZardTooltipImports,
    ZardButtonComponent,
  ],
})
export class BackButtonComponent {
  private readonly location = inject(Location);

  goBack(): void {
    this.location.back();
  }
}
