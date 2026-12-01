import { Component } from "@angular/core";
import { RouterModule } from "@angular/router";
import { LoaderComponent } from "./shared/components/loader/loader.component";
import { ZardSonnerComponent } from "@/shared/components/sonner/sonner.component";

@Component({
  selector: "app-root",
  standalone: true,
  imports: [
    RouterModule,
    LoaderComponent,
    ZardSonnerComponent,
  ],
  template: `
    <app-loader></app-loader>
    <!-- <app-gesture-control></app-gesture-control> -->
    <router-outlet></router-outlet>
    <z-sonner position="bottom-center" [richColors]="true" />
  `,
})
export class AppComponent {}
