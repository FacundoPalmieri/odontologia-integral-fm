import { provideIcons } from "@ng-icons/core";
import { ICON_SET } from "../../shared/utils/icon-map";
import { provideZard } from '@/shared/core/provider/providezard';
import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideZonelessChangeDetection,
} from "@angular/core";
import { provideRouter } from "@angular/router";
import { routes } from "./app.routes";
import { provideAnimationsAsync } from "@angular/platform-browser/animations/async";
import {
  provideHttpClient,
  withFetch,
  withInterceptors,
} from "@angular/common/http";
import { errorInterceptor } from "../interceptors/error.interceptor";
import { tokenInterceptor } from "../interceptors/token.interceptor";
import { ThemeService } from "../theme/theme.service";

export const appConfig: ApplicationConfig = {
  providers: [
    provideZonelessChangeDetection(),
    provideRouter(routes),
    provideAnimationsAsync(),
    provideHttpClient(
      withInterceptors([errorInterceptor, tokenInterceptor]),
      withFetch(),
    ),
    // brand colors from theme.json (or the API) before the first render
    provideAppInitializer(() => inject(ThemeService).init()),
    provideZard(),
    // every icon that is referenced by name (menus, toolbar, tabs, toggle items), outside any component template
    provideIcons(ICON_SET),
  ],
};
