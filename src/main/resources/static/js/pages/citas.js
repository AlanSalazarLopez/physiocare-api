import { api } from '../api.js';
import { esc, fechaCorta, hoyISO, abrirModal, confirmar, toast } from '../ui.js';

const sel = (name, etq, ops, val = '') => `<div class="campo"><label>${etq}<select name="${name}">${ops.map(([v, t]) =>
  `<option value="${esc(v)}" ${String(v) === String(val) ? 'selected' : ''}>${esc(t)}</option>`).join('')}</select></label></div>`;
const inp = (name, etq, type, val = '', extra = '') =>
  `<div class="campo"><label>${etq}<input name="${name}" type="${type}" value="${esc(val)}" ${extra}></label></div>`;

// Diálogo con formulario: guarda y muestra los errores del servidor.
function dialogo(titulo, campos, enviar) {
  const { cuerpo, cerrar } = abrirModal({ titulo, fijo: true, contenido: `<form novalidate>
    <div class="mensaje-error" role="alert" hidden></div>${campos}
    <div class="modal-pie"><button type="button" class="btn btn--secundario" data-no>Cerrar</button>
    <button class="btn">Guardar</button></div></form>` });
  const form = cuerpo.querySelector('form');
  cuerpo.querySelector('[data-no]').onclick = cerrar;
  form.onsubmit = async (e) => {
    e.preventDefault();
    const boton = form.querySelector('.modal-pie .btn:last-child');
    boton.disabled = true;
    try {
      await enviar(Object.fromEntries(new FormData(form)));
      cerrar();
      toast('Guardado');
    } catch (err) {
      const caja = form.querySelector('.mensaje-error');
      caja.textContent = Object.values(err.errores ?? {}).join(' ') || err.message;
      caja.hidden = false;
    } finally { boton.disabled = false; }
  };
}

// Fecha local de mañana en formato AAAA-MM-DD.
const manana = () => {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return d.toLocaleDateString('en-CA');
};

// Abre WhatsApp con el mensaje escrito; la persona solo presiona Enviar.
async function whatsapp(c) {
  const ventana = window.open('', '_blank'); // antes de esperar, para que el navegador no la bloquee
  try {
    const [p, { token }] = await Promise.all([api(`/api/pacientes/${c.idPaciente}`), api(`/api/enlaces-reserva/${c.idCita}`)]);
    if (!/^\d{10}$/.test(p.telefono ?? '')) throw new Error('El paciente no tiene un teléfono de 10 dígitos.');
    const inicio = c.fecha === manana() ? 'te recordamos tu cita de mañana' : 'tu cita quedó registrada';
    const texto = `Hola ${p.nombreCompleto}, ${inicio}: ${fechaCorta(c.fecha)} a las ${c.horaInicio.slice(0, 5)} con ${c.nombreFisioterapeuta}. ` +
      `Para verla o cancelarla: ${location.origin}/reservar.html#${token}`;
    const url = `https://wa.me/52${p.telefono}?text=${encodeURIComponent(texto)}`;
    if (ventana) { ventana.opener = null; ventana.location = url; } else location.href = url;
  } catch (err) {
    ventana?.close();
    toast(err.message, 'error');
  }
}

export async function render(vista, s) {
  if (s.rol === 'PACIENTE') return (await import('./mis-citas.js')).render(vista, s);
  const admin = s.rol === 'ADMIN';
  let citas = [];
  vista.innerHTML = `<div class="barra"><h1>${admin ? 'Citas' : 'Mis citas'}</h1><div class="barra-acciones">
    <button class="btn btn--secundario" data-b="hoy">Hoy</button><button class="btn btn--secundario" data-b="todas">Todas</button>
    ${admin ? '<button class="btn" data-b="nueva">Agendar cita</button>' : ''}</div></div>
    <div class="dos-columnas"><div class="campo"><input id="q" type="search" placeholder="Buscar paciente, motivo o estado..."></div>
    <div class="campo"><input id="f" type="date" aria-label="Filtrar por fecha"></div></div>
    <div class="tarjeta tabla-contenedor"><table class="tabla"><thead><tr><th>Fecha</th><th>Horario</th><th>Paciente</th>
    <th>Fisioterapeuta</th><th>Motivo</th><th>Estado</th><th>Asistencia</th><th>Monto</th><th>Acciones</th></tr></thead>
    <tbody></tbody></table><p class="vacio" hidden></p></div>`;
  const q = vista.querySelector('#q');
  const f = vista.querySelector('#f');
  const tbody = vista.querySelector('tbody');
  const vacio = vista.querySelector('.vacio');

  const boton = (accion, texto, id) => `<button class="btn btn--secundario btn--compacto" data-a="${accion}" data-id="${id}">${texto}</button>`;

  function pintar() {
    const t = q.value.trim().toLowerCase();
    const ver = citas.filter((c) => (!f.value || c.fecha === f.value) &&
      `${c.nombrePaciente} ${c.nombreFisioterapeuta} ${c.motivo} ${c.estado}`.toLowerCase().includes(t));
    vacio.hidden = ver.length > 0;
    vacio.textContent = 'No hay citas que mostrar.';
    tbody.innerHTML = ver.map((c) => {
      const abierta = !['CANCELADA', 'COMPLETADA'].includes(c.estado);
      const cobrable = c.estado !== 'CANCELADA' && c.estadoPago !== 'PAGADO';
      return `<tr><td>${fechaCorta(c.fecha)}</td><td>${esc(c.horaInicio?.slice(0, 5))} - ${esc(c.horaFin?.slice(0, 5))}</td>
        <td>${esc(c.nombrePaciente)}</td><td>${esc(c.nombreFisioterapeuta)}</td><td>${esc(c.motivo || 'Sin registrar')}</td>
        <td>${esc(c.estado)}</td><td>${esc(c.estadoAsistencia || 'PENDIENTE')}</td><td>${c.monto != null ? '$' + Number(c.monto).toFixed(2) : '—'}</td>
        <td class="acciones">${c.estado === 'PENDIENTE' ? boton('confirmar', 'Confirmar', c.idCita) : ''}
        ${cobrable ? boton('cobro', 'Asistencia y pago', c.idCita) : ''}
        ${admin && abierta && c.fecha >= hoyISO() ? boton('whats', c.fecha === manana() ? 'WhatsApp: recordatorio' : 'WhatsApp: confirmación', c.idCita) : ''}
        ${admin && abierta ? boton('mover', 'Modificar', c.idCita) + boton('cancelar', 'Cancelar', c.idCita) : ''}</td></tr>`;
    }).join('');
  }

  async function cargar() {
    try {
      citas = await api(admin ? '/api/citas' : `/api/citas/fisioterapeuta/${s.idFisioterapeuta ?? s.idUsuario}`);
      citas.sort((a, b) => `${a.fecha}${a.horaInicio}`.localeCompare(`${b.fecha}${b.horaInicio}`));
      pintar();
    } catch (err) { toast(err.message, 'error'); }
  }

  async function agendar(c) {
    try {
      const [pacientes, fisios] = await Promise.all([api('/api/pacientes'), api('/api/fisioterapeutas')]);
      if (!fisios.length) return toast('Primero registra un fisioterapeuta.', 'error');
      dialogo(c ? 'Modificar cita' : 'Agendar cita',
        // Al reprogramar, el servidor conserva paciente, fisioterapeuta y motivo.
        (c ? `<p>${esc(c.nombrePaciente)} con ${esc(c.nombreFisioterapeuta)}</p>` :
          sel('idPaciente', 'Paciente *', pacientes.filter((p) => p.activo !== false).map((p) => [p.idPaciente, p.nombreCompleto])) +
          sel('idFisioterapeuta', 'Fisioterapeuta *', fisios.map((x) => [x.idFisioterapeuta, `${x.nombreCompleto} | ${x.especialidad}`]))) +
        inp('fecha', 'Fecha *', 'date', c?.fecha, `min="${hoyISO()}"`) +
        `<div class="dos-columnas">${inp('horaInicio', 'Inicio *', 'time', c?.horaInicio?.slice(0, 5))}${inp('horaFin', 'Fin *', 'time', c?.horaFin?.slice(0, 5))}</div>` +
        (c ? '' : inp('motivo', 'Motivo', 'text')),
        async (d) => {
          const body = c ? { idPaciente: c.idPaciente, idFisioterapeuta: c.idFisioterapeuta, ...d } : d;
          await api(c ? `/api/citas/${c.idCita}/reprogramar` : '/api/citas/agendar', { method: c ? 'PUT' : 'POST', body });
          cargar();
        });
    } catch (err) { toast(err.message, 'error'); }
  }

  function cobro(c) {
    dialogo('Asistencia y pago',
      sel('estadoAsistencia', '¿El paciente asistió?', [['ASISTIO', 'Sí'], ['NO_ASISTIO', 'No']]) +
      inp('monto', 'Monto pagado (si asistió)', 'number', '', 'min="1" step="0.01"') +
      sel('metodoPago', 'Método de pago', [['EFECTIVO', 'Efectivo'], ['TARJETA', 'Tarjeta'], ['TRANSFERENCIA', 'Transferencia']]),
      async (d) => {
        const vino = d.estadoAsistencia === 'ASISTIO';
        if (vino && !(Number(d.monto) > 0)) throw new Error('Escribe un monto válido, por ejemplo 500.');
        // El API exige monto también en asistencia, pero ahí no lo guarda.
        const body = { ...d, monto: vino ? Number(d.monto) : 1 };
        await api(`/api/citas/${c.idCita}/asistencia`, { method: 'PATCH', body });
        if (vino) await api(`/api/citas/${c.idCita}/pago`, { method: 'PATCH', body });
        cargar();
      });
  }

  vista.querySelector('.barra').onclick = (e) => {
    const b = e.target.dataset.b;
    if (b === 'nueva') return agendar();
    if (b) { f.value = b === 'hoy' ? hoyISO() : ''; pintar(); }
  };
  q.oninput = f.oninput = pintar;
  tbody.onclick = async (e) => {
    const { a, id } = e.target.dataset;
    const c = citas.find((x) => String(x.idCita) === id);
    if (!c) return;
    if (a === 'whats') whatsapp(c);
    if (a === 'mover') agendar(c);
    if (a === 'cobro') cobro(c);
    if (a === 'cancelar') dialogo('Cancelar cita', inp('motivo', 'Motivo de cancelación', 'text', '', 'maxlength="255"'),
      async (d) => { await api(`/api/citas/${id}/cancelar`, { method: 'PATCH', body: d }); cargar(); });
    if (a === 'confirmar' && await confirmar({ titulo: 'Confirmar cita', mensaje: `¿Confirmar la cita de ${c.nombrePaciente}?` })) {
      try { await api(`/api/citas/${id}/confirmar`, { method: 'PATCH' }); cargar(); } catch (err) { toast(err.message, 'error'); }
    }
  };
  cargar();
}

export { dialogo, sel, inp };
