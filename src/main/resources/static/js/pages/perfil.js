import { api } from '../api.js';
import { esc, fechaCorta } from '../ui.js';
import { dialogo, inp } from './citas.js';

export async function render(vista, s) {
  vista.innerHTML = `<h1>Mi cuenta</h1><div id="datos"></div>
    <div class="tarjeta"><button class="btn">Cambiar contraseña</button></div>`;
  vista.querySelector('.btn').onclick = () => dialogo('Cambiar contraseña',
    inp('contrasenaActual', 'Contraseña actual *', 'password') + inp('nuevaContrasena', 'Nueva contraseña *', 'password') +
    inp('repetir', 'Repite la nueva *', 'password'),
    async ({ repetir, ...d }) => {
      if (repetir !== d.nuevaContrasena) throw new Error('Las contraseñas nuevas no coinciden.');
      await api('/api/usuarios/cambiar-contrasena', { method: 'PATCH', body: d });
    });
  if (s.rol !== 'PACIENTE') return;
  const caja = vista.querySelector('#datos');
  try {
    const p = await api(`/api/pacientes/${s.idPaciente ?? s.idUsuario}`);
    caja.innerHTML = `<div class="tarjeta"><dl class="detalle">${[['Nombre', p.nombreCompleto], ['Nacimiento', fechaCorta(p.fechaNacimiento)],
      ['Teléfono', p.telefono], ['Correo', p.email], ['Dirección', p.direccion]].map(([k, v]) =>
      `<dt>${k}</dt><dd>${esc(v) || '—'}</dd>`).join('')}</dl></div>`;
  } catch (err) { caja.textContent = err.message; }
}
