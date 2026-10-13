import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { TabBar } from '../../shared/layout/tab-bar';

/** Marco de las pantallas privadas: la pantalla de cada ruta + la barra inferior común. */
@Component({
  selector: 'app-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, TabBar],
  template: `
    <router-outlet />
    <app-tab-bar />
  `,
})
export class Shell {}
