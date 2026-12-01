import { Component } from "@angular/core";

import { PageToolbarComponent } from "../../../../../shared/components/page-toolbar/page-toolbar.component";

@Component({
  selector: "app-dashboard",
  templateUrl: "./dashboard.component.html",
  standalone: true,
  imports: [
    PageToolbarComponent,
  ],
})
export class DashboardComponent {
  constructor() {}
}
