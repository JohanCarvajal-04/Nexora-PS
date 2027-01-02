import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Panel } from './panel';
import { ALERTAS } from '../../../features/alertas/alertas';
import { Sesion } from '../../../core/sesion';
describe('Consulta de alertas', () => {
  function preparar() {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { data: { titulo: 'Alertas', recurso: 'alertas', vista: ALERTAS } },
          },
        },
        { provide: Sesion, useValue: { rol: () => 'Médico' } },
      ],
    });
    const vista = TestBed.createComponent(Panel);
    vista.detectChanges();
    return {
      vista,
      html: vista.nativeElement as HTMLElement,
      peticion: TestBed.inject(HttpTestingController).expectOne('/api/v1/alertas'),
    };
  }
  it('distingue carga y vacío, sin botón de alta', () => {
    const { vista, html, peticion } = preparar();
    expect(html.textContent).toContain('Cargando');
    expect(html.textContent).not.toContain('Nuev');
    peticion.flush([]);
    vista.detectChanges();
    expect(html.textContent).toContain('No hay resultados');
  });
  it('oculta los detalles técnicos', () => {
    const { vista, html, peticion } = preparar();
    peticion.flush('traza privada', { status: 500, statusText: 'Fallo' });
    vista.detectChanges();
    expect(html.textContent).toContain('Reintentar');
    expect(html.textContent).not.toContain('traza privada');
  });
});
