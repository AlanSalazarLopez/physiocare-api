import { api, ApiError } from '../api.js';
import { esc, fechaCorta, hoyISO, abrirModal, confirmar, toast } from '../ui.js';

// API: #6 crear, #7 listar, #8 ver, #9 desactivar, #37 editar (secciones 3 y 7.2/7.3 de la guía)
const MEDIOS = {
  LLAMADA: 'Llamada telefónica',
  WHATSAPP: 'WhatsApp',
  MENSAJE: 'Mensaje de texto',
  EMAIL: 'Correo electrónico',
};

// Tolerante con el nombre del id hasta confirmar la respuesta real de #7.
const norm = (p) => ({
  id: p.idPaciente ?? p.idUsuario ?? p.id,
  nombreCompleto: p.nombreCompleto ?? p.nombre ?? '',
  fechaNacimiento: p.fechaNacimiento ?? '',
  telefono: p.telefono ?? '',
  email: p.email ?? '',
  medioContacto: p.medioContacto ?? '',
  direccion: p.direccion ?? '',
  contactoEmergencia: p.contactoEmergencia ?? '',
  inactivo: p.estado === 'INACTIVO' || p.activo === false,
});

export function render(vista) {
  let pacientes = [];

  vista.innerHTML = `
    <div class="barra">
      <h1>Pacientes</h1>
      <div class="barra-acciones">
        <button class="btn btn--secundario" id="actualizar" type="button">Actualizar lista</button>
        <button class="btn" id="nuevo" type="button">Nuevo paciente</button>
      </div>
    </div>
    <div class="campo">
      <input id="buscar" type="search" placeholder="Buscar paciente por nombre o teléfono..." aria-label="Buscar paciente">
    </div>
    <div class="tarjeta tabla-contenedor">
      <table class="tabla">
        <thead><tr>
          <th>ID</th><th>Nombre completo</th><th>Fecha de nacimiento</th>
          <th>Teléfono</th><th>Medio de contacto preferido</th><th>Acciones</th>
        </tr></thead>
        <tbody id="filas"></tbody>
      </table>
      <p id="vacio" class="vacio" hidden></p>
    </div>`;

  const filas = vista.querySelector('#filas');
  const vacio = vista.querySelector('#vacio');
  const buscar = vista.querySelector('#buscar');

  function aviso(texto) {
    filas.innerHTML = '';
    vacio.textContent = texto;
    vacio.hidden = !texto;
  }

  function pintar() {
    const q = buscar.value.trim().toLowerCase();
    const qDigitos = q.replace(/\D/g, '');
    const visibles = pacientes.filter((p) =>
      !q ||
      p.nombreCompleto.toLowerCase().includes(q) ||
      (qDigitos && p.telefono.replace(/\D/g, '').includes(qDigitos)));

    if (!visibles.length) {
      aviso(pacientes.length ? 'Ningún paciente coincide con la búsqueda.' : 'Aún no hay pacientes registrados.');
      return;
    }
    vacio.hidden = true;
    filas.innerHTML = visibles.map((p) => `
      <tr class="${p.inactivo ? 'fila-inactiva' : ''}">
        <td>${esc(p.id)}</td>
        <td>${esc(p.nombreCompleto)}${p.inactivo ? ' <span class="etiqueta">Inactivo</span>' : ''}</td>
        <td>${fechaCorta(p.fechaNacimiento)}</td>
        <td>${esc(p.telefono) || '—'}</td>
        <td>${esc(MEDIOS[p.medioContacto] ?? (p.medioContacto || '—'))}</td>
        <td class="acciones">
          <button class="btn btn--secundario btn--compacto" data-accion="ver" data-id="${esc(p.id)}">Ver</button>
          <button class="btn btn--secundario btn--compacto" data-accion="editar" data-id="${esc(p.id)}">Editar</button>
          <button class="btn btn--peligro btn--compacto" data-accion="desactivar" data-id="${esc(p.id)}" ${p.inactivo ? 'disabled' : ''}>Desactivar</button>
        </td>
      </tr>`).join('');
  }

  async function cargar() {
    aviso('Cargando pacientes...');
    try {
      const datos = await api('/api/pacientes'); // #7
      const lista = Array.isArray(datos) ? datos : (datos?.content ?? []);
      pacientes = lista.map(norm);
      pintar();
    } catch (err) {
      aviso(err.message);
    }
  }

  // ---------- Ver ----------
  async function ver(id) {
    try {
      const p = norm(await api(`/api/pacientes/${id}`)); // #8
      const dato = (etq, val) => `<dt>${etq}</dt><dd>${esc(val) || '—'}</dd>`;
      const { cuerpo, cerrar } = abrirModal({
        titulo: 'Detalle del paciente',
        contenido: `
          <dl class="detalle">
            ${dato('ID', p.id)}
            ${dato('Nombre completo', p.nombreCompleto)}
            ${dato('Fecha de nacimiento', p.fechaNacimiento ? fechaCorta(p.fechaNacimiento) : '')}
            ${dato('Teléfono', p.telefono)}
            ${dato('Correo electrónico', p.email)}
            ${dato('Medio de contacto preferido', MEDIOS[p.medioContacto] ?? p.medioContacto)}
            ${dato('Dirección', p.direccion)}
            ${dato('Contacto de emergencia', p.contactoEmergencia)}
          </dl>
          <div class="modal-pie"><button type="button" class="btn" data-cerrar>Cerrar</button></div>`,
      });
      cuerpo.querySelector('[data-cerrar]').addEventListener('click', cerrar);
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  // ---------- Formulario (crear y editar) ----------
  function formulario(p) {
    const editando = Boolean(p);
    const v = p ?? norm({});
    const campo = (id, etiqueta, valor, extra = '') => `
      <div class="campo" data-campo="${id}">
        <label for="f-${id}">${etiqueta}</label>
        <input id="f-${id}" name="${id}" value="${esc(valor)}" ${extra}>
        <span class="error-campo" hidden></span>
      </div>`;

    const { cuerpo, cerrar } = abrirModal({
      titulo: editando ? 'Editar paciente' : 'Nuevo paciente',
      contenido: `
        <form novalidate>
          <div class="mensaje-error" role="alert" hidden></div>
          ${campo('nombreCompleto', 'Nombre completo *', v.nombreCompleto, 'placeholder="Ej. María Fernanda López" autocomplete="off"')}
          <div class="dos-columnas">
            ${campo('fechaNacimiento', 'Fecha de nacimiento *', v.fechaNacimiento, `type="date" max="${hoyISO()}"`)}
            ${campo('telefono', 'Número de teléfono *', v.telefono, 'placeholder="Ej. 55 1234 5678" inputmode="tel"')}
          </div>
          <div class="campo" data-campo="medioContacto">
            <label for="f-medioContacto">Medio de contacto preferido *</label>
            <select id="f-medioContacto" name="medioContacto">
              <option value="">Selecciona una opción</option>
              ${Object.entries(MEDIOS).map(([k, t]) =>
                `<option value="${k}" ${v.medioContacto === k ? 'selected' : ''}>${t}</option>`).join('')}
            </select>
            <span class="error-campo" hidden></span>
          </div>
          ${campo('email', 'Correo electrónico', v.email, 'type="email" placeholder="paciente@correo.com"')}
          ${campo('direccion', 'Dirección', v.direccion)}
          ${campo('contactoEmergencia', 'Contacto de emergencia', v.contactoEmergencia)}
          <div class="modal-pie">
            <button type="button" class="btn btn--secundario" data-cancelar>Cancelar</button>
            <button type="submit" class="btn">Guardar paciente</button>
          </div>
        </form>`,
    });

    const form = cuerpo.querySelector('form');
    const caja = form.querySelector('.mensaje-error');
    cuerpo.querySelector('[data-cancelar]').addEventListener('click', cerrar);

    function limpiar() {
      caja.hidden = true;
      form.querySelectorAll('.campo').forEach((c) => {
        c.classList.remove('campo--error');
        c.querySelector('.error-campo').hidden = true;
      });
    }

    function mostrar(errores, general) {
      let sinCampo = general;
      for (const [nombre, texto] of Object.entries(errores)) {
        const c = form.querySelector(`[data-campo="${nombre}"]`);
        if (!c) { sinCampo = sinCampo || texto; continue; }
        c.classList.add('campo--error');
        const s = c.querySelector('.error-campo');
        s.textContent = texto;
        s.hidden = false;
      }
      if (sinCampo) { caja.textContent = sinCampo; caja.hidden = false; }
    }

    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      limpiar();
      const d = Object.fromEntries(new FormData(form).entries());
      const nombre = d.nombreCompleto.trim();
      const telefono = d.telefono.replace(/[\s-]/g, '');
      const errores = {};

      if (!nombre) errores.nombreCompleto = 'Campo obligatorio.';
      else if (!/^[A-Za-zÁÉÍÓÚáéíóúÑñÜü ]+$/.test(nombre)) errores.nombreCompleto = 'El nombre completo solo debe contener letras.';
      if (!d.fechaNacimiento) errores.fechaNacimiento = 'Campo obligatorio.';
      else if (d.fechaNacimiento > hoyISO()) errores.fechaNacimiento = 'La fecha de nacimiento no puede ser futura.';
      if (!telefono) errores.telefono = 'Campo obligatorio.';
      else if (!/^\d{10}$/.test(telefono)) errores.telefono = 'El teléfono debe contener 10 números.';
      if (!d.medioContacto) errores.medioContacto = 'Campo obligatorio.';

      if (Object.keys(errores).length) {
        const faltan = Object.values(errores).includes('Campo obligatorio.');
        return mostrar(errores, faltan ? 'Completa todos los campos obligatorios.' : 'Revisa los datos marcados.');
      }

      const body = {
        nombreCompleto: nombre,
        fechaNacimiento: d.fechaNacimiento,
        telefono,
        email: d.email.trim() || null,
        medioContacto: d.medioContacto,
        direccion: d.direccion.trim() || null,
        contactoEmergencia: d.contactoEmergencia.trim() || null,
      };

      const guardar = form.querySelector('[type="submit"]');
      guardar.disabled = true;
      try {
        if (editando) {
          await api(`/api/pacientes/${p.id}`, { method: 'PUT', body }); // #37
          cerrar();
          toast('Paciente actualizado');
        } else {
          const r = await api('/api/pacientes', { method: 'POST', body }); // #6
          cerrar();
          credenciales(r);
        }
        cargar();
      } catch (err) {
        if (err instanceof ApiError && Object.keys(err.errores).length) mostrar(err.errores, err.message);
        else mostrar({}, err.message);
      } finally {
        guardar.disabled = false;
      }
    });
  }

  // El API genera usuario y contraseña temporal: se muestran una sola vez.
  function credenciales(r) {
    const { cuerpo, cerrar } = abrirModal({
            titulo: 'Paciente registrado',
      fijo: true,
      contenido: `
        <p class="msg"></p>
        <div class="credencial">
          <div><span>Usuario</span><strong data-usuario></strong></div>
          <div><span>Contraseña temporal</span><strong data-clave></strong></div>
        </div>
        <p class="nota">Anótalos ahora: la contraseña temporal no se vuelve a mostrar.</p>
        <div class="modal-pie">
          <button type="button" class="btn btn--secundario" data-copiar>Copiar datos</button>
          <button type="button" class="btn" data-cerrar>Listo</button>
        </div>`,
    });
    cuerpo.querySelector('.msg').textContent = `El paciente fue registrado correctamente con el ID ${r.idPaciente}.`;
    cuerpo.querySelector('[data-usuario]').textContent = r.nombreUsuarioGenerado;
    cuerpo.querySelector('[data-clave]').textContent = r.contrasenaTemporal;
    cuerpo.querySelector('[data-cerrar]').addEventListener('click', cerrar);
    cuerpo.querySelector('[data-copiar]').addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(`Usuario: ${r.nombreUsuarioGenerado}\nContraseña temporal: ${r.contrasenaTemporal}`);
        toast('Datos copiados');
      } catch {
        toast('No se pudo copiar. Anótalos a mano.', 'error');
      }
    });
  }

  // ---------- Desactivar (baja lógica, #9) ----------
  async function desactivar(id) {
    const p = pacientes.find((x) => String(x.id) === String(id));
    const ok = await confirmar({
      titulo: 'Desactivar paciente',
      mensaje: `${p?.nombreCompleto ?? 'El paciente'} no se borra: se desactiva y ya no podrá iniciar sesión. ¿Deseas continuar?`,
      textoConfirmar: 'Desactivar',
      peligro: true,
    });
    if (!ok) return;
    try {
      await api(`/api/pacientes/${id}/desactivar`, { method: 'PATCH' });
      toast('Paciente desactivado');
      cargar();
    } catch (err) {
      toast(`No se pudo desactivar. ${err.message}`, 'error');
    }
  }

  // ---------- Eventos ----------
  vista.querySelector('#actualizar').addEventListener('click', cargar);
  vista.querySelector('#nuevo').addEventListener('click', () => formulario(null));
  buscar.addEventListener('input', pintar);
  filas.addEventListener('click', async (e) => {
    const b = e.target.closest('button[data-accion]');
    if (!b) return;
    const { accion, id } = b.dataset;
    if (accion === 'ver') ver(id);
    if (accion === 'desactivar') desactivar(id);
    if (accion === 'editar') {
      try {
        formulario(norm(await api(`/api/pacientes/${id}`))); // precarga con #8
      } catch (err) {
        toast(err.message, 'error');
      }
    }
  });

  cargar();
}
