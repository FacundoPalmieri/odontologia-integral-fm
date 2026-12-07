import { bootstrapApplication } from "@angular/platform-browser";
import { provideBrowserGlobalErrorListeners } from "@angular/core";
import { LandingComponent } from "./app/landing/landing.component";

bootstrapApplication(LandingComponent, { providers: [provideBrowserGlobalErrorListeners()] }).catch((err) => console.error(err));
