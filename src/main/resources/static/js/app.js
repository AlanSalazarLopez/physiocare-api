import { sesion } from './api.js';
import { renderLogin } from './pages/login.js';

// Menú por rol (sección 5 de la guía): [ruta, texto]
const MENUS = {
  ADMIN: [
    ['inicio', 'Inicio'],
    ['pacientes', 'Pacientes'],
    ['citas', 'Citas'],
    ['expedientes', 'Expedientes clínicos'],
    ['usuarios', 'Usuarios'], ['perfil', 'Mi cuenta'],
  ],
  FISIOTERAPEUTA: [
    ['inicio', 'Inicio'],
    ['citas', 'Mis citas'],
    ['expedientes', 'Expedientes clínicos'],
    ['tratamientos', 'Tratamientos'],
    ['notas', 'Notas de evolución'], ['perfil', 'Mi cuenta'],
  ],
  PACIENTE: [
    ['inicio', 'Inicio'],
    ['agendar', 'Agendar cita'],
    ['citas', 'Mis citas'],
    ['perfil', 'Mi perfil'],
  ],
};

// Páginas construidas. Cada módulo exporta render(vista, sesion).
// Las que no estén aquí muestran un marcador "en construcción".
const PAGINAS = {
  inicio: (vista, s) => {
    vista.innerHTML = '<h1></h1><p>Elige una opción del menú para comenzar.</p>';
    vista.querySelector('h1').textContent = `Hola, ${s.nombre ?? s.nombreUsuario}`;
  },
};

const app = document.getElementById('app');

function dibujarShell(s, rutaActual) {
  const menu = MENUS[s.rol] ?? [['inicio', 'Inicio']];
  app.innerHTML = `
    <div class="shell">
      <nav class="menu" aria-label="Principal">
        <img class="logo" src="/img/logo-alfiari.png" alt="Alfiari Fisioterapia" onerror="this.remove()">
        ${menu.map(([ruta, texto]) =>
          `<a href="#/${ruta}" ${ruta === rutaActual ? 'aria-current="page"' : ''}>${texto}</a>`).join('')}
        <div class="usuario"><strong></strong><span></span></div>
        <button id="salir" type="button">Cerrar sesión</button>
      </nav>
      <main class="vista" id="vista"></main>
    </div>`;
  app.querySelector('.usuario strong').textContent = s.nombre ?? s.nombreUsuario;
  app.querySelector('.usuario span').textContent = s.rol;
  app.querySelector('#salir').addEventListener('click', () => {
    sesion.clear();
    location.hash = '#/login';
  });
  return app.querySelector('#vista');
}

const rutaActual = () => location.hash.replace(/^#\//, '').split('?')[0];

async function navegar() {
  const ruta = rutaActual();
  const s = sesion.get();
  document.querySelectorAll('.modal-fondo').forEach((m) => m.remove());

  if (!s) {
    if (ruta !== 'login') { location.hash = '#/login'; return; }
    renderLogin(app);
    return;
  }
  if (ruta === '' || ruta === 'login') { location.hash = '#/inicio'; return; }

  // Ruta fuera del menú del rol: volver al inicio (el servidor igual responde 403).
  const permitida = (MENUS[s.rol] ?? []).some(([r]) => r === ruta);
  if (!permitida) { location.hash = '#/inicio'; return; }

  const vista = dibujarShell(s, ruta);
  const titulo = (MENUS[s.rol].find(([r]) => r === ruta) ?? [])[1] ?? '';

  if (PAGINAS[ruta]) { PAGINAS[ruta](vista, s); return; }

  // Cada pantalla es js/pages/<ruta>.js y exporta render(vista, sesion).
  let modulo = null;
  try {
    modulo = await import(`./pages/${ruta}.js`);
  } catch (err) {
    console.error(err);
    modulo = null; // aún no existe: se muestra el marcador
  }
  if (rutaActual() !== ruta) return; // la persona ya navegó a otra parte
  if (modulo?.render) {
    modulo.render(vista, s);
  } else {
    vista.innerHTML = '<h1></h1><p>Esta pantalla está en construcción.</p>';
    vista.querySelector('h1').textContent = titulo;
  }
}

window.addEventListener('hashchange', navegar);
navegar();
