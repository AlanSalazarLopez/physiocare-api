import { api } from '../api.js';
import { esc, fechaCorta, hoyISO, toast } from '../ui.js';
import { dialogo, sel, inp } from './citas.js';

const CLINICOS = [['antecedentesPatologicos', 'Antecedentes patológicos'], ['antecedentesNoPatologicos', 'Antecedentes no patológicos'],
  ['motivoConsulta', 'Motivo de consulta'], ['diagnostico', 'Diagnóstico'], ['pronostico', 'Pronóstico']];
const area = (name, etq, val = '') => `<div class="campo"><label>${etq}<textarea name="${name}" rows="3">${esc(val)}</textarea></label></div>`;

export async function render(vista, s) {
  vista.innerHTML = '<h1>Expedientes clínicos</h1><div class="tarjeta">Cargando...</div>';
  const caja = vista.querySelector('.tarjeta');
  try {
    let lista;
    if (s.rol === 'ADMIN') lista = await api('/api/expedientes');
    else { // El fisio no tiene listado propio: sus pacientes salen de sus citas.
      const citas = await api(`/api/citas/fisioterapeuta/${s.idFisioterapeuta ?? s.idUsuario}`);
      lista = [...new Map(citas.map((c) => [c.idPaciente, c])).values()];
    }
    if (!lista.length) { caja.textContent = 'No hay expedientes que mostrar.'; return; }
    caja.innerHTML = lista.map((e) => `<p><button class="btn btn--secundario btn--compacto" data-id="${e.idPaciente}">Abrir</button>
      ${esc(e.nombrePaciente)}</p>`).join('');
    caja.onclick = (ev) => ev.target.dataset.id && detalle(vista, s, ev.target.dataset.id);
  } catch (err) { caja.textContent = err.message; }
}

async function detalle(vista, s, idPaciente) {
  const fisio = s.rol === 'FISIOTERAPEUTA';
  try {
    const x = await api(`/api/expedientes/paciente/${idPaciente}`);
    const [trat, notas] = await Promise.all([
      api(`/api/tratamientos/paciente/${idPaciente}`),
      api(`/api/notas-evolucion/expediente/${x.idExpediente}`, { params: { size: 50, sort: 'fecha,desc' } }),
    ]);
    const recargar = () => detalle(vista, s, idPaciente);
    vista.innerHTML = `<div class="barra"><h1></h1><div class="barra-acciones">
      <button class="btn btn--secundario" data-a="volver">Volver</button></div></div>
      <div class="tarjeta"><h2>Información clínica</h2><dl class="detalle"><dt>Fecha de atención</dt><dd>${fechaCorta(x.fechaAtencion)}</dd>
      ${CLINICOS.map(([k, t]) => `<dt>${t}</dt><dd>${esc(x[k]) || '—'}</dd>`).join('')}</dl>
      <button class="btn" data-a="editar">Editar</button></div>
      <div class="tarjeta"><h2>Tratamientos</h2>${trat.map((t) => `<p><strong>${esc(t.nombreTratamiento)}</strong> · ${esc(t.estado)} ·
      desde ${fechaCorta(t.fechaInicio)} <button class="btn btn--secundario btn--compacto" data-a="trat" data-id="${t.idTratamiento}">Editar</button><br>${esc(t.descripcion)}</p>`).join('') || '<p>Sin tratamientos.</p>'}
      <button class="btn" data-a="trat">Nuevo tratamiento</button></div>
      <div class="tarjeta"><h2>Notas de evolución</h2>${(notas.content ?? []).map((n) => `<p><strong>${fechaCorta(n.fecha)} · ${esc(n.nombreFisioterapeuta)}</strong><br>
      S: ${esc(n.subjetivo)}<br>O: ${esc(n.objetivo)}<br>Plan: ${esc(n.planTratamiento)}</p>`).join('') || '<p>Sin notas.</p>'}
      ${fisio ? '<button class="btn" data-a="nota">Nueva nota</button>' : ''}</div>`;
    vista.querySelector('h1').textContent = x.nombrePaciente;

    // onclick (no addEventListener) para no duplicar eventos al recargar.
    vista.querySelectorAll('[data-a]').forEach((b) => { b.onclick = () => {
      const { a, id } = b.dataset;
      if (a === 'volver') render(vista, s);
      if (a === 'editar') dialogo('Editar expediente',
        inp('fechaAtencion', 'Fecha de atención *', 'date', x.fechaAtencion ?? hoyISO(), `max="${hoyISO()}"`) +
        CLINICOS.map(([k, t]) => area(k, `${t} *`, x[k])).join(''),
        async (d) => { await api(`/api/expedientes/${x.idExpediente}`, { method: 'PUT', body: d }); recargar(); });
      if (a === 'trat') {
        const t = trat.find((y) => String(y.idTratamiento) === id);
        dialogo(t ? 'Editar tratamiento' : 'Nuevo tratamiento',
          inp('nombreTratamiento', 'Nombre *', 'text', t?.nombreTratamiento, 'maxlength="120"') +
          area('descripcion', 'Descripción', t?.descripcion) +
          inp('fechaInicio', 'Inicio *', 'date', t?.fechaInicio ?? hoyISO()) + inp('fechaFin', 'Fin', 'date', t?.fechaFin) +
          sel('estado', 'Estado', ['ACTIVO', 'FINALIZADO', 'SUSPENDIDO'].map((v) => [v, v]), t?.estado),
          async (d) => {
            const body = { ...d, fechaFin: d.fechaFin || null };
            await api(t ? `/api/tratamientos/${id}` : `/api/tratamientos/paciente/${idPaciente}`, { method: t ? 'PUT' : 'POST', body });
            recargar();
          });
      }
      if (a === 'nota') dialogo('Nueva nota',
        area('subjetivo', 'Subjetivo *') + area('objetivo', 'Objetivo *') + area('planTratamiento', 'Plan de tratamiento *'),
        async (d) => { await api('/api/notas-evolucion', { method: 'POST', body: { idExpediente: x.idExpediente, ...d } }); recargar(); });
    }; });
  } catch (err) { toast(err.message, 'error'); }
}
