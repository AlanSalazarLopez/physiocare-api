import { api } from '../api.js';
import { esc, fechaCorta, confirmar, toast } from '../ui.js';

export async function render(vista, s) {
  vista.innerHTML = '<h1>Mis citas</h1><div class="tarjeta">Cargando...</div>';
  const caja = vista.querySelector('.tarjeta');
  async function cargar() {
    try {
      const citas = await api(`/api/citas/paciente/${s.idPaciente ?? s.idUsuario}`);
      caja.innerHTML = citas.map((c) => `<p><strong>${fechaCorta(c.fecha)} ${esc(c.horaInicio?.slice(0, 5))}</strong> con
        ${esc(c.nombreFisioterapeuta)} · ${esc(c.estado)} ${['PENDIENTE', 'CONFIRMADA'].includes(c.estado) ?
        `<button class="btn btn--secundario btn--compacto" data-id="${c.idCita}">Cancelar</button>` : ''}</p>`).join('') || 'No tienes citas.';
    } catch (err) { caja.textContent = err.message; }
  }
  caja.onclick = async (e) => {
    const id = e.target.dataset.id;
    if (!id || !await confirmar({ titulo: 'Cancelar cita', mensaje: '¿Seguro que quieres cancelarla?' })) return;
    try { await api(`/api/citas/${id}/cancelar`, { method: 'PATCH' }); cargar(); } catch (err) { toast(err.message, 'error'); }
  };
  cargar();
}
