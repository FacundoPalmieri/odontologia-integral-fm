import { ChangeDetectionStrategy, Component, input } from "@angular/core";
import { ZardSkeletonComponent } from "@/shared/components/skeleton/skeleton.component";
import { tableCellVariants, tableHeadVariants, tableRowVariants, tableVariants } from "@/shared/components/table/table.variants";

/**
 * Placeholder of a table while its data loads: same Zard table classes as the real one, with skeleton bars.
 * `columns` are Tailwind widths of each bar (e.g. `["w-40", "w-16"]`); `avatar` adds a round skeleton to the first column.
 */
@Component({
  selector: "app-table-skeleton",
  imports: [ZardSkeletonComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <table [class]="table" aria-busy="true" aria-label="Cargando">
      <thead>
        <tr [class]="row">
          @for (width of columns(); track $index) {
            <th [class]="head"><z-skeleton [class]="'h-3.5 ' + width" /></th>
          }
        </tr>
      </thead>
      <tbody>
        @for (_ of rowItems(); track $index) {
          <tr [class]="row">
            @for (width of columns(); track $index; let first = $first) {
              <td [class]="cell">
                @if (first && avatar()) {
                  <div class="flex items-center gap-3">
                    <z-skeleton class="size-8 shrink-0 rounded-full" />
                    <z-skeleton [class]="'h-4 ' + width" />
                  </div>
                } @else {
                  <z-skeleton [class]="'h-4 ' + width" />
                }
              </td>
            }
          </tr>
        }
      </tbody>
    </table>
  `,
})
export class AppTableSkeletonComponent {
  readonly columns = input<string[]>(["w-40", "w-24", "w-32"]);
  readonly rows = input(6);
  readonly avatar = input(false);

  protected readonly table = tableVariants();
  protected readonly head = tableHeadVariants();
  protected readonly cell = tableCellVariants();
  protected readonly row = tableRowVariants();

  protected rowItems = () => Array.from({ length: this.rows() });
}
