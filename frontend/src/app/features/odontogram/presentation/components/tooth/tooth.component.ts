import { Component, Input, SimpleChanges, OnChanges, input, output } from "@angular/core";
import { CommonModule } from "@angular/common";
import { IconsModule } from "../../../../../core/modules/tabler-icons.module";
import { TreatmentInterfaceOld } from "../../../data/interfaces/treatment.interface";
import { SelectionItem, sameItem } from "../../../utils/odontogram-selection";
import { TreatmentEnum, TreatmentConditionEnum } from "../../../utils/enums/treatment.enum";
import { conditionColor } from "../../../utils/treatment-condition";
import { TreatmentFactory } from "../../../utils/factories/treatment.factory";
import { ToothFaceComponent } from "../tooth-face/tooth-face.component";
import { ToothFaceEnum, ToothFaceLocationEnum } from "../../../utils/enums/tooth-face.enum";

@Component({
  selector: "app-tooth",
  templateUrl: "./tooth.component.html",
  standalone: true,
  host: { "[class.pointer-events-none]": "disabled()", "[class.opacity-40]": "disabled()", "[class.grayscale]": "disabled()" },
  imports: [
    CommonModule,
    IconsModule,
    ToothFaceComponent,
  ],
})
export class ToothComponent implements OnChanges {
  @Input() toothNumber: number = 0;
  @Input() treatments: TreatmentInterfaceOld[] = [];
  readonly selection = input<SelectionItem[]>([]);
  readonly select = output<SelectionItem>();
  /** Greyed out and not clickable (e.g. the picker reached its limit). */
  readonly disabled = input(false);

  toothFaceTypeEnum = ToothFaceLocationEnum;
  TreatmentEnum = TreatmentEnum;
  private treatmentsList = TreatmentFactory.createTreatments();

  get faceToPositionMap(): Record<ToothFaceEnum, ToothFaceLocationEnum> {
    const toothStr = this.toothNumber.toString();
    const quadrantStr = toothStr.charAt(0);
    const quadrant = parseInt(quadrantStr, 10);

    const isUpperRight = quadrant === 1 || quadrant === 5;
    const isUpperLeft = quadrant === 2 || quadrant === 6;
    const isLowerRight = quadrant === 4 || quadrant === 8;

    if (isUpperRight) {
      return {
        [ToothFaceEnum.VESTIBULAR]: ToothFaceLocationEnum.TOP,
        [ToothFaceEnum.PALATINO]: ToothFaceLocationEnum.BOTTOM,
        [ToothFaceEnum.DISTAL]: ToothFaceLocationEnum.LEFT,
        [ToothFaceEnum.MESIAL]: ToothFaceLocationEnum.RIGHT,
        [ToothFaceEnum.OCLUSAL]: ToothFaceLocationEnum.CENTER,
      } as Record<ToothFaceEnum, ToothFaceLocationEnum>;
    } else if (isUpperLeft) {
      return {
        [ToothFaceEnum.VESTIBULAR]: ToothFaceLocationEnum.TOP,
        [ToothFaceEnum.PALATINO]: ToothFaceLocationEnum.BOTTOM,
        [ToothFaceEnum.MESIAL]: ToothFaceLocationEnum.LEFT,
        [ToothFaceEnum.DISTAL]: ToothFaceLocationEnum.RIGHT,
        [ToothFaceEnum.OCLUSAL]: ToothFaceLocationEnum.CENTER,
      } as Record<ToothFaceEnum, ToothFaceLocationEnum>;
    } else if (isLowerRight) {
      return {
        [ToothFaceEnum.LINGUAL]: ToothFaceLocationEnum.TOP,
        [ToothFaceEnum.VESTIBULAR]: ToothFaceLocationEnum.BOTTOM,
        [ToothFaceEnum.DISTAL]: ToothFaceLocationEnum.LEFT,
        [ToothFaceEnum.MESIAL]: ToothFaceLocationEnum.RIGHT,
        [ToothFaceEnum.OCLUSAL]: ToothFaceLocationEnum.CENTER,
      } as Record<ToothFaceEnum, ToothFaceLocationEnum>;
    } else {
      // Lower Left
      return {
        [ToothFaceEnum.LINGUAL]: ToothFaceLocationEnum.TOP,
        [ToothFaceEnum.VESTIBULAR]: ToothFaceLocationEnum.BOTTOM,
        [ToothFaceEnum.MESIAL]: ToothFaceLocationEnum.LEFT,
        [ToothFaceEnum.DISTAL]: ToothFaceLocationEnum.RIGHT,
        [ToothFaceEnum.OCLUSAL]: ToothFaceLocationEnum.CENTER,
      } as Record<ToothFaceEnum, ToothFaceLocationEnum>;
    }
  }

  cariesFaces: { [key in ToothFaceLocationEnum]?: TreatmentInterfaceOld } = {};

  generalTreatments: TreatmentInterfaceOld[] = [];

  constructor() {
    this._processTreatments();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes["treatments"]) {
      this._processTreatments();
    }
  }

  private _processTreatments() {
    this.cariesFaces = {};
    this.generalTreatments = [];

    const facesTreatments: {
      [key in ToothFaceLocationEnum]?: TreatmentInterfaceOld[];
    } = {};

    if (this.treatments?.length > 0) {
      this.treatments.forEach((treatment) => {
        if (
          treatment.name === TreatmentEnum.CARIES ||
          treatment.name === TreatmentEnum.OBTURACION_COMPOSITE
        ) {
          treatment.faces?.forEach((face) => {
            const position = this.faceToPositionMap[face as ToothFaceEnum];
            if (position) {
              if (!facesTreatments[position]) {
                facesTreatments[position] = [];
              }
              facesTreatments[position]!.push(treatment);
            }
          });
        } else {
          this.generalTreatments.push(treatment);
        }
      });

      Object.entries(facesTreatments).forEach(([position, treatments]) => {
        const hasCaries = treatments.some(
          (t) => t.name === TreatmentEnum.CARIES,
        );
        const hasObtComposite = treatments.some(
          (t) => t.name === TreatmentEnum.OBTURACION_COMPOSITE,
        );

        if (hasCaries && hasObtComposite) {
          this.cariesFaces[position as ToothFaceLocationEnum] = {
            name: TreatmentEnum.DUAL_TREATMENT,
            treatmentType: TreatmentConditionEnum.FINISHED,
            label: "D",
            faces: [],
          };
        } else if (treatments.length > 0) {
          this.cariesFaces[position as ToothFaceLocationEnum] = treatments[0];
        }
      });
    }
  }

  getTreatmentIcons(treatment: TreatmentInterfaceOld): string[] {
    const showTreatment = this.treatmentsList.find(
      (t) => t.name === treatment.name,
    );
    return showTreatment?.icons || [];
  }

  /** Zigzag of a removable prosthesis, drawn on the outer side of the arch (above upper teeth, below lower ones). */
  readonly prosthesisZigzag = Array.from({ length: 9 }, (_, i) => `${i * 8},${i % 2 ? 2 : 8}`).join(" ");

  get isUpper(): boolean {
    return [1, 2, 5, 6].includes(Math.floor(this.toothNumber / 10));
  }

  /** Pixels the zigzag grows toward the midline when the prosthesis crosses it, to bridge the gap between both halves. */
  prosthesisExtension(treatment: TreatmentInterfaceOld): { left: number; right: number } {
    const quadrant = Math.floor(this.toothNumber / 10);
    const neighbor = ({ 1: 2, 2: 1, 3: 4, 4: 3, 5: 6, 6: 5, 7: 8, 8: 7 } as Record<number, number>)[quadrant] * 10 + 1;
    const extend = this.toothNumber % 10 === 1 && !!treatment.teeth?.includes(neighbor) ? 8 : 0;
    return [1, 4, 5, 8].includes(quadrant) ? { left: 0, right: extend } : { left: extend, right: 0 };
  }

  calculateMargin(index: number, totalIcons: number): string {
    if (totalIcons > 1 && index < totalIcons - 1) {
      return "mr-[-18px]";
    }
    return "";
  }

  conditionColor = conditionColor;

  isSelected(face?: ToothFaceLocationEnum): boolean {
    const item = this._item(face);
    return this.selection().some((s) => sameItem(s, item));
  }

  /** Some face of this tooth (not the whole tooth) is in the selection. */
  hasSelectedFace(): boolean {
    return this.selection().some((s) => s.tooth === this.toothNumber && !!s.face);
  }

  toggle(face?: ToothFaceLocationEnum) {
    this.select.emit(this._item(face));
  }

  private _item(location?: ToothFaceLocationEnum): SelectionItem {
    const face = Object.entries(this.faceToPositionMap).find(([, l]) => l === location)?.[0];
    return { tooth: this.toothNumber, face: face as ToothFaceEnum | undefined };
  }
}
