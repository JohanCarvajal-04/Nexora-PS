import { provisional } from './app.routes';
import { MENU } from './core/menu';
import { Panel } from './shared/components/panel/panel';
import { Pendiente } from './features/pendiente/pendiente';

describe('Rutas de los módulos sin API', () => {
  const sinApi = MENU.filter((o) => !o.lista);

  it('son agenda, alertas, excepciones y reportes', () => {
    expect(sinApi.map((o) => o.ruta)).toEqual(['agenda', 'alertas', 'excepciones', 'reportes']);
  });

  it('se muestran en construcción fuera de desarrollo', async () => {
    for (const o of sinApi) {
      const ruta = provisional(o, false);
      expect(await ruta.loadComponent!()).toBe(Pendiente);
      expect(ruta.canDeactivate).toBeUndefined();
    }
    expect(await provisional(sinApi[0], true).loadComponent!()).toBe(Panel);
  });
});
