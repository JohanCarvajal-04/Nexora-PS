import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { Confirmacion } from './confirmacion';

describe('Confirmacion', () => {
  function abrir(estado: string) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { snapshot: { fragment: 'codigo' } } },
      ],
    });
    const vista = TestBed.createComponent(Confirmacion);
    const servidor = TestBed.inject(HttpTestingController);
    servidor.expectOne('/api/v1/enlaces/consultas').flush({ estado, detalle: '10:00' });
    vista.detectChanges();
    const html = vista.nativeElement as HTMLElement;
    return { vista, servidor, html, botones: () => [...html.querySelectorAll('button')] };
  }

  it('permite rechazar a quien ya confirmó', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const { vista, servidor, html, botones } = abrir('Confirmada');
    expect(botones().map((b) => b.textContent?.trim())).toEqual(['Rechazar cita']);
    botones()[0].click();
    const peticion = servidor.expectOne('/api/v1/enlaces/respuestas');
    expect(peticion.request.body).toEqual({ codigo: 'codigo', decision: 'rechazar' });
    peticion.flush({ estado: 'Cancelada' });
    vista.detectChanges();
    expect(html.textContent).toContain('Cita cancelada');
    expect(botones()).toHaveLength(0);
  });

  it('no ofrece acciones si el enlace ya no sirve', () => {
    expect(abrir('vencido').botones()).toHaveLength(0);
  });
});
