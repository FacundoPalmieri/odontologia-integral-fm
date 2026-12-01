import { Component, inject, signal } from "@angular/core";
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from "@angular/forms";
import { PermissionService } from "../../../services/permission.service";
import { ActionService } from "../../../services/action.service";
import { RoleService } from "../../../services/role.service";
import { ApiResponseInterface } from "../../../../../shared/interfaces/api-response.interface";
import { RoleInterface } from "../../../data/interfaces/role.interface";
import { ActionInterface, PermissionInterface } from "../../../data/interfaces/permission.interface";
import { DIALOG_DATA } from "@/shared/services/dialog.service";
import { ZardDialogRef } from "@/shared/components/dialog/dialog-ref";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { DialogCloseDirective } from "@/shared/directives/dialog-close.directive";
import { ZardFieldImports } from "@/shared/components/field/field.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardInputComponent } from "@/shared/components/input/input.component";
import { ZardSelectImports } from "@/shared/components/select/select.imports";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideCircleX, lucidePlus, lucideShieldUser } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCircleX, lucidePlus, lucideShieldUser })],
  selector: "app-role-edit-dialog",
  templateUrl: "./role-edit-dialog.component.html",
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DialogCloseDirective,
    ...ZardSelectImports,
    NgIcon,
    ...ZardTooltipImports,
    ZardInputComponent,
    ...ZardFieldImports,
    ZardButtonComponent,
  ],
})
export class RoleEditDialogComponent {
  dialogRef = inject(ZardDialogRef<RoleEditDialogComponent>);
  permissionService = inject(PermissionService);
  actionService = inject(ActionService);
  roleService = inject(RoleService);

  roleForm: FormGroup = new FormGroup({});
  data: { role: RoleInterface };
  permissions = signal<PermissionInterface[]>([]);
  actions = signal<ActionInterface[]>([]);

  constructor() {
    this.data = inject(DIALOG_DATA);
    this._loadData();
    this._loadForm();
    this._populatePermissionsList();
  }

  comparePermissions(
    permission1: PermissionInterface,
    permission2: PermissionInterface,
  ): boolean {
    return permission1 && permission2 && permission1.id === permission2.id;
  }

  private _loadForm() {
    this.roleForm = new FormGroup({
      id: new FormControl<number>({ value: this.data.role.id, disabled: true }),
      name: new FormControl<string>({ value: this.data.role.name, disabled: true }),
      label: new FormControl<string>({ value: this.data.role.label, disabled: true }),
      permissionsList: new FormArray([]),
    });
  }

  get permissionsList(): FormArray {
    return this.roleForm.get("permissionsList") as FormArray;
  }

  addPermission() {
    this.permissionsList.push(
      new FormGroup({
        permission: new FormControl<PermissionInterface | null>(null, [
          Validators.required,
        ]),
        actions: new FormControl<ActionInterface[]>([], [Validators.required]),
      }),
    );
  }

  removePermission(index: number) {
    this.permissionsList.removeAt(index);
  }

  compare = (
    item1: ActionInterface | PermissionInterface | null,
    item2: ActionInterface | PermissionInterface | null,
  ): boolean => {
    return item1 && item2 ? item1.id === item2.id : item1 === item2;
  };

  save() {
    const role: RoleInterface = {
      id: this.roleForm.getRawValue().id,
      name: this.roleForm.getRawValue().name,
      label: this.roleForm.getRawValue().label,
      permissionsList: this.permissionsList.value.map((perm: any) => ({
        id: perm.permission.id,
        name: perm.permission.name,
        label: perm.permission.label,
        actions: perm.actions.map((action: ActionInterface) => action),
      })),
    };

    this.dialogRef.close(role);
  }

  private _loadData() {
    this.permissionService
      .getAll()
      .subscribe((response: ApiResponseInterface<PermissionInterface[]>) => {
        this.permissions.set(response.data);
      });

    this.actionService
      .getAll()
      .subscribe((response: ApiResponseInterface<ActionInterface[]>) => {
        this.actions.set(response.data);
      });
  }

  private _populatePermissionsList() {
    this.permissionsList.clear();

    if (
      this.data.role.permissionsList &&
      Array.isArray(this.data.role.permissionsList)
    ) {
      this.data.role.permissionsList.forEach((perm: PermissionInterface) => {
        this.permissionsList.push(
          new FormGroup({
            permission: new FormControl<PermissionInterface | null>(perm, [
              Validators.required,
            ]),
            actions: new FormControl<ActionInterface[]>(
              perm.actions ? perm.actions.map((a: any) => a) : [],
              [Validators.required],
            ),
          }),
        );
      });
    }
  }
}
