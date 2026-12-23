import {
  booleanAttribute,
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  ViewEncapsulation,
} from '@angular/core';

import { NgIcon, provideIcons } from '@ng-icons/core';
import { lucideChevronDown, lucideChevronLeft, lucideChevronRight } from '@ng-icons/lucide';

import { mergeClasses } from '@/shared/utils/merge-classes';

import { ZardCalendarI18nService } from './calendar-i18n.service';
import type { ZardCalendarCaptionLayout } from './calendar.types';
import {
  calendarCaptionLabelVariants,
  calendarCaptionVariants,
  calendarDropdownRootVariants,
  calendarDropdownsVariants,
  calendarNavButtonVariants,
  calendarNavSpacerVariants,
  calendarNavVariants,
} from './calendar.variants';
import { ZardDropdownImports } from '@/shared/components/dropdown/dropdown.imports';
import { ZardButtonComponent } from '@/shared/components/button/button.component';
import type { ZardButtonTypeVariants } from '@/shared/components/button/button.variants';

const captionTrigger = 'h-7 ps-2 pe-1.5 flex items-center gap-1 text-sm cursor-pointer hover:bg-accent focus-visible:outline-none';

@Component({
  selector: 'z-calendar-navigation',
  imports: [ZardButtonComponent, NgIcon, ...ZardDropdownImports],
  template: `
    <div [class]="navClasses()">
      @if (zShowPreviousButton()) {
        <button
          type="button"
          z-button
          [zType]="zButtonVariant()"
          [class]="navButtonClasses()"
          (click)="onPreviousClick()"
          [zDisabled]="isPreviousDisabled()"
          [attr.aria-label]="labels().previousMonth"
        >
          <ng-icon name="lucideChevronLeft" class="size-4! rtl:rotate-180" />
        </button>
      } @else {
        <div [class]="navSpacerClasses()" aria-hidden="true"></div>
      }

      @if (zShowNextButton()) {
        <button
          type="button"
          z-button
          [zType]="zButtonVariant()"
          [class]="navButtonClasses()"
          (click)="onNextClick()"
          [zDisabled]="isNextDisabled()"
          [attr.aria-label]="labels().nextMonth"
        >
          <ng-icon name="lucideChevronRight" class="size-4! rtl:rotate-180" />
        </button>
      } @else {
        <div [class]="navSpacerClasses()" aria-hidden="true"></div>
      }
    </div>

    <div data-slot="calendar-caption" [class]="captionClasses()">
      @if (zCaptionLayout() === 'label') {
        <span [class]="captionLabelClasses()">{{ monthYearLabel() }}</span>
      } @else {
        <div [class]="dropdownsClasses()">
          @if (showMonthDropdown()) {
            <button type="button" [class]="triggerClasses()" [disabled]="disabled()" z-dropdown [zDropdownMenu]="monthMenu" [attr.aria-label]="labels().chooseMonth ?? 'Choose the month'">
              {{ currentMonthName() }}
              <ng-icon name="lucideChevronDown" class="text-muted-foreground size-3.5!" />
            </button>
            <z-dropdown-menu-content #monthMenu="zDropdownMenuContent" class="max-h-56 overflow-y-auto">
              @for (month of months(); track month; let monthIndex = $index) {
                <button type="button" z-dropdown-menu-item (click)="monthChange.emit(monthIndex.toString())">{{ month }}</button>
              }
            </z-dropdown-menu-content>
          } @else {
            <span [class]="captionLabelClasses()">{{ longMonthName() }}</span>
          }

          @if (showYearDropdown()) {
            <button type="button" [class]="triggerClasses()" [disabled]="disabled()" z-dropdown [zDropdownMenu]="yearMenu" [attr.aria-label]="labels().chooseYear ?? 'Choose the year'">
              {{ currentYear() }}
              <ng-icon name="lucideChevronDown" class="text-muted-foreground size-3.5!" />
            </button>
            <z-dropdown-menu-content #yearMenu="zDropdownMenuContent" class="max-h-56 overflow-y-auto">
              @for (year of availableYears(); track year) {
                <button type="button" z-dropdown-menu-item (click)="yearChange.emit(year.toString())">{{ year }}</button>
              }
            </z-dropdown-menu-content>
          } @else {
            <span [class]="captionLabelClasses()">{{ currentYear() }}</span>
          }
        </div>
      }
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
  encapsulation: ViewEncapsulation.None,
  viewProviders: [provideIcons({ lucideChevronDown, lucideChevronLeft, lucideChevronRight })],
  host: {
    class: 'block w-full',
  },
  exportAs: 'zCalendarNavigation',
})
export class ZardCalendarNavigationComponent {
  private readonly calendarI18n = inject(ZardCalendarI18nService);

  // Inputs
  readonly currentMonth = input.required<string>();
  readonly currentYear = input.required<string>();
  readonly minDate = input<Date | null>(null);
  readonly maxDate = input<Date | null>(null);
  readonly disabled = input<boolean>(false);
  readonly zCaptionLayout = input<ZardCalendarCaptionLayout>('label');
  readonly zButtonVariant = input<ZardButtonTypeVariants>('ghost');
  /**
   * In a multi-month calendar only the first month owns the previous arrow and only the last
   * one owns the next arrow. The hidden side keeps a spacer so the caption stays centered.
   */
  readonly zShowPreviousButton = input(true, { transform: booleanAttribute });
  readonly zShowNextButton = input(true, { transform: booleanAttribute });

  // Outputs
  readonly monthChange = output<string>();
  readonly yearChange = output<string>();
  readonly previousMonth = output<void>();
  readonly nextMonth = output<void>();
  readonly months = this.calendarI18n.shortMonths;
  protected readonly labels = this.calendarI18n.labels;

  protected readonly navClasses = computed(() => mergeClasses(calendarNavVariants()));
  protected readonly navButtonClasses = computed(() => mergeClasses(calendarNavButtonVariants()));
  protected readonly navSpacerClasses = computed(() => mergeClasses(calendarNavSpacerVariants()));
  protected readonly captionClasses = computed(() => mergeClasses(calendarCaptionVariants()));
  protected readonly dropdownsClasses = computed(() => mergeClasses(calendarDropdownsVariants()));
  protected readonly triggerClasses = computed(() => mergeClasses(calendarDropdownRootVariants(), captionTrigger));
  protected readonly captionLabelClasses = computed(() =>
    mergeClasses(calendarCaptionLabelVariants({ layout: this.zCaptionLayout() === 'label' ? 'label' : 'dropdown' })),
  );

  protected readonly showMonthDropdown = computed(() => {
    const layout = this.zCaptionLayout();
    return layout === 'dropdown' || layout === 'dropdown-months';
  });

  protected readonly showYearDropdown = computed(() => {
    const layout = this.zCaptionLayout();
    return layout === 'dropdown' || layout === 'dropdown-years';
  });

  protected readonly availableYears = computed(() => {
    const minYear = this.minDate()?.getFullYear() ?? new Date().getFullYear() - 110;
    const maxYear = this.maxDate()?.getFullYear() ?? new Date().getFullYear() + 10;
    const years = [];
    for (let i = maxYear; i >= minYear; i--) {
      years.push(i);
    }
    return years;
  });

  /** Index of the month the caption points at, falling back to the current one. */
  protected readonly selectedMonthIndex = computed(() => {
    const selectedMonth = Number.parseInt(this.currentMonth(), 10);
    const monthList = this.months();
    return !Number.isNaN(selectedMonth) && monthList[selectedMonth] ? selectedMonth : new Date().getMonth();
  });

  protected readonly currentMonthName = computed(() => this.months()[this.selectedMonthIndex()]);

  /** Full month name, used by the `label`, `dropdown-years` and `dropdown-months` captions. */
  protected readonly longMonthName = computed(() => {
    const parsedMonth = Number.parseInt(this.currentMonth(), 10);
    const month = Number.isNaN(parsedMonth) ? new Date().getMonth() : parsedMonth;
    const longMonths = this.calendarI18n.longMonths();
    return longMonths[month] ?? longMonths[new Date().getMonth()];
  });

  protected readonly monthYearLabel = computed(() => `${this.longMonthName()} ${this.currentYear()}`);

  protected readonly isPreviousDisabled = computed(() => {
    if (this.disabled()) {
      return true;
    }

    const minDate = this.minDate();
    if (!minDate) {
      return false;
    }

    const currentMonth = Number.parseInt(this.currentMonth());
    const currentYear = Number.parseInt(this.currentYear());
    const firstDayOfCurrentMonth = new Date(currentYear, currentMonth, 1);

    return minDate.getTime() >= firstDayOfCurrentMonth.getTime();
  });

  protected readonly isNextDisabled = computed(() => {
    if (this.disabled()) {
      return true;
    }

    const maxDate = this.maxDate();
    if (!maxDate) {
      return false;
    }

    const currentMonth = Number.parseInt(this.currentMonth());
    const currentYear = Number.parseInt(this.currentYear());
    const nextMonth = new Date(currentYear, currentMonth + 1, 1);

    return nextMonth.getTime() > maxDate.getTime();
  });

  protected onPreviousClick(): void {
    this.previousMonth.emit();
  }

  protected onNextClick(): void {
    this.nextMonth.emit();
  }

}
