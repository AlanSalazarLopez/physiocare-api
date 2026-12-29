import { api } from '../api.js';
import { esc, fechaCorta, hoyISO } from '../ui.js';

export async function render(vista, s) {
  vista.innerHTML = '<h1></h1><div id="panel"></div>';
  vista.querySelector('h1').textContent = `Hola, ${s.nombre ?? s.nombreUsuario}`;
  const caja = vista.querySelector('#panel');
  const id = s.idPaciente ?? s.idFisioterapeuta ?? s.idUsuario;
  const ruta = { ADMIN: '/api/citas', FISIOTERAPEUTA: `/api/citas/fisioterapeuta/${id}`, PACIENTE: `/api/citas/paciente/${id}` }[s.rol];
  try {
    const citas = (await api(ruta)).filter((c) => c.estado !== 'CANCELADA')
      .sort((a, b) => `${a.fecha}${a.horaInicio}`.localeCompare(`${b.fecha}${b.horaInicio}`));
    const hoy = hoyISO();
    const proximas = citas.filter((c) => c.fecha >= hoy && c.estado !== 'COMPLETADA');
    const datos = [['Citas hoy', citas.filter((c) => c.fecha === hoy).length], ['Próximas', proximas.length]];
    if (s.rol === 'ADMIN') {
      const mes = citas.filter((c) => c.estadoPago === 'PAGADO' && c.fechaPago?.startsWith(hoy.slice(0, 7)));
      datos.push(['Cobrado este mes', `$${mes.reduce((t, c) => t + Number(c.monto), 0).toFixed(2)}`]);
    }
    caja.innerHTML = datos.map(([k, v]) => `<div class="tarjeta"><p>${k}</p><h2>${v}</h2></div>`).join('') +
      `<div class="tarjeta"><h2>Siguientes citas</h2>${proximas.slice(0, 5).map((c) =>
        `<p>${fechaCorta(c.fecha)} ${esc(c.horaInicio?.slice(0, 5))} · ${esc(c.nombrePaciente)} con ${esc(c.nombreFisioterapeuta)}</p>`).join('') || '<p>No hay citas próximas.</p>'}</div>`;
  } catch (err) { caja.textContent = err.message; }
}
