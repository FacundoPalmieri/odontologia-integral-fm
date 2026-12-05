import { ZardBadgeComponent } from "@/shared/components/badge/badge.component";
import { ZardTabsImports } from "@/shared/components/tabs/tabs.imports";
import { Component, computed, inject, input, Input, model, OnChanges, output, signal, SimpleChanges } from "@angular/core";
import { CommonModule } from "@angular/common";
import { FormsModule } from "@angular/forms";
import { AddTreatmentDialogComponent } from "../../components/add-treatment-dialog/add-treatment-dialog.component";
import { QuadrantEnum } from "../../../../patients/utils/enums/consultation-instance.enum";
import { QUADRANT_TEETH } from "../../../../patients/utils/scope-rules";
import { SelectionItem, sameItem, selectionLabel } from "../../../utils/odontogram-selection";
import { TreatmentInterfaceOld } from "../../../data/interfaces/treatment.interface";
import { conditionColor } from "../../../utils/treatment-condition";
import { ToothInterface } from "../../../data/interfaces/tooth.interface";
import { OdontogramInterface } from "../../../data/interfaces/odontogram.interface";
import { IconsModule } from "../../../../../core/modules/tabler-icons.module";
import { ToothComponent } from "../../components/tooth/tooth.component";
import { mockOdontogram1, mockOdontogram2, mockOdontogram3 } from "../../../../../shared/utils/mocks/odontogram.mock";
import { TreatmentEnum } from "../../../utils/enums/treatment.enum";
import { dropBrokenGroups, originsOf } from "../../../utils/odontogram-to-treatment-instances";
import { DialogService } from "@/shared/services/dialog.service";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardSeparatorComponent } from "@/shared/components/separator/separator.component";
import { lucideCircleX, lucideX } from "@ng-icons/lucide";

interface QuickGroup {
  label: string;
  icon: string;
  teeth: number[];
}

/** Quadrants of each dentition in FDI order: upper right, upper left, lower left, lower right. */
const QUADRANTS = {
  permanent: [QuadrantEnum.UPPER_RIGHT, QuadrantEnum.UPPER_LEFT, QuadrantEnum.LOWER_LEFT, QuadrantEnum.LOWER_RIGHT],
  temporary: [QuadrantEnum.UPPER_RIGHT_TEMPORARY, QuadrantEnum.UPPER_LEFT_TEMPORARY, QuadrantEnum.LOWER_LEFT_TEMPORARY, QuadrantEnum.LOWER_RIGHT_TEMPORARY],
};

/** Four quadrants plus upper and lower maxillary of one dentition. */
const dentitionGroups = (quadrants: QuadrantEnum[], first: number, suffix: string): QuickGroup[] => {
  const teeth = (qs: QuadrantEnum[]) => qs.flatMap((q) => QUADRANT_TEETH[q]);
  return [
    ...quadrants.map((q, i) => ({ label: `Cuadrante ${first + i}`, icon: `square-number-${first + i}`, teeth: QUADRANT_TEETH[q] })),
    { label: `Maxilar superior${suffix}`, icon: "layout-navbar", teeth: teeth(quadrants.slice(0, 2)) },
    { label: `Maxilar inferior${suffix}`, icon: "layout-bottombar", teeth: teeth(quadrants.slice(2)) },
  ];
};

interface BridgeConnectionInterface {
  startTooth: number;
  endTooth: number;
  treatment: TreatmentInterfaceOld;
}

interface OdontogramDateInterface {
  date: Date;
  odontogram: OdontogramInterface;
}

@Component({
  viewProviders: [provideIcons({ lucideCircleX, lucideX })],
  selector: "app-odontogram",
  templateUrl: "./odontogram.component.html",
  styleUrl: "./odontogram.component.scss",
  standalone: true,
  imports: [
    ZardBadgeComponent,
    ...ZardTabsImports,
    CommonModule,
    IconsModule,
    ToothComponent,
    FormsModule,
    NgIcon,
    ...ZardSelectImports,
    ZardSeparatorComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class OdontogramComponent implements OnChanges {
  mockOdontogram1 = mockOdontogram1;
  mockOdontogram2 = mockOdontogram2;
  mockOdontogram3 = mockOdontogram3;
  baseOdontogram: OdontogramInterface = {
    upperTeethLeft: [
      { number: 18 },
      { number: 17 },
      { number: 16 },
      { number: 15 },
      { number: 14 },
      { number: 13 },
      { number: 12 },
      { number: 11 },
    ],
    upperTeethRight: [
      { number: 21 },
      { number: 22 },
      { number: 23 },
      { number: 24 },
      { number: 25 },
      { number: 26 },
      { number: 27 },
      { number: 28 },
    ],
    lowerTeethLeft: [
      { number: 48 },
      { number: 47 },
      { number: 46 },
      { number: 45 },
      { number: 44 },
      { number: 43 },
      { number: 42 },
      { number: 41 },
    ],
    lowerTeethRight: [
      { number: 31 },
      { number: 32 },
      { number: 33 },
      { number: 34 },
      { number: 35 },
      { number: 36 },
      { number: 37 },
      { number: 38 },
    ],
  };

  odontogramDates: OdontogramDateInterface[] = [
    {
      date: new Date(2025, 2, 15),
      odontogram: this.mockOdontogram1,
    },
    {
      date: new Date(2024, 11, 20),
      odontogram: this.mockOdontogram2,
    },
    {
      date: new Date(2024, 8, 5),
      odontogram: this.mockOdontogram3,
    },
  ];

  @Input() odontogram: OdontogramInterface = this.baseOdontogram;
  @Input() showDateSelector: boolean = false;
  /** View only: teeth and faces cannot be selected, so no treatment can be added. */
  readonly readOnly = input(false);
  treatmentEnum = TreatmentEnum;

  private readonly dialog = inject(DialogService);
  readonly viewItems = [
    { value: "permanent", label: "Permanente" },
    { value: "temporary", label: "Temporal" },
    { value: "mixed", label: "Mixta" },
  ] as const;
  readonly view = signal<"permanent" | "temporary" | "mixed">("permanent");
  readonly viewIndex = computed(() => this.viewItems.findIndex((v) => v.value === this.view()));
  readonly showPermanent = computed(() => this.view() !== "temporary");
  readonly showTemporary = computed(() => this.view() !== "permanent");
  /** Picked teeth/faces; two-way so a parent can read it. */
  readonly selection = model<SelectionItem[]>([]);
  /** Picker mode (no treatments): `tooth` takes whole teeth, `face` takes a single face. Hides Confirm and the group shortcuts. */
  readonly pick = input<"tooth" | "face" | null>(null);
  /** Picker mode: most teeth that can be picked (null = no limit). */
  readonly maxSelection = input<number | null>(null);
  /** Emits the odontogram after treatments were added (the teeth are updated in place). */
  readonly changed = output<OdontogramInterface>();

  /** Shortcuts under the teeth, following the active view. */
  readonly quickGroups = computed<QuickGroup[]>(() => {
    const groups = [
      ...(this.showPermanent() ? dentitionGroups(QUADRANTS.permanent, 1, this.view() === "mixed" ? " (permanente)" : "") : []),
      ...(this.showTemporary() ? dentitionGroups(QUADRANTS.temporary, 5, this.view() === "mixed" ? " (temporal)" : "") : []),
    ];
    return [...groups, { label: "Boca completa", icon: "dental", teeth: [...new Set(groups.flatMap((g) => g.teeth))] }];
  });
  readonly isGroupSelected = (teeth: number[]) =>
    teeth.every((t) => this.selection().some((s) => s.tooth === t && !s.face));
  selectionLabel = selectionLabel;

  bridgeConnections: BridgeConnectionInterface[] = [];
  selectedDate: OdontogramDateInterface = this.odontogramDates[0];
  selectedOdontogram: OdontogramInterface = this.selectedDate.odontogram;
  conditionColor = conditionColor;

  constructor() {}

  ngOnChanges(changes: SimpleChanges): void {
    if (changes["odontogram"]) {
      this.detectBridges();
    }
  }

  private detectBridges() {
    this.bridgeConnections = [];
    const allTeeth = [
      ...(this.odontogram.upperTeethLeft || []),
      ...(this.odontogram.upperTeethRight || []),
      ...(this.odontogram.lowerTeethLeft || []),
      ...(this.odontogram.lowerTeethRight || []),
      ...(this.odontogram.temporaryUpperLeft || []),
      ...(this.odontogram.temporaryUpperRight || []),
      ...(this.odontogram.temporaryLowerLeft || []),
      ...(this.odontogram.temporaryLowerRight || []),
    ];

    allTeeth.forEach((tooth) => {
      if (tooth.treatments) {
        tooth.treatments.forEach((treatment: TreatmentInterfaceOld) => {
          if (
            treatment.name === TreatmentEnum.PUENTE &&
            treatment.bridgeStart &&
            treatment.bridgeEnd
          ) {
            this.bridgeConnections.push({
              startTooth: treatment.bridgeStart,
              endTooth: treatment.bridgeEnd,
              treatment,
            });
          }
        });
      }
    });
  }

  isUpperTooth(toothNumber: number): boolean {
    const upperTeeth = [
      ...(this.odontogram.upperTeethLeft || []),
      ...(this.odontogram.upperTeethRight || []),
      ...(this.odontogram.temporaryUpperLeft || []),
      ...(this.odontogram.temporaryUpperRight || []),
    ];
    return upperTeeth.some((t) => t.number === toothNumber);
  }

  getToothPosition(toothNumber: number): { x: number; y: number } {
    // Constants for tooth positioning
    const TOOTH_WIDTH = 68; // Width of each tooth component
    const TOOTH_HEIGHT = 68; // Height of each tooth component
    const SECTION_GAP = 16; // Gap between sections
    const UPPER_LOWER_GAP = 16; // Gap between upper and lower sections

    let section:
      | "upperLeft"
      | "upperRight"
      | "lowerLeft"
      | "lowerRight"
      | "tempUpperLeft"
      | "tempUpperRight"
      | "tempLowerLeft"
      | "tempLowerRight";
    let index = -1;

    if (
      this.odontogram.upperTeethLeft?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "upperLeft";
    } else if (
      this.odontogram.upperTeethRight?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "upperRight";
    } else if (
      this.odontogram.lowerTeethLeft?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "lowerLeft";
    } else if (
      this.odontogram.lowerTeethRight?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "lowerRight";
    } else if (
      this.odontogram.temporaryUpperLeft?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "tempUpperLeft";
    } else if (
      this.odontogram.temporaryUpperRight?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "tempUpperRight";
    } else if (
      this.odontogram.temporaryLowerLeft?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "tempLowerLeft";
    } else if (
      this.odontogram.temporaryLowerRight?.find((t, i) => {
        index = i;
        return t.number === toothNumber;
      })
    ) {
      section = "tempLowerRight";
    } else {
      return { x: 0, y: 0 };
    }

    let x = 0;
    let y = 0;

    if (section.includes("Left")) {
      x = index * TOOTH_WIDTH;
    } else if (section.includes("Right")) {
      x = (index + 8) * TOOTH_WIDTH + SECTION_GAP;
    }

    if (section.includes("upper")) {
      y = 0;
    } else if (section.includes("lower")) {
      y = TOOTH_HEIGHT + UPPER_LOWER_GAP;
    }

    if (section.includes("temp")) {
      y += (TOOTH_HEIGHT + UPPER_LOWER_GAP) * 2;
    }

    x += TOOTH_WIDTH / 2;
    y += TOOTH_HEIGHT / 2;

    return { x, y };
  }

  private get _allTeeth() {
    return Object.values(this.odontogram).flat() as ToothInterface[];
  }

  /** Picker at its limit: the teeth not picked cannot take more. */
  blocked(tooth: number): boolean {
    const max = this.maxSelection();
    return max !== null && this.pick() === "tooth" && this.selection().length >= max && !this.selection().some((s) => s.tooth === tooth);
  }

  onSelect(item: SelectionItem) {
    if (this.readOnly()) return;
    const pick = this.pick();
    if (pick && !!item.face !== (pick === "face")) return;
    this.selection.update((list) => {
      if (list.some((s) => sameItem(s, item))) return list.filter((s) => !sameItem(s, item));
      if (pick === "face") return [item];
      const max = this.maxSelection();
      return max !== null && list.length >= max ? list : [...list, item];
    });
  }

  /** Adds every tooth of the group as a whole tooth, or removes them when they were all selected. */
  toggleGroup(teeth: number[]) {
    if (this.readOnly()) return;
    const all = this.isGroupSelected(teeth);
    this.selection.update((list) => [
      ...list.filter((s) => !(teeth.includes(s.tooth) && !s.face && all)),
      ...(all ? [] : teeth.filter((t) => !list.some((s) => s.tooth === t && !s.face)).map((tooth) => ({ tooth }))),
    ]);
  }

  removeFromSelection(item: SelectionItem) {
    this.selection.update((list) => list.filter((s) => !sameItem(s, item)));
  }

  confirmSelection() {
    const selection = this.selection();
    const numbers = new Set(selection.map((s) => s.tooth));
    const treatments: Record<number, TreatmentInterfaceOld[]> = {};
    this._allTeeth.filter((t) => numbers.has(t.number)).forEach((t) => (treatments[t.number] = t.treatments ?? []));

    this.dialog
      .open(AddTreatmentDialogComponent, { width: "800px", data: { selection, treatments, origins: originsOf(this._allTeeth) } })
      .afterClosed()
      .subscribe((result?: Record<number, TreatmentInterfaceOld[]>) => {
        if (!result) return;
        this._allTeeth.forEach((t) => {
          if (result[t.number]) t.treatments = [...result[t.number]];
        });
        dropBrokenGroups(this._allTeeth);
        this.odontogram = Object.fromEntries(
          Object.entries(this.odontogram).map(([k, v]) => [k, [...v]]),
        ) as unknown as OdontogramInterface;
        this.detectBridges();
        this.selection.set([]);
        this.changed.emit(this.odontogram);
      });
  }

  onDateChange(date: OdontogramDateInterface) {
    this.selectedDate = date;
    this.odontogram = date.odontogram;
    this.detectBridges();
  }
}
