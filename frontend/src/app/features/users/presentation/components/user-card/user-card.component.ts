import { ZardAvatarComponent } from "@/shared/components/avatar/avatar.component";
import { ChangeDetectionStrategy, Component, input, output } from "@angular/core";
import { UserDto } from "../../../data/dtos/user.dto";
import { ZardButtonComponent } from "@/shared/components/button/button.component";
import { ZardCardImports } from "@/shared/components/card/card.imports";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { ZardSeparatorComponent } from "@/shared/components/separator/separator.component";
import { ZardTooltipImports } from "@/shared/components/tooltip/tooltip.imports";
import { lucideCircleCheck, lucideCircleX, lucideIdCard, lucideMail, lucidePencil } from "@ng-icons/lucide";

@Component({
  viewProviders: [provideIcons({ lucideCircleCheck, lucideCircleX, lucideIdCard, lucideMail, lucidePencil })],
  selector: "app-user-card",
  standalone: true,
  imports: [
    ZardAvatarComponent,
    ...ZardCardImports,
    NgIcon,
    ...ZardTooltipImports,
    ZardSeparatorComponent,
    ZardButtonComponent,
  ],
  templateUrl: "./user-card.component.html",
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class UserCardComponent {
  initials = () => ((this.user().person.firstName?.[0] ?? "") + (this.user().person.lastName?.[0] ?? "")).toUpperCase();

  readonly user = input.required<UserDto>();
  readonly editUser = output<UserDto>();
}
