import { api, sesion, ApiError } from '../api.js';

export function renderLogin(raiz) {
  raiz.innerHTML = `
    <main class="login">
      <section class="tarjeta">
        <img class="logo" src="/img/logo-alfiari.png" alt="Alfiari Fisioterapia"
             onerror="this.replaceWith(Object.assign(document.createElement('div'),{className:'marca',textContent:'ALFIARI'}))">
        <h1 style="text-align:center">Iniciar sesión</h1>
        <form id="form-login" novalidate>
          <div id="error" class="mensaje-error" role="alert" hidden></div>
          <div class="campo">
            <label for="usuario">Usuario</label>
            <input id="usuario" name="usuario" autocomplete="username" placeholder="Usuario" autofocus>
          </div>
          <div class="campo">
            <label for="contrasena">Contraseña</label>
            <input id="contrasena" name="contrasena" type="password" autocomplete="current-password" placeholder="Contraseña">
          </div>
          <button class="btn" type="submit" style="width:100%">Ingresar</button>
        </form>
      </section>
    </main>`;

  const form = raiz.querySelector('#form-login');
  const caja = raiz.querySelector('#error');
  const boton = form.querySelector('button');

  const mostrarError = (texto) => { caja.textContent = texto; caja.hidden = false; };

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    caja.hidden = true;

    const nombreUsuario = form.usuario.value.trim();
    const contrasena = form.contrasena.value;
    if (!nombreUsuario || !contrasena) {
      return mostrarError('Ingresa el usuario y la contraseña.');
    }

    boton.disabled = true;
    try {
      // #1 POST /api/auth/login → {token, tipoToken, idUsuario, nombreUsuario, rol, nombre, idPaciente|idFisioterapeuta}
      const datos = await api('/api/auth/login', {
        method: 'POST',
        body: { nombreUsuario, contrasena },
        auth: false,
      });
      sesion.set(datos);
      location.hash = '#/inicio';
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        mostrarError('Los datos son incorrectos o la cuenta está inactiva.');
      } else {
        mostrarError(err.message);
      }
    } finally {
      boton.disabled = false;
    }
  });
}
