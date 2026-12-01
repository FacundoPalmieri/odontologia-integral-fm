import { Component } from "@angular/core";

import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";

@Component({
  selector: "app-reports",
  templateUrl: "./reports.component.html",
  standalone: true,
  imports: [
    PageToolbarComponent,
  ],
})
export class ReportsComponent {
  constructor() {}
}
