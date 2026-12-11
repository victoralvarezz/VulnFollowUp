import { Component, inject } from '@angular/core';
import { ThemeService } from './core/theme.service';
import { IonApp, IonRouterOutlet } from '@ionic/angular/standalone';

@Component({
  selector: 'app-root', standalone: true, imports: [IonApp, IonRouterOutlet],
  template: `<ion-app><ion-router-outlet /></ion-app>`,
})
export class AppComponent {
  private theme = inject(ThemeService);   // aplica el modo claro/oscuro desde la primera pantalla (también en el login)
}
