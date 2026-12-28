// Piezas reutilizables de interfaz (se usan en Pacientes, Citas, Expedientes...).

const ENTIDADES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
export const esc = (t) => String(t ?? '').replace(/[&<>"']/g, (c) => ENTIDADES[c]);

// yyyy-MM-dd → dd/MM/yyyy
export function fechaCorta(iso) {
  if (!iso) return '—';
  const [a, m, d] = String(iso).slice(0, 10).split('-');
  return `${d}/${m}/${a}`;
}

export function hoyISO() {
  const h = new Date();
  const mes = String(h.getMonth() + 1).padStart(2, '0');
  const dia = String(h.getDate()).padStart(2, '0');
  return `${h.getFullYear()}-${mes}-${dia}`;
}

// Abre un diálogo. `contenido` puede ser HTML (string) o un nodo. Devuelve {cuerpo, cerrar}.
// `fijo: true` impide cerrarlo con Escape o con un clic fuera (solo con sus botones).
export function abrirModal({ titulo, contenido, fijo = false }) {
  const fondo = document.createElement('div');
  fondo.className = 'modal-fondo';
  fondo.innerHTML = `
    <div class="modal tarjeta" role="dialog" aria-modal="true" aria-labelledby="modal-titulo">
      <h2 id="modal-titulo"></h2>
      <div class="modal-cuerpo"></div>
    </div>`;
  fondo.querySelector('h2').textContent = titulo;
  const cuerpo = fondo.querySelector('.modal-cuerpo');
  if (typeof contenido === 'string') cuerpo.innerHTML = contenido;
  else cuerpo.append(contenido);

  const alTecla = (e) => { if (e.key === 'Escape' && !fijo) cerrar(); };
  function cerrar() {
    document.removeEventListener('keydown', alTecla);
    fondo.remove();
  }
  document.addEventListener('keydown', alTecla);
  fondo.addEventListener('mousedown', (e) => { if (e.target === fondo && !fijo) cerrar(); });
  document.body.append(fondo);

  const primero = cuerpo.querySelector('input, select, textarea, button');
  if (primero) primero.focus();
  return { cuerpo, cerrar };
}

// Pregunta sí/no. Resuelve true si la persona confirma.
export function confirmar({ titulo, mensaje, textoConfirmar = 'Aceptar', peligro = false }) {
  return new Promise((resolver) => {
    const { cuerpo, cerrar } = abrirModal({
      titulo,
      contenido: `
        <p class="msg"></p>
        <div class="modal-pie">
          <button type="button" class="btn btn--secundario" data-no>Cancelar</button>
          <button type="button" class="btn ${peligro ? 'btn--peligro' : ''}" data-si></button>
        </div>`,
    });
    cuerpo.querySelector('.msg').textContent = mensaje;
    cuerpo.querySelector('[data-si]').textContent = textoConfirmar;
    cuerpo.querySelector('[data-si]').addEventListener('click', () => { cerrar(); resolver(true); });
    cuerpo.querySelector('[data-no]').addEventListener('click', () => { cerrar(); resolver(false); });
  });
}

// Aviso breve que desaparece solo. tipo: 'ok' | 'error'
export function toast(texto, tipo = 'ok') {
  let zona = document.getElementById('toasts');
  if (!zona) {
    zona = document.createElement('div');
    zona.id = 'toasts';
    zona.setAttribute('role', 'status');
    document.body.append(zona);
  }
  const t = document.createElement('div');
  t.className = `toast toast--${tipo}`;
  t.textContent = texto;
  zona.append(t);
  setTimeout(() => t.remove(), 4500);
}