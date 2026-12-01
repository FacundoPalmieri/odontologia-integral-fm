import { ZardProgressComponent } from "@/shared/components/progress/progress.component";
import { Component, inject } from "@angular/core";
import { LoaderService } from "../../../core/services/loader.service";
import { CommonModule } from "@angular/common";

@Component({
  selector: "app-loader",
  templateUrl: "./loader.component.html",
  styleUrls: ["./loader.component.scss"],
  standalone: true,
  imports: [
    ZardProgressComponent,
    CommonModule,
  ],
})
export class LoaderComponent {
  loaderService = inject(LoaderService);
  loading$ = this.loaderService.loading$;
}
