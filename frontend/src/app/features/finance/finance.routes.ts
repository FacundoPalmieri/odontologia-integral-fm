import { Routes } from "@angular/router";
import { provideCharts, withDefaultRegisterables } from "ng2-charts";

export const FINANCE_ROUTES: Routes = [
  {
    path: "",
    providers: [provideCharts(withDefaultRegisterables())],
    loadComponent: () =>
      import("./presentation/pages/finance/finance.component").then(
        (m) => m.FinanceComponent,
      ),
  },
];
