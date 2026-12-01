import { Directive } from "@angular/core";
import { tableHeadVariants, tableRowVariants, tableVariants, tableCellVariants } from "@/shared/components/table/table.variants";

/**
 * Zard table styling for a CDK table. `z-table` is a component and cannot share an element with `cdk-table`,
 * so these directives apply Zard's own variants (the same classes) to the CDK elements.
 */
@Directive({ selector: "table[cdk-table]", host: { "[class]": "classes" } })
export class AppTableStyle {
  protected readonly classes = tableVariants();
}

@Directive({ selector: "th[cdk-header-cell]", host: { "[class]": "classes" } })
export class AppTableHeadStyle {
  protected readonly classes = tableHeadVariants();
}

@Directive({ selector: "td[cdk-cell]", host: { "[class]": "classes" } })
export class AppTableCellStyle {
  protected readonly classes = tableCellVariants();
}

@Directive({ selector: "tr[cdk-header-row], tr[cdk-row]", host: { "[class]": "classes" } })
export class AppTableRowStyle {
  protected readonly classes = tableRowVariants();
}

export const APP_TABLE_STYLE = [AppTableStyle, AppTableHeadStyle, AppTableCellStyle, AppTableRowStyle] as const;
