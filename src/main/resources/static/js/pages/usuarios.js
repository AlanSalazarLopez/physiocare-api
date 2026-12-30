import { api, sesion } from '../api.js';
import { esc, confirmar, toast } from '../ui.js';
import { dialogo, inp } from './citas.js';

const clave = () => inp('contrasena', 'Contraseña *', 'password', '', 'autocomplete="new-password"') +
  '<p>Mínimo 8 caracteres con mayúscula, minúscula, número y símbolo.</p>';

export async function render(vista, s) {
  vista.innerHTML = `<div class="barra"><h1>Usuarios</h1><div class="barra-acciones">
    <button class="btn" data-n="fisio">Nuevo fisioterapeuta</button><button class="btn btn--secundario" data-n="admin">Nuevo administrador</button></div></div>
    <div class="tarjeta tabla-contenedor"><table class="tabla"><thead><tr><th>Usuario</th><th>Rol</th><th>Estado</th><th>Acciones</th></tr></thead><tbody></tbody></table></div>`;
  const tbody = vista.querySelector('tbody');

  async function cargar() {
    try {
      const lista = await api('/api/usuarios');
      tbody.innerHTML = lista.map((u) => `<tr><td>${esc(u.nombreUsuario)}</td><td>${esc(u.rol)}</td><td>${esc(u.estado)}</td>
        <td>${u.nombreUsuario === sesion.get().nombreUsuario ? 'Tu cuenta' : `<button class="btn btn--secundario btn--compacto"
        data-id="${u.idUsuario}" data-e="${u.estado === 'ACTIVO' ? 'INACTIVO' : 'ACTIVO'}">${u.estado === 'ACTIVO' ? 'Desactivar' : 'Activar'}</button>`}</td></tr>`).join('');
    } catch (err) { toast(err.message, 'error'); }
  }
  const crear = (ruta) => async (d) => { await api(ruta, { method: 'POST', body: d }); cargar(); };

  vista.querySelector('.barra').onclick = (e) => {
    const n = e.target.dataset.n;
    if (n === 'fisio') dialogo('Nuevo fisioterapeuta', inp('nombreUsuario', 'Usuario *', 'text') + clave() +
      inp('nombreCompleto', 'Nombre completo *', 'text') + inp('especialidad', 'Especialidad *', 'text') +
      inp('telefono', 'Teléfono (10 dígitos)', 'tel') + inp('correo', 'Correo *', 'email'), crear('/api/fisioterapeutas'));
    if (n === 'admin') dialogo('Nuevo administrador', inp('nombreUsuario', 'Usuario *', 'text') + clave() +
      inp('nombreAdmin', 'Nombre *', 'text'), crear('/api/admin'));
  };
  tbody.onclick = async (e) => {
    const { id, e: estado } = e.target.dataset;
    if (!id || !await confirmar({ titulo: 'Cambiar estado', mensaje: `El usuario quedará ${estado}.` })) return;
    try { await api(`/api/usuarios/${id}/estado?nuevoEstado=${estado}`, { method: 'PATCH' }); cargar(); }
    catch (err) { toast(err.message, 'error'); }
  };
  cargar();
}
