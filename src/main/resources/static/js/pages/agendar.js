import { api } from '../api.js';
import { esc, hoyISO, toast } from '../ui.js';
import { dialogo, sel, inp } from './citas.js';

export async function render(vista, s) {
  vista.innerHTML = '<h1>Agendar cita</h1><div class="tarjeta"><button class="btn">Elegir fecha y hora</button></div>';
  vista.querySelector('.btn').onclick = async () => {
    try {
      const fisios = await api('/api/fisioterapeutas');
      if (!fisios.length) return toast('Aún no hay fisioterapeutas disponibles.', 'error');
      dialogo('Agendar cita',
        sel('idFisioterapeuta', 'Fisioterapeuta *', fisios.map((f) => [f.idFisioterapeuta, `${f.nombreCompleto} | ${f.especialidad}`])) +
        inp('fecha', 'Fecha *', 'date', '', `min="${hoyISO()}"`) + inp('horaInicio', 'Inicio *', 'time') +
        inp('horaFin', 'Fin *', 'time') + inp('motivo', 'Motivo', 'text'),
        async (d) => {
          await api('/api/citas/agendar', { method: 'POST', body: { idPaciente: s.idPaciente ?? s.idUsuario, ...d } });
          location.hash = '#/citas';
        });
    } catch (err) { toast(err.message, 'error'); }
  };
}
