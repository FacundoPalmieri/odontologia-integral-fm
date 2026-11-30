import { OdontogramInterface } from "../../odontogram/data/interfaces/odontogram.interface";
import { TreatmentConditionEnum, TreatmentEnum } from "../../odontogram/utils/enums/treatment.enum";
import { StandalonePrestation } from "../data/interfaces/consultation-draft.interface";
import { buildConsultationInstanceRequest } from "./build-consultation-instance-request";
import { StepStatusEnum } from "./enums/consultation-instance.enum";
import { validateTeeth } from "./scope-rules";

const empty = (): OdontogramInterface => ({ upperTeethLeft: [], upperTeethRight: [{ number: 21 }, { number: 22 }], lowerTeethLeft: [], lowerTeethRight: [] }) as OdontogramInterface;
const ids = new Map([["caries", 5], ["corona", 7]]);
const draft = (over: object = {}) => ({ consultationId: 1, odontogram: empty(), treatmentIdByName: ids, standalone: [], advances: [], ...over });
const step = { stepId: 21, label: "s", status: StepStatusEnum.IN_PROGRESS };
const standalone = (isUnique = false): StandalonePrestation => ({ prestationTypeId: 12, label: "Consulta", price: 1, isUnique, scope: { fullMouth: true }, steps: [step] });

describe("buildConsultationInstanceRequest", () => {
  it("rejects an empty consultation", () => {
    expect(buildConsultationInstanceRequest(draft())).toEqual({ error: "Agregá al menos un tratamiento o una prestación." });
  });

  it("sends a standalone prestation alone (the bug: no prestation[] was sent)", () => {
    const r = buildConsultationInstanceRequest(draft({ standalone: [standalone()] })) as any;
    expect(r.request.treatmentInstance).toBeUndefined();
    expect(r.request.prestation).toEqual([{ prestationTypeId: 12, scope: { fullMouth: true }, steps: [{ stepId: 21, status: "IN_PROGRESS" }] }]);
  });

  it("treatment with prestation: tempId, no condition, prestation references it", () => {
    const o = empty();
    o.upperTeethRight[0].treatments = [{
      name: TreatmentEnum.CARIES, label: "Caries", treatmentType: TreatmentConditionEnum.IN_PROGRESS,
      prestations: [{ prestationTypeId: 3, label: "R", price: 1, isUnique: false, steps: [step] }],
    }];
    const r = buildConsultationInstanceRequest(draft({ odontogram: o })) as any;
    expect(r.request.treatmentInstance).toEqual([{ treatmentId: 5, scope: { tooth: ["T21"] }, tempId: "t0" }]);
    expect(r.request.prestation[0].treatmentInstanceRef).toEqual({ tempId: "t0" });
  });

  it("treatment without prestation keeps its condition and has no tempId", () => {
    const o = empty();
    o.upperTeethRight[1].treatments = [{ name: TreatmentEnum.CORONA, label: "Corona", treatmentType: TreatmentConditionEnum.REQUIRED }];
    const r = buildConsultationInstanceRequest(draft({ odontogram: o })) as any;
    expect(r.request.treatmentInstance).toEqual([{ treatmentId: 7, scope: { tooth: ["T22"] }, treatmentCondition: "REQUIRED" }]);
  });

  it("a unique prestation cannot travel with others", () => {
    const r = buildConsultationInstanceRequest(draft({ standalone: [standalone(true), standalone()] }));
    expect(r).toEqual({ error: "«Consulta» no puede cargarse junto con otras prestaciones." });
  });
});

describe("validateTeeth", () => {
  it("honors maxTooth, same maxillary, whole quadrant and contiguity", () => {
    expect(validateTeeth([11, 12, 13], 2, false)).toContain("hasta 2");
    expect(validateTeeth([11, 41], 3, false)).toContain("mismo maxilar");
    expect(validateTeeth([11, 12, 13, 14, 15, 16, 17, 18], null, false)).toContain("cuadrante");
    expect(validateTeeth([11, 13], null, true)).toContain("contiguos");
    expect(validateTeeth([11, 21], null, true)).toBeNull();
    expect(validateTeeth([16], 1, false)).toBeNull();
  });
});
